package com.example.project.service;

import com.example.project.dto.EventSlotUpsertRequest;
import com.example.project.dto.EventUpsertRequest;
import com.example.project.entity.EventSlot;
import com.example.project.vo.EventVO;

import java.util.List;

/**
 * 竞赛项目与候选时段配置服务。
 */
public interface EventService {

    /** 项目列表（组别筛选），展示人数读热点缓存 */
    List<EventVO> listByMeet(Long meetId, String genderGroup);

    /** 项目详情（含报名数与可报名判定） */
    EventVO get(Long id);

    /** 创建项目（type 决定 scoreUnit/rankingDirection） */
    EventVO create(Long meetId, EventUpsertRequest request);

    /** 编辑项目：校验报名冲突、候选时段范围与场地容量；正式赛程发布后冻结 */
    EventVO update(Long id, EventUpsertRequest request);

    /** 删除项目：仅无报名、无赛程的草稿项目 */
    void delete(Long id);

    /** 候选时段列表 */
    List<EventSlot> slotList(Long eventId);

    /** 新增候选块：立即校验类型、时间范围和道数 */
    void createSlot(Long eventId, EventSlotUpsertRequest request);

    /** 修改未被赛程引用的候选块 */
    void updateSlot(Long slotId, EventSlotUpsertRequest request);

    /** 删除未被赛程引用的候选块 */
    void deleteSlot(Long slotId);
}
