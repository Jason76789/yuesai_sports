package com.example.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.project.entity.SportsMeet;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 运动会 Mapper：赛事行是报名/编排/成绩等所有事务的统一锁对象。
 */
public interface SportsMeetMapper extends BaseMapper<SportsMeet> {

    /** 锁赛事行（事务内 FOR UPDATE），统一锁顺序的第一步 */
    @Select("SELECT * FROM sports_meet WHERE id = #{id} FOR UPDATE")
    SportsMeet selectForUpdate(@Param("id") Long id);
}
