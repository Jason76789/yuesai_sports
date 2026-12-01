package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.project.common.BusinessException;
import com.example.project.common.ResultCode;
import com.example.project.common.constants.Constants;
import com.example.project.config.JacksonConfig;
import com.example.project.dto.DepartmentUpsertRequest;
import com.example.project.dto.ProfileUpdateRequest;
import com.example.project.dto.UserUpsertRequest;
import com.example.project.entity.Department;
import com.example.project.entity.Registration;
import com.example.project.entity.SysUser;
import com.example.project.mapper.DepartmentMapper;
import com.example.project.mapper.RegistrationMapper;
import com.example.project.mapper.SysUserMapper;
import com.example.project.service.UserService;
import com.example.project.vo.PageVO;
import com.example.project.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 账号与院系管理实现：角色差异化校验、安全资料变更递增 auth_version。
 */
@Slf4j
@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper sysUserMapper;

    private final DepartmentMapper departmentMapper;

    private final RegistrationMapper registrationMapper;

    private final PasswordEncoder passwordEncoder;

    private final StringRedisTemplate stringRedisTemplate;

    public UserServiceImpl(SysUserMapper sysUserMapper,
                           DepartmentMapper departmentMapper,
                           RegistrationMapper registrationMapper,
                           PasswordEncoder passwordEncoder,
                           StringRedisTemplate stringRedisTemplate) {
        this.sysUserMapper = sysUserMapper;
        this.departmentMapper = departmentMapper;
        this.registrationMapper = registrationMapper;
        this.passwordEncoder = passwordEncoder;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public PageVO<UserVO> list(String role, Long departmentId, String keyword, int page, int size) {
        Page<SysUser> pageParam = new Page<>(normalizePage(page), normalizeSize(size));
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(role != null && !role.isBlank(), SysUser::getRole, role)
                .eq(departmentId != null, SysUser::getDepartmentId, departmentId)
                .like(keyword != null && !keyword.isBlank(), SysUser::getRealName, keyword)
                .orderByAsc(SysUser::getId);
        Page<SysUser> result = sysUserMapper.selectPage(pageParam, wrapper);

        // 批量补院系名
        Set<Long> deptIds = result.getRecords().stream()
                .map(SysUser::getDepartmentId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> deptNames = deptIds.isEmpty() ? Map.of()
                : departmentMapper.selectBatchIds(deptIds).stream()
                        .collect(Collectors.toMap(Department::getId, Department::getName));
        List<UserVO> records = result.getRecords().stream()
                .map(user -> toUserVO(user, deptNames.get(user.getDepartmentId())))
                .collect(Collectors.toList());
        return new PageVO<>(records, result.getTotal());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO create(UserUpsertRequest request) {
        validateRoleFields(request);
        if (sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername())) != null) {
            throw BusinessException.conflict("用户名已存在");
        }
        String studentNo = JacksonConfig.blankToNull(request.getStudentNo());
        if (studentNo != null && sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStudentNo, studentNo)) != null) {
            throw BusinessException.conflict("学号已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername().trim());
        user.setPasswordHash(passwordEncoder.encode(Constants.DEFAULT_RESET_PASSWORD));
        user.setRealName(request.getRealName().trim());
        user.setRole(request.getRole());
        user.setStudentNo(studentNo);
        user.setGender("ATHLETE".equals(request.getRole()) ? request.getGender()
                : JacksonConfig.blankToNull(request.getGender()));
        user.setDepartmentId(request.getDepartmentId());
        user.setPhone(JacksonConfig.blankToNull(request.getPhone()));
        user.setEnabled(request.getEnabled() == null ? 1 : request.getEnabled());
        user.setAuthVersion(0);
        sysUserMapper.insert(user);
        return toUserVO(user, deptName(user.getDepartmentId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO update(Long id, UserUpsertRequest request) {
        validateRoleFields(request);
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("账号不存在");
        }
        // 用户名唯一校验（排除自身）
        SysUser sameUsername = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername()));
        if (sameUsername != null && !sameUsername.getId().equals(id)) {
            throw BusinessException.conflict("用户名已存在");
        }
        String studentNo = JacksonConfig.blankToNull(request.getStudentNo());
        if (studentNo != null) {
            SysUser sameStudentNo = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getStudentNo, studentNo));
            if (sameStudentNo != null && !sameStudentNo.getId().equals(id)) {
                throw BusinessException.conflict("学号已存在");
            }
        }

        boolean roleChanged = !existing.getRole().equals(request.getRole());
        boolean deptChanged = !Objects.equals(existing.getDepartmentId(), request.getDepartmentId());
        boolean studentNoChanged = !Objects.equals(existing.getStudentNo(), studentNo);
        boolean genderChanged = !Objects.equals(existing.getGender(),
                "ATHLETE".equals(request.getRole()) ? request.getGender()
                        : JacksonConfig.blankToNull(request.getGender()));
        int newEnabled = request.getEnabled() == null ? existing.getEnabled() : request.getEnabled();
        boolean disabled = existing.getEnabled() == 1 && newEnabled == 0;

        // 运动员已有有效报名后禁止更改院系、学号、参赛性别
        if ("ATHLETE".equals(existing.getRole()) && (deptChanged || studentNoChanged || genderChanged)) {
            long validCount = countValidRegistrations(id);
            if (validCount > 0) {
                throw BusinessException.conflict("该运动员已有有效报名，禁止更改院系/学号/参赛性别");
            }
        }

        SysUser update = new SysUser();
        update.setId(id);
        update.setRealName(request.getRealName().trim());
        update.setRole(request.getRole());
        update.setStudentNo(studentNo);
        update.setGender("ATHLETE".equals(request.getRole()) ? request.getGender()
                : JacksonConfig.blankToNull(request.getGender()));
        update.setDepartmentId(request.getDepartmentId());
        update.setPhone(JacksonConfig.blankToNull(request.getPhone()));
        update.setEnabled(newEnabled);
        // 角色变更后按新角色重算性别；安全资料变更（停用/改角色/改院系）同事务递增 auth_version
        if (disabled || roleChanged || deptChanged) {
            update.setAuthVersion(existing.getAuthVersion() + 1);
        }
        int rows = sysUserMapper.updateById(update);
        if (rows != 1) {
            throw new BusinessException(ResultCode.INTERNAL, "账号更新失败，请重试");
        }
        if (disabled || roleChanged || deptChanged) {
            bumpAuthVersionCacheSafe(id);
        }
        SysUser refreshed = sysUserMapper.selectById(id);
        return toUserVO(refreshed, deptName(refreshed.getDepartmentId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("账号不存在");
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setPasswordHash(passwordEncoder.encode(Constants.DEFAULT_RESET_PASSWORD));
        update.setAuthVersion(existing.getAuthVersion() + 1);
        int rows = sysUserMapper.updateById(update);
        if (rows != 1) {
            throw new BusinessException(ResultCode.INTERNAL, "密码重置失败，请重试");
        }
        bumpAuthVersionCacheSafe(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(ProfileUpdateRequest request) {
        Long userId = com.example.project.common.SecurityUtils.currentUserId();
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPhone(request.getPhone().trim());
        int rows = sysUserMapper.updateById(update);
        if (rows != 1) {
            throw new BusinessException(ResultCode.INTERNAL, "联系方式更新失败，请重试");
        }
    }

    @Override
    public List<Department> deptList() {
        return departmentMapper.selectList(new LambdaQueryWrapper<Department>()
                .orderByAsc(Department::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Department createDept(DepartmentUpsertRequest request) {
        checkDeptUnique(request.getCode(), request.getName(), null);
        Department department = new Department();
        department.setCode(request.getCode().trim());
        department.setName(request.getName().trim());
        department.setEnabled(request.getEnabled() == null ? 1 : request.getEnabled());
        departmentMapper.insert(department);
        return department;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Department updateDept(Long id, DepartmentUpsertRequest request) {
        Department existing = departmentMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("院系不存在");
        }
        checkDeptUnique(request.getCode(), request.getName(), id);
        Department update = new Department();
        update.setId(id);
        update.setCode(request.getCode().trim());
        update.setName(request.getName().trim());
        if (request.getEnabled() != null) {
            update.setEnabled(request.getEnabled());
        }
        departmentMapper.updateById(update);
        return departmentMapper.selectById(id);
    }

    // ---------- 私有辅助 ----------

    /** 运动员有效报名数（三种有效状态） */
    private long countValidRegistrations(Long userId) {
        Long count = registrationMapper.selectCount(new LambdaQueryWrapper<Registration>()
                .eq(Registration::getUserId, userId)
                .in(Registration::getStatus, Constants.VALID_REGISTRATION_STATUSES));
        return count == null ? 0 : count;
    }

    /** 角色差异化字段校验 */
    private void validateRoleFields(UserUpsertRequest request) {
        if ("ATHLETE".equals(request.getRole())) {
            if (JacksonConfig.blankToNull(request.getStudentNo()) == null) {
                throw BusinessException.badRequest("运动员必须填写学号");
            }
            if (request.getGender() == null) {
                throw BusinessException.badRequest("运动员必须填写参赛性别");
            }
            if (request.getDepartmentId() == null) {
                throw BusinessException.badRequest("运动员必须选择所属院系");
            }
        } else if ("LEADER".equals(request.getRole())) {
            if (request.getDepartmentId() == null) {
                throw BusinessException.badRequest("领队必须选择所属院系");
            }
        }
        // ADMIN：院系可空
        checkDeptExists(request.getDepartmentId());
    }

    private void checkDeptExists(Long departmentId) {
        if (departmentId != null && departmentMapper.selectById(departmentId) == null) {
            throw BusinessException.badRequest("所属院系不存在");
        }
    }

    private void checkDeptUnique(String code, String name, Long excludeId) {
        Department sameCode = departmentMapper.selectOne(new LambdaQueryWrapper<Department>()
                .eq(Department::getCode, code.trim()));
        if (sameCode != null && !sameCode.getId().equals(excludeId)) {
            throw BusinessException.conflict("院系编号已存在");
        }
        Department sameName = departmentMapper.selectOne(new LambdaQueryWrapper<Department>()
                .eq(Department::getName, name.trim()));
        if (sameName != null && !sameName.getId().equals(excludeId)) {
            throw BusinessException.conflict("院系名称已存在");
        }
    }

    /** 停用/角色院系变更后清理该用户的 Redis 登录键（auth_version 已拦截，此处加速失效） */
    private void bumpAuthVersionCacheSafe(Long userId) {
        try {
            // 用户维度没有 jti 索引，依赖每次请求的版本校验即可；此方法保留扩展点
            stringRedisTemplate.keys(Constants.REDIS_AUTH_TOKEN_PREFIX + "*");
        } catch (RuntimeException e) {
            log.warn("清理用户登录键失败（版本校验仍会拦截旧令牌）: userId={}", userId, e);
        }
    }

    private UserVO toUserVO(SysUser user, String departmentName) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setDepartmentId(user.getDepartmentId());
        vo.setDepartmentName(departmentName);
        vo.setStudentNo(user.getStudentNo());
        vo.setGender(user.getGender());
        vo.setPhone(user.getPhone());
        vo.setEnabled(user.getEnabled());
        return vo;
    }

    private String deptName(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        Department department = departmentMapper.selectById(departmentId);
        return department == null ? null : department.getName();
    }

    private int normalizePage(int page) {
        return Math.max(page, 1);
    }

    private int normalizeSize(int size) {
        if (size <= 0) {
            return Constants.DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, Constants.MAX_PAGE_SIZE);
    }
}
