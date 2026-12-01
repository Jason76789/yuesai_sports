package com.example.project.service;

import com.example.project.vo.PageVO;
import com.example.project.vo.RegistrationVO;

/**
 * 报名服务：提交/我的报名/撤回（7 项顺序校验，赛事行锁 + READ COMMITTED）。
 */
public interface RegistrationService {

    /** 本人报名/重提：返回创建或复用的报名 VO（状态 PENDING_LEADER） */
    RegistrationVO submit(Long eventId);

    /** 我的报名（可按赛事、状态筛选） */
    PageVO<RegistrationVO> mine(Long meetId, String status, int page, int size);

    /** 撤回：本人且仍在报名期内；撤回释放名额 */
    void withdraw(Long registrationId);
}
