package com.example.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.project.dto.EventSpanDTO;
import com.example.project.entity.Registration;
import com.example.project.vo.RegistrationVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 报名 Mapper：有效状态计数（名额/兼项判定强制查 MySQL，不走缓存）与 VO 联查。
 */
public interface RegistrationMapper extends BaseMapper<Registration> {

    /** 锁报名行（两级审核事务） */
    @Select("SELECT * FROM registration WHERE id = #{id} FOR UPDATE")
    Registration selectByIdForUpdate(@Param("id") Long id);

    /** 项目有效报名数（三种有效状态） */
    long countValidByEvent(@Param("eventId") Long eventId);

    /** 项目内本院有效报名数 */
    long countValidByEventAndDept(@Param("eventId") Long eventId, @Param("departmentId") Long departmentId);

    /** 运动员本届有效报名数（兼项上限判定） */
    long countValidByUserAndMeet(@Param("userId") Long userId, @Param("meetId") Long meetId);

    /** 运动员本届有效报名的项目时段（含已编排实际时段），用于时间冲突校验 */
    List<EventSpanDTO> selectUserValidSpans(@Param("userId") Long userId, @Param("meetId") Long meetId);

    /** 分页联查报名 VO（含项目/赛事/姓名/院系），供领队与管理员筛选 */
    Page<RegistrationVO> selectVOPage(IPage<RegistrationVO> page,
                                      @Param("meetId") Long meetId,
                                      @Param("eventId") Long eventId,
                                      @Param("status") String status,
                                      @Param("departmentId") Long departmentId,
                                      @Param("userId") Long userId,
                                      @Param("keyword") String keyword);

    /** 单条报名 VO 联查 */
    RegistrationVO selectVOById(@Param("id") Long id);
}
