package com.example.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.project.entity.ScheduleMember;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 组内参赛者 Mapper：组内顺序交换采用"事务内先删后插"避开唯一键。
 */
public interface ScheduleMemberMapper extends BaseMapper<ScheduleMember> {

    /** 查组内全部成员，按位置号排序 */
    @Select("SELECT * FROM schedule_member WHERE group_id = #{groupId} ORDER BY position_no")
    List<ScheduleMember> selectByGroupId(@Param("groupId") Long groupId);

    /** 删除组内全部成员（草稿重建 / 组内调整） */
    @Delete("DELETE FROM schedule_member WHERE group_id = #{groupId}")
    int deleteByGroupId(@Param("groupId") Long groupId);

    /** 项目全部已编排的报名 ID（发布校验覆盖一致性用） */
    @Select("SELECT sm.registration_id FROM schedule_member sm "
            + "JOIN schedule_group g ON sm.group_id = g.id WHERE g.event_id = #{eventId}")
    List<Long> selectRegistrationIdsByEvent(@Param("eventId") Long eventId);
}
