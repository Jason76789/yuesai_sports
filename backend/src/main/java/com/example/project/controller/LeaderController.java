package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.dto.ReviewRequest;
import com.example.project.service.ReviewService;
import com.example.project.vo.PageVO;
import com.example.project.vo.RegistrationDetailVO;
import com.example.project.vo.RegistrationVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 领队审核接口：/leader/registrations/**。
 */
@RestController
public class LeaderController {

    private final ReviewService reviewService;

    public LeaderController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /** 本院报名列表（默认筛待初审由前端控制，服务端支持状态筛选） */
    @GetMapping("/leader/registrations")
    public Result list(@RequestParam(required = false) Long meetId,
                       @RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "10") int size) {
        PageVO<RegistrationVO> result = reviewService.leaderList(meetId, status, page, size);
        return Result.ok(result);
    }

    /** 本院报名详情与审核历史 */
    @GetMapping("/leader/registrations/{id}")
    public Result detail(@PathVariable Long id) {
        RegistrationDetailVO detail = reviewService.detail(id);
        return Result.ok(detail);
    }

    /** 初审：仅本院 PENDING_LEADER；驳回原因必填 */
    @PostMapping("/leader/registrations/{id}/review")
    public Result review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        reviewService.leaderReview(id, request);
        return Result.ok("初审完成", null);
    }
}
