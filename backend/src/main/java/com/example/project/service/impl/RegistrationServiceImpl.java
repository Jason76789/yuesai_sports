package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.project.common.BusinessException;
import com.example.project.common.ResultCode;
import com.example.project.common.constants.Constants;
import com.example.project.common.enums.MeetStatus;
import com.example.project.common.enums.Role;
import com.example.project.entity.Event;
import com.example.project.entity.Registration;
import com.example.project.entity.SportsMeet;
import com.example.project.entity.SysUser;
import com.example.project.mapper.EventMapper;
import com.example.project.mapper.RegistrationMapper;
import com.example.project.mapper.SportsMeetMapper;
import com.example.project.mapper.SysUserMapper;
import com.example.project.service.CacheService;
import com.example.project.service.RegistrationService;
import com.example.project.service.support.MeetLockTemplate;
import com.example.project.vo.PageVO;
import com.example.project.vo.RegistrationVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 报名服务实现：7 项顺序校验、赛事行锁 + READ COMMITTED、提交判定只查 MySQL、
 * 提交后删缓存、撤回释放名额、重提复用主记录并清空上轮审核快照。
 */
@Slf4j
@Service
public class RegistrationServiceImpl implements RegistrationService {

    private final RegistrationMapper registrationMapper;

    private final EventMapper eventMapper;

    private final SysUserMapper sysUserMapper;

    private final MeetLockTemplate meetLockTemplate;

    private final CacheService cacheService;

    private final com.example.project.mapper.OperationLogMapper operationLogMapper;

    public RegistrationServiceImpl(RegistrationMapper registrationMapper,
                                   EventMapper eventMapper,
                                   SysUserMapper sysUserMapper,
                                   MeetLockTemplate meetLockTemplate,
                                   CacheService cacheService,
                                   com.example.project.mapper.OperationLogMapper operationLogMapper) {
        this.registrationMapper = registrationMapper;
        this.eventMapper = eventMapper;
        this.sysUserMapper = sysUserMapper;
        this.meetLockTemplate = meetLockTemplate;
        this.cacheService = cacheService;
        this.operationLogMapper = operationLogMapper;
    }

    @Override
    public RegistrationVO submit(Long eventId) {
        Long userId = com.example.project.common.SecurityUtils.currentUserId();
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getEnabled() == null || user.getEnabled() != 1) {
            throw BusinessException.forbidden("账号不可用");
        }
        if (!Role.ATHLETE.name().equals(user.getRole())) {
            throw BusinessException.forbidden("仅运动员可报名");
        }
        Long meetId = event.getMeetId();

        RegistrationVO vo = meetLockTemplate.executeWithMeetLock(meetId, meet -> doSubmit(meet, event, user));

        // 事务提交后失效统计缓存（失败仅告警）
        cacheService.evictStats(meetId);
        return vo;
    }

    /** 锁内提交逻辑（七项顺序校验 + 落库 + 日志） */
    private RegistrationVO doSubmit(SportsMeet meet, Event event, SysUser user) {
        // ① 赛事处于报名期（REGISTRATION 且服务端时间满足左闭右开）
        if (!MeetStatus.REGISTRATION.name().equals(meet.getStatus())) {
            throw BusinessException.conflict("当前赛事不在报名阶段");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(meet.getRegistrationStart()) || !now.isBefore(meet.getRegistrationEnd())) {
            throw BusinessException.conflict("当前不在报名时间内");
        }

        // ② 账号资料完整（运动员必须院系/学号/性别齐全）
        if (user.getDepartmentId() == null || user.getStudentNo() == null || user.getGender() == null) {
            throw BusinessException.badRequest("账号资料不完整，请联系管理员补全院系/学号/参赛性别");
        }

        // ③ 项目属本届且性别组别匹配
        if (!event.getMeetId().equals(meet.getId())) {
            throw BusinessException.notFound("项目不属于该赛事");
        }
        if (!user.getGender().equals(event.getGenderGroup())) {
            throw BusinessException.conflict("参赛组别与您的性别不符");
        }

        // ④ 无重复有效报名（REJECTED/WITHDRAWN 复用主记录重提）
        Registration existing = registrationMapper.selectOne(Wrappers.<Registration>lambdaQuery()
                .eq(Registration::getEventId, event.getId())
                .eq(Registration::getUserId, user.getId()));
        if (existing != null && Constants.VALID_REGISTRATION_STATUSES.contains(existing.getStatus())) {
            throw BusinessException.conflict("您已报名该项目，请勿重复提交");
        }

        // ⑤ 未达兼项上限（本届有效报名数，重提时原记录非有效状态不占额）
        if (registrationMapper.countValidByUserAndMeet(user.getId(), meet.getId())
                >= meet.getMaxEventsPerAthlete()) {
            throw BusinessException.conflict(
                    "已达兼项上限（" + meet.getMaxEventsPerAthlete() + " 项）");
        }

        // ⑥ 项目总名额 / 本院名额未超限（判定强制查 MySQL，不走缓存）
        if (registrationMapper.countValidByEvent(event.getId()) >= event.getTotalLimit()) {
            throw BusinessException.conflict("该项目报名人数已满");
        }
        if (registrationMapper.countValidByEventAndDept(event.getId(), user.getDepartmentId())
                >= event.getDepartmentLimit()) {
            throw BusinessException.conflict("本院系在该项目报名人数已满");
        }

        // ⑦ 与其他有效报名预计/实际时段不冲突（a.start<b.end && b.start<a.end，首尾相接允许）
        List<com.example.project.dto.EventSpanDTO> spans =
                registrationMapper.selectUserValidSpans(user.getId(), meet.getId());
        for (com.example.project.dto.EventSpanDTO span : spans) {
            LocalDateTime start = span.getActualStart() != null ? span.getActualStart()
                    : span.getExpectedStart();
            LocalDateTime end = span.getActualEnd() != null ? span.getActualEnd()
                    : span.getExpectedEnd();
            if (start.isBefore(event.getExpectedEnd()) && event.getExpectedStart().isBefore(end)) {
                throw BusinessException.conflict(
                        String.format("与已报项目[%s]的比赛时段冲突", span.getEventName()));
            }
        }

        // 全部通过：INSERT 或复用原记录重提（清空上轮审核快照）
        Registration registration = new Registration();
        if (existing != null) {
            registration.setId(existing.getId());
        }
        registration.setEventId(event.getId());
        registration.setUserId(user.getId());
        registration.setDepartmentId(user.getDepartmentId());
        registration.setStatus(Constants.REG_STATUS_PENDING_LEADER);
        registration.setLeaderReviewerId(null);
        registration.setLeaderReviewTime(null);
        registration.setLeaderOpinion(null);
        registration.setAdminReviewerId(null);
        registration.setAdminReviewTime(null);
        registration.setAdminOpinion(null);
        registration.setSubmittedAt(now);
        if (existing != null) {
            int rows = registrationMapper.updateById(registration);
            if (rows != 1) {
                throw new BusinessException(ResultCode.CONFLICT, "报名状态已变化，请刷新重试");
            }
        } else {
            try {
                registrationMapper.insert(registration);
            } catch (org.springframework.dao.DuplicateKeyException e) {
                // 数据库唯一键 (event_id,user_id) 兜底
                throw BusinessException.conflict("您已报名该项目，请勿重复提交");
            }
        }
        logRegistration(meet.getId(), registration.getId(),
                com.example.project.common.enums.ActionType.SUBMIT.name(),
                user.getId(), null, null,
                String.format("{\"registrationId\":%d,\"eventId\":%d,\"status\":\"%s\"}",
                        registration.getId(), event.getId(), registration.getStatus()));

        RegistrationVO vo = new RegistrationVO();
        vo.setId(registration.getId());
        vo.setStatus(registration.getStatus());
        vo.fillParticipantNo();
        return vo;
    }

    @Override
    public PageVO<RegistrationVO> mine(Long meetId, String status, int page, int size) {
        Long userId = com.example.project.common.SecurityUtils.currentUserId();
        Page<RegistrationVO> result = registrationMapper.selectVOPage(
                new Page<>(Math.max(page, 1), normalizeSize(size)), meetId, null, status, null, userId, null);
        result.getRecords().forEach(vo -> {
            vo.fillRejectReason();
            vo.fillParticipantNo();
        });
        return PageVO.of(result);
    }

    @Override
    public void withdraw(Long registrationId) {
        Long userId = com.example.project.common.SecurityUtils.currentUserId();
        Registration registration = registrationMapper.selectById(registrationId);
        if (registration == null || !registration.getUserId().equals(userId)) {
            // 统一隐藏他人记录
            throw BusinessException.notFound("报名记录不存在");
        }
        Event event = eventMapper.selectById(registration.getEventId());
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        meetLockTemplate.executeWithMeetLock(event.getMeetId(), meet -> {
            Registration locked = registrationMapper.selectByIdForUpdate(registrationId);
            if (locked == null || !locked.getUserId().equals(userId)) {
                throw BusinessException.notFound("报名记录不存在");
            }
            if (!Constants.VALID_REGISTRATION_STATUSES.contains(locked.getStatus())) {
                throw BusinessException.conflict("当前状态不可撤回");
            }
            if (!MeetStatus.REGISTRATION.name().equals(meet.getStatus())
                    || !LocalDateTime.now().isBefore(meet.getRegistrationEnd())) {
                throw BusinessException.conflict("已过报名截止时间，不可撤回");
            }
            Registration update = new Registration();
            update.setId(registrationId);
            update.setStatus(Constants.REG_STATUS_WITHDRAWN);
            int rows = registrationMapper.updateById(update);
            if (rows != 1) {
                throw new BusinessException(ResultCode.CONFLICT, "撤回失败，请刷新重试");
            }
            logRegistration(meet.getId(), registrationId,
                    com.example.project.common.enums.ActionType.WITHDRAW.name(), userId, null,
                    null, String.format("{\"registrationId\":%d,\"status\":\"WITHDRAWN\"}", registrationId));
            return null;
        });
        cacheService.evictStats(event.getMeetId());
    }

    /** 写报名操作日志（与业务同事务，绝不记录密码/JWT/完整手机号） */
    private void logRegistration(Long meetId, Long registrationId, String action, Long operatorId,
                                 String reason, String beforeData, String afterData) {
        com.example.project.entity.OperationLog log1 = new com.example.project.entity.OperationLog();
        log1.setMeetId(meetId);
        log1.setBusinessType(com.example.project.common.enums.BusinessType.REGISTRATION.name());
        log1.setBusinessId(registrationId);
        log1.setAction(action);
        log1.setOperatorId(operatorId);
        log1.setReason(reason);
        log1.setBeforeData(beforeData);
        log1.setAfterData(afterData);
        operationLogMapper.insert(log1);
    }

    private int normalizeSize(int size) {
        if (size <= 0) {
            return Constants.DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, Constants.MAX_PAGE_SIZE);
    }
}
