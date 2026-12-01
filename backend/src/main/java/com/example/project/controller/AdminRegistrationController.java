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
 * 管理员·报名复核接口：/admin/registrations/**。
 */
@RestController
public class AdminRegistrationController {

    private final ReviewService reviewService;

    public AdminRegistrationController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /** 全部报名及筛选（含 rejectReason） */
    @GetMapping("/admin/registrations")
    public Result list(@RequestParam(required = false) Long meetId,
                       @RequestParam(required = false) Long eventId,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "10") int size) {
        PageVO<RegistrationVO> result =
                reviewService.adminList(meetId, eventId, status, keyword, page, size);
        return Result.ok(result);
    }

    /** 报名详情和历史 */
    @GetMapping("/admin/registrations/{id}")
    public Result detail(@PathVariable Long id) {
        RegistrationDetailVO detail = reviewService.detail(id);
        return Result.ok(detail);
    }

    /** 复核：仅 PENDING_ADMIN；驳回原因必填 */
    @PostMapping("/admin/registrations/{id}/review")
    public Result review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        reviewService.adminReview(id, request);
        return Result.ok("复核完成", null);
    }
}
