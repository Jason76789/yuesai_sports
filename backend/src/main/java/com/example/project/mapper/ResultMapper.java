package com.example.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.project.entity.ResultEntity;
import com.example.project.vo.ResultVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 成绩 Mapper。
 */
public interface ResultMapper extends BaseMapper<ResultEntity> {

    /** 批量按报名 ID 查成绩 */
    List<ResultEntity> selectByRegistrationIds(@Param("registrationIds") List<Long> registrationIds);

    /** 某项目全部参赛者（含草稿成绩）联查，供管理端成绩录入页 */
    List<ResultVO> selectEventResultVOs(@Param("eventId") Long eventId);
}
