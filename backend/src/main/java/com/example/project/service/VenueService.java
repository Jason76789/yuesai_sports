package com.example.project.service;

import com.example.project.dto.VenueUpsertRequest;
import com.example.project.entity.Venue;

import java.util.List;

/**
 * 场地服务。
 */
public interface VenueService {

    /** 场地列表 */
    List<Venue> list();

    /** 新增场地 */
    Venue create(VenueUpsertRequest request);

    /** 编辑/停用场地：道数减少须校验关联项目，不能破坏已发布赛程 */
    Venue update(Long id, VenueUpsertRequest request);
}
