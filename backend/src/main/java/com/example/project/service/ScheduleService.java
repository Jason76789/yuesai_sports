package com.example.project.service;

import com.example.project.dto.ScheduleGenerateRequest;
import com.example.project.dto.ScheduleGroupAdjustRequest;
import com.example.project.vo.ScheduleVO;

/**
 * 赛程编排服务：生成/调整/发布/撤销/导出。
 */
public interface ScheduleService {

    /** 已发布赛程（通用查询，支持日期/场地/项目筛选，筛选参数可空） */
    ScheduleVO published(Long meetId, String date, Long venueId, Long eventId);

    /** 管理端赛程视图：草稿/正式 + 未安排信息 + scheduleVersion */
    ScheduleVO adminSchedule(Long meetId);

    /** 生成初稿：整体替换草稿；未安排组明示原因；schedule_version+1 */
    ScheduleVO generate(Long meetId, ScheduleGenerateRequest request);

    /** 单组调整：仅改 slotId 与组内顺序，成员集合必须一致 */
    void adjustGroup(Long groupId, ScheduleGroupAdjustRequest request);

    /** 发布：全量校验后发布；0 参赛项目设 NOT_REQUIRED */
    ScheduleVO publish(Long meetId, ScheduleGenerateRequest request);

    /** 撤销发布：CLOSED 且全届无成绩记录时允许；无参赛项目恢复 DRAFT */
    void unpublish(Long meetId, ScheduleGenerateRequest request);

    /** 导出已发布秩序册 Excel（POI 重新查库生成） */
    void exportXlsx(Long meetId, jakarta.servlet.http.HttpServletResponse response);
}
