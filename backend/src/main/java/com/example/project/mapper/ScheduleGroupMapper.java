package com.example.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.project.entity.ScheduleGroup;
import com.example.project.vo.ScheduleGroupVO;
import com.example.project.vo.ScheduleMemberVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 赛程分组 Mapper：整届赛程以草稿方式事务性删除重建。
 */
public interface ScheduleGroupMapper extends BaseMapper<ScheduleGroup> {

    /** 删除项目全部分组（含组内成员须先删，由 Service 保证顺序） */
    @Delete("DELETE FROM schedule_group WHERE event_id = #{eventId}")
    int deleteByEventId(@Param("eventId") Long eventId);

    /** 查某届全部分组（含项目/场地/时段信息），用于管理端赛程视图与导出 */
    List<ScheduleGroupVO> selectGroupVOsByMeet(@Param("meetId") Long meetId);

    /** 查某届全部组内成员（含姓名/院系/参赛号），用于管理端赛程视图与导出 */
    List<ScheduleMemberVO> selectMemberVOsByMeet(@Param("meetId") Long meetId);
}
