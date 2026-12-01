package com.example.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.project.entity.EventSlot;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 项目候选时段 Mapper。
 */
public interface EventSlotMapper extends BaseMapper<EventSlot> {

    /** 查项目全部候选块，按编排尝试顺序排序 */
    @Select("SELECT * FROM event_slot WHERE event_id = #{eventId} ORDER BY sort_order, id")
    List<EventSlot> selectByEventId(@Param("eventId") Long eventId);

    /** 删除项目全部候选块（仅未被赛程引用时由 Service 调用） */
    @Delete("DELETE FROM event_slot WHERE event_id = #{eventId}")
    int deleteByEventId(@Param("eventId") Long eventId);
}
