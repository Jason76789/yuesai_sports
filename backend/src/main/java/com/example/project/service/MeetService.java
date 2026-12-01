package com.example.project.service;

import com.example.project.dto.MeetCreateRequest;
import com.example.project.dto.MeetTransitionRequest;
import com.example.project.dto.MeetUpdateRequest;
import com.example.project.vo.MeetVO;

import java.util.List;

/**
 * 赛事（运动会）服务：查询、创建、编辑、状态流转。
 */
public interface MeetService {

    /** 赛事列表：非管理员不显示草稿 */
    List<MeetVO> list();

    /** 赛事详情：非管理员不可查询草稿 */
    MeetVO get(Long id);

    /** 创建草稿赛事 */
    MeetVO create(MeetCreateRequest request);

    /** 编辑可编辑规则：开放报名后锁定兼项上限与积分方案 */
    MeetVO update(Long id, MeetUpdateRequest request);

    /** 状态流转：仅允许相邻状态及无成绩时 RUNNING→CLOSED；激活冲突映射 409 */
    void transition(Long id, MeetTransitionRequest request);
}
