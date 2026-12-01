package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.project.common.BusinessException;
import com.example.project.common.ResultCode;
import com.example.project.common.constants.Constants;
import com.example.project.common.enums.ActionType;
import com.example.project.common.enums.BusinessType;
import com.example.project.dto.ReviewRequest;
import com.example.project.entity.Event;
import com.example.project.entity.OperationLog;
import com.example.project.entity.Registration;
import com.example.project.entity.SysUser;
import com.example.project.mapper.EventMapper;
import com.example.project.mapper.OperationLogMapper;
import com.example.project.mapper.RegistrationMapper;
import com.example.project.mapper.SysUserMapper;
import com.example.project.service.CacheService;
import com.example.project.service.ReviewService;
import com.example.project.service.support.MeetLockTemplate;
import com.example.project.vo.PageVO;
import com.example.project.vo.OperationLogVO;
import com.example.project.vo.RegistrationDetailVO;
import com.example.project.vo.RegistrationVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 两级审核实现：领队仅本院待初审、管理员仅待复核、驳回原因必填、
 * 按允许来源状态更新并校验影响行数、重提由报名服务全量校验并清空快照。
 */
@Slf4j
@Service
public class ReviewServiceImpl implements ReviewService {

    private final RegistrationMapper registrationMapper;

    private final EventMapper eventMapper;

    private final SysUserMapper sysUserMapper;

    private final OperationLogMapper operationLogMapper;

    private final MeetLockTemplate meetLockTemplate;

    private final CacheService cacheService;

    public ReviewServiceImpl(RegistrationMapper registrationMapper,
                             EventMapper eventMapper,
                             SysUserMapper sysUserMapper,
                             OperationLogMapper operationLogMapper,
                             MeetLockTemplate meetLockTemplate,
                             CacheService cacheService) {
        this.registrationMapper = registrationMapper;
        this.eventMapper = eventMapper;
        this.sysUserMapper = sysUserMapper;
        this.operationLogMapper = operationLogMapper;
        this.meetLockTemplate = meetLockTemplate;
        this.cacheService = cacheService;
    }

    @Override
    public PageVO<RegistrationVO> leaderList(Long meetId, String status, int page, int size) {
        Long deptId = com.example.project.common.SecurityUtils.currentDepartmentId();
        if (deptId == null) {
            throw BusinessException.forbidden("当前领队未绑定院系");
        }
        Page<RegistrationVO> result = registrationMapper.selectVOPage(
                new Page<>(Math.max(page, 1), normalizeSize(size)),
                meetId, null, status, deptId, null, null);
        result.getRecords().forEach(vo -> {
            vo.fillRejectReason();
            vo.fillParticipantNo();
        });
        return PageVO.of(result);
    }

    @Override
    public RegistrationDetailVO detail(Long registrationId) {
        RegistrationVO vo = registrationMapper.selectVOById(registrationId);
        if (vo == null) {
            throw BusinessException.notFound("报名记录不存在");
        }
        String role = com.example.project.common.SecurityUtils.currentRole();
        if ("LEADER".equals(role)) {
            Long deptId = com.example.project.common.SecurityUtils.currentDepartmentId();
            // 领队查非本院报名统一 404（隐藏无权记录）
            if (deptId == null || !deptId.equals(vo.getDepartmentId())) {
                throw BusinessException.notFound("报名记录不存在");
            }
        }
        vo.fillRejectReason();
        vo.fillParticipantNo();

        RegistrationDetailVO detail = new RegistrationDetailVO();
        detail.setRegistration(vo);
        // 审核历史来自 operation_log，不额外新增数据库字段
        List<OperationLog> logs = operationLogMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<OperationLog>()
                        .eq(OperationLog::getBusinessType, BusinessType.REGISTRATION.name())
                        .eq(OperationLog::getBusinessId, registrationId)
                        .orderByAsc(OperationLog::getId));
        detail.setHistory(logs.stream().map(this::toLogVO).collect(Collectors.toList()));
        return detail;
    }

    @Override
    public void leaderReview(Long registrationId, ReviewRequest request) {
        Long leaderId = com.example.project.common.SecurityUtils.currentUserId();
        Long leaderDeptId = com.example.project.common.SecurityUtils.currentDepartmentId();
        // 驳回原因必填（先于锁校验，快速失败）
        boolean reject = "REJECT".equals(request.getDecision());
        if (reject && (request.getReason() == null || request.getReason().isBlank())) {
            throw BusinessException.badRequest("驳回时必须填写原因");
        }

        Registration target = registrationMapper.selectById(registrationId);
        if (target == null) {
            throw BusinessException.notFound("报名记录不存在");
        }
        Long meetId = requireMeetId(registrationId);

        meetLockTemplate.executeWithMeetLock(meetId, meet -> {
            Registration locked = registrationMapper.selectByIdForUpdate(registrationId);
            if (locked == null || !leaderDeptId.equals(locked.getDepartmentId())) {
                // 非本院统一 404
                throw BusinessException.notFound("报名记录不存在");
            }
            if (!Constants.REG_STATUS_PENDING_LEADER.equals(locked.getStatus())) {
                throw BusinessException.conflict("该报名不在待初审状态");
            }
            String targetStatus = reject ? Constants.REG_STATUS_REJECTED
                    : Constants.REG_STATUS_PENDING_ADMIN;
            int rows = registrationMapper.update(null,
                    new LambdaUpdateWrapper<Registration>()
                            .eq(Registration::getId, registrationId)
                            .eq(Registration::getStatus, Constants.REG_STATUS_PENDING_LEADER)
                            .set(Registration::getStatus, targetStatus)
                            .set(Registration::getLeaderReviewerId, leaderId)
                            .set(Registration::getLeaderReviewTime, LocalDateTime.now())
                            .set(Registration::getLeaderOpinion,
                                    reject ? request.getReason().trim()
                                            : (request.getReason() == null || request.getReason().isBlank()
                                                    ? null : request.getReason().trim())));
            if (rows != 1) {
                throw BusinessException.conflict("审核状态已变化，请刷新后重试");
            }
            writeLog(meet.getId(), registrationId,
                    reject ? ActionType.LEADER_REJECT : ActionType.LEADER_APPROVE,
                    leaderId, reject ? request.getReason().trim() : null,
                    statusJson(registrationId, Constants.REG_STATUS_PENDING_LEADER),
                    statusJson(registrationId, targetStatus));
            return null;
        });
        cacheService.evictStats(meetId);
    }

    @Override
    public PageVO<RegistrationVO> adminList(Long meetId, Long eventId, String status, String keyword,
                                            int page, int size) {
        Page<RegistrationVO> result = registrationMapper.selectVOPage(
                new Page<>(Math.max(page, 1), normalizeSize(size)),
                meetId, eventId, status, null, null, keyword);
        result.getRecords().forEach(vo -> {
            vo.fillRejectReason();
            vo.fillParticipantNo();
        });
        return PageVO.of(result);
    }

    @Override
    public void adminReview(Long registrationId, ReviewRequest request) {
        Long adminId = com.example.project.common.SecurityUtils.currentUserId();
        boolean reject = "REJECT".equals(request.getDecision());
        if (reject && (request.getReason() == null || request.getReason().isBlank())) {
            throw BusinessException.badRequest("驳回时必须填写原因");
        }

        Long meetId = requireMeetId(registrationId);
        meetLockTemplate.executeWithMeetLock(meetId, meet -> {
            Registration locked = registrationMapper.selectByIdForUpdate(registrationId);
            if (locked == null) {
                throw BusinessException.notFound("报名记录不存在");
            }
            if (!Constants.REG_STATUS_PENDING_ADMIN.equals(locked.getStatus())) {
                throw BusinessException.conflict("该报名不在待复核状态");
            }
            String targetStatus = reject ? Constants.REG_STATUS_REJECTED
                    : Constants.REG_STATUS_APPROVED;
            int rows = registrationMapper.update(null,
                    new LambdaUpdateWrapper<Registration>()
                            .eq(Registration::getId, registrationId)
                            .eq(Registration::getStatus, Constants.REG_STATUS_PENDING_ADMIN)
                            .set(Registration::getStatus, targetStatus)
                            .set(Registration::getAdminReviewerId, adminId)
                            .set(Registration::getAdminReviewTime, LocalDateTime.now())
                            .set(Registration::getAdminOpinion,
                                    reject ? request.getReason().trim()
                                            : (request.getReason() == null || request.getReason().isBlank()
                                                    ? null : request.getReason().trim())));
            if (rows != 1) {
                throw BusinessException.conflict("审核状态已变化，请刷新后重试");
            }
            writeLog(meet.getId(), registrationId,
                    reject ? ActionType.ADMIN_REJECT : ActionType.ADMIN_APPROVE,
                    adminId, reject ? request.getReason().trim() : null,
                    statusJson(registrationId, Constants.REG_STATUS_PENDING_ADMIN),
                    statusJson(registrationId, targetStatus));
            return null;
        });
        cacheService.evictStats(meetId);
    }

    // ---------- 私有辅助 ----------

    /** 报名 → 项目 → 赛事 ID */
    private Long requireMeetId(Long registrationId) {
        Registration registration = registrationMapper.selectById(registrationId);
        if (registration == null) {
            throw BusinessException.notFound("报名记录不存在");
        }
        Event event = eventMapper.selectById(registration.getEventId());
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        return event.getMeetId();
    }

    private void writeLog(Long meetId, Long registrationId, ActionType action, Long operatorId,
                          String reason, String beforeData, String afterData) {
        OperationLog log1 = new OperationLog();
        log1.setMeetId(meetId);
        log1.setBusinessType(BusinessType.REGISTRATION.name());
        log1.setBusinessId(registrationId);
        log1.setAction(action.name());
        log1.setOperatorId(operatorId);
        log1.setReason(reason);
        log1.setBeforeData(beforeData);
        log1.setAfterData(afterData);
        operationLogMapper.insert(log1);
    }

    private String statusJson(Long registrationId, String status) {
        return String.format("{\"registrationId\":%d,\"status\":\"%s\"}", registrationId, status);
    }

    private OperationLogVO toLogVO(OperationLog log1) {
        OperationLogVO vo = new OperationLogVO();
        vo.setId(log1.getId());
        vo.setMeetId(log1.getMeetId());
        vo.setBusinessType(log1.getBusinessType());
        vo.setBusinessId(log1.getBusinessId());
        vo.setAction(log1.getAction());
        vo.setReason(log1.getReason());
        vo.setBeforeData(log1.getBeforeData());
        vo.setAfterData(log1.getAfterData());
        vo.setCreateTime(log1.getCreateTime());
        SysUser operator = sysUserMapper.selectById(log1.getOperatorId());
        vo.setOperatorName(operator == null ? null : operator.getRealName());
        return vo;
    }

    private int normalizeSize(int size) {
        if (size <= 0) {
            return Constants.DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, Constants.MAX_PAGE_SIZE);
    }
}
