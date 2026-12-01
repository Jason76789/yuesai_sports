package com.example.project.service;

import com.example.project.dto.ReviewRequest;
import com.example.project.vo.PageVO;
import com.example.project.vo.RegistrationDetailVO;
import com.example.project.vo.RegistrationVO;

/**
 * 两级审核服务：领队初审 + 管理员复核。
 */
public interface ReviewService {

    /** 领队待审列表：仅当前领队院系 */
    PageVO<RegistrationVO> leaderList(Long meetId, String status, int page, int size);

    /** 报名详情与审核历史：领队仅本院，越权统一 404 */
    RegistrationDetailVO detail(Long registrationId);

    /** 领队初审：仅本院 PENDING_LEADER；驳回原因必填 */
    void leaderReview(Long registrationId, ReviewRequest request);

    /** 管理员列表：全部报名及筛选 */
    PageVO<RegistrationVO> adminList(Long meetId, Long eventId, String status, String keyword,
                                     int page, int size);

    /** 管理员复核：仅 PENDING_ADMIN；驳回原因必填 */
    void adminReview(Long registrationId, ReviewRequest request);
}
