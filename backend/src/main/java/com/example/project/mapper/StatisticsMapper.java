package com.example.project.mapper;

import com.example.project.dto.EventRegStatDTO;
import com.example.project.dto.ReviewDistDTO;
import com.example.project.dto.StandingsRowDTO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 跨表统计 Mapper：报名人数、审核分布、团体积分汇总（全部参数化 SQL）。
 */
public interface StatisticsMapper {

    /** 各项目有效报名人数 */
    List<EventRegStatDTO> selectEventRegStats(@Param("meetId") Long meetId);

    /** 本届有效报名总数 */
    long selectTotalValidCount(@Param("meetId") Long meetId);

    /** 审核分布：departmentId/userId 均可空，按角色过滤传入 */
    List<ReviewDistDTO> selectReviewDistribution(@Param("meetId") Long meetId,
                                                 @Param("departmentId") Long departmentId,
                                                 @Param("userId") Long userId);

    /** 团体积分明细：仅统计 result_status=PUBLISHED 且 NORMAL 的成绩，无成绩院系由外层补 0 */
    List<StandingsRowDTO> selectStandingsRows(@Param("meetId") Long meetId);
}
