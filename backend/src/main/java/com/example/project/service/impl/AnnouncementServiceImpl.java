package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.project.common.BusinessException;
import com.example.project.common.enums.AnnouncementStatus;
import com.example.project.common.enums.MeetStatus;
import com.example.project.dto.AnnouncementUpsertRequest;
import com.example.project.entity.Announcement;
import com.example.project.entity.SportsMeet;
import com.example.project.entity.SysUser;
import com.example.project.mapper.AnnouncementMapper;
import com.example.project.mapper.SportsMeetMapper;
import com.example.project.mapper.SysUserMapper;
import com.example.project.service.AnnouncementService;
import com.example.project.vo.AnnouncementVO;
import com.example.project.vo.PageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 公告服务实现：草稿/发布/撤回；发布填写 published_at，撤回恢复草稿。
 */
@Slf4j
@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementMapper announcementMapper;

    private final SportsMeetMapper sportsMeetMapper;

    private final SysUserMapper sysUserMapper;

    public AnnouncementServiceImpl(AnnouncementMapper announcementMapper,
                                   SportsMeetMapper sportsMeetMapper,
                                   SysUserMapper sysUserMapper) {
        this.announcementMapper = announcementMapper;
        this.sportsMeetMapper = sportsMeetMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public List<AnnouncementVO> published(Long meetId) {
        ensureMeetVisible(meetId);
        return announcementMapper.selectList(Wrappers.<Announcement>lambdaQuery()
                        .eq(Announcement::getMeetId, meetId)
                        .eq(Announcement::getStatus, AnnouncementStatus.PUBLISHED.name())
                        .orderByDesc(Announcement::getPublishedAt))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public PageVO<AnnouncementVO> adminList(Long meetId, int page, int size) {
        var pageParam = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<Announcement>(
                Math.max(page, 1), normalizeSize(size));
        var result = announcementMapper.selectPage(pageParam,
                Wrappers.<Announcement>lambdaQuery()
                        .eq(Announcement::getMeetId, meetId)
                        .orderByDesc(Announcement::getId));
        List<AnnouncementVO> records = result.getRecords().stream()
                .map(this::toVO).collect(Collectors.toList());
        return new PageVO<>(records, result.getTotal());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnnouncementVO create(Long meetId, AnnouncementUpsertRequest request) {
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        if (meet == null) {
            throw BusinessException.notFound("赛事不存在");
        }
        Announcement announcement = new Announcement();
        announcement.setMeetId(meetId);
        applyRequest(announcement, request);
        announcement.setPublisherId(com.example.project.common.SecurityUtils.currentUserId());
        announcementMapper.insert(announcement);
        return toVO(announcement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnnouncementVO update(Long id, AnnouncementUpsertRequest request) {
        Announcement existing = announcementMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("公告不存在");
        }
        Announcement announcement = new Announcement();
        announcement.setId(id);
        applyRequest(announcement, request);
        announcementMapper.updateById(announcement);
        return toVO(announcementMapper.selectById(id));
    }

    // ---------- 私有辅助 ----------

    /** 发布状态变化时维护 published_at；撤回恢复草稿并保留历史发布时间 */
    private void applyRequest(Announcement announcement, AnnouncementUpsertRequest request) {
        announcement.setTitle(request.getTitle().trim());
        announcement.setContent(request.getContent());
        String status = request.getStatus() == null
                ? AnnouncementStatus.DRAFT.name() : request.getStatus();
        if (AnnouncementStatus.PUBLISHED.name().equals(status)) {
            // 仅从草稿首次转为发布时填写发布时间
            if (announcement.getId() != null) {
                Announcement current = announcementMapper.selectById(announcement.getId());
                if (current != null
                        && !AnnouncementStatus.PUBLISHED.name().equals(current.getStatus())) {
                    announcement.setPublishedAt(LocalDateTime.now());
                }
            } else {
                announcement.setPublishedAt(LocalDateTime.now());
            }
        }
        announcement.setStatus(status);
    }

    private AnnouncementVO toVO(Announcement announcement) {
        AnnouncementVO vo = new AnnouncementVO();
        vo.setId(announcement.getId());
        vo.setMeetId(announcement.getMeetId());
        vo.setTitle(announcement.getTitle());
        vo.setContent(announcement.getContent());
        vo.setStatus(announcement.getStatus());
        vo.setPublishedAt(announcement.getPublishedAt());
        vo.setCreateTime(announcement.getCreateTime());
        SysUser publisher = sysUserMapper.selectById(announcement.getPublisherId());
        vo.setPublisherName(publisher == null ? null : publisher.getRealName());
        return vo;
    }

    /** 非管理员不可访问草稿赛事下的公告 */
    private void ensureMeetVisible(Long meetId) {
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        if (meet == null || (!com.example.project.common.SecurityUtils.isAdmin()
                && MeetStatus.DRAFT.name().equals(meet.getStatus()))) {
            throw BusinessException.notFound("赛事不存在");
        }
    }

    private int normalizeSize(int size) {
        if (size <= 0) {
            return Constants_PAGE_SIZE;
        }
        return Math.min(size, Constants_MAX_PAGE_SIZE);
    }

    private static final int Constants_PAGE_SIZE = 10;
    private static final int Constants_MAX_PAGE_SIZE = 100;
}
