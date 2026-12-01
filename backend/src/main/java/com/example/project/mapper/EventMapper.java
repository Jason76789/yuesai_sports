package com.example.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.project.entity.Event;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 竞赛项目 Mapper。
 */
public interface EventMapper extends BaseMapper<Event> {

    /** 锁项目行（成绩录入/发布等操作的第二把锁，先锁赛事再锁项目） */
    @Select("SELECT * FROM event WHERE id = #{id} FOR UPDATE")
    Event selectForUpdate(@Param("id") Long id);

    /** 查某届全部项目，按 ID 升序 */
    @Select("SELECT * FROM event WHERE meet_id = #{meetId} ORDER BY id")
    List<Event> selectByMeetId(@Param("meetId") Long meetId);

    /** 按性别组别筛选项目 */
    @Select("SELECT * FROM event WHERE meet_id = #{meetId} AND gender_group = #{genderGroup} ORDER BY id")
    List<Event> selectByMeetAndGender(@Param("meetId") Long meetId, @Param("genderGroup") String genderGroup);
}
