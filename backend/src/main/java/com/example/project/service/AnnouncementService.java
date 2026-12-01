package com.example.project.service;

import com.example.project.dto.AnnouncementUpsertRequest;
import com.example.project.vo.AnnouncementVO;
import com.example.project.vo.PageVO;

import java.util.List;

/**
 * 公告服务。
 */
public interface AnnouncementService {

    /** 已发布公告（通用查询） */
    List<AnnouncementVO> published(Long meetId);

    /** 管理端公告列表（含草稿） */
    PageVO<AnnouncementVO> adminList(Long meetId, int page, int size);

    /** 新建公告（草稿或直接发布） */
    AnnouncementVO create(Long meetId, AnnouncementUpsertRequest request);

    /** 修改公告/发布/撤回 */
    AnnouncementVO update(Long id, AnnouncementUpsertRequest request);
}
