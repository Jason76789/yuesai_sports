package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.dto.AnnouncementUpsertRequest;
import com.example.project.service.AnnouncementService;
import com.example.project.service.OperationLogService;
import com.example.project.vo.AnnouncementVO;
import com.example.project.vo.OperationLogVO;
import com.example.project.vo.PageVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员·公告与操作日志接口：/admin/meets/{id}/announcements /admin/announcements/{id} /operation-logs。
 */
@RestController
public class AdminAnnouncementController {

    private final AnnouncementService announcementService;

    private final OperationLogService operationLogService;

    public AdminAnnouncementController(AnnouncementService announcementService,
                                       OperationLogService operationLogService) {
        this.announcementService = announcementService;
        this.operationLogService = operationLogService;
    }

    /** 公告列表（含草稿） */
    @GetMapping("/admin/meets/{id}/announcements")
    public Result list(@PathVariable Long id,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "10") int size) {
        PageVO<AnnouncementVO> result = announcementService.adminList(id, page, size);
        return Result.ok(result);
    }

    /** 新建公告（草稿或直接发布） */
    @PostMapping("/admin/meets/{id}/announcements")
    public Result create(@PathVariable Long id, @Valid @RequestBody AnnouncementUpsertRequest request) {
        return Result.ok("公告已创建", announcementService.create(id, request));
    }

    /** 修改公告、发布或撤回 */
    @PutMapping("/admin/announcements/{id}")
    public Result update(@PathVariable Long id, @Valid @RequestBody AnnouncementUpsertRequest request) {
        return Result.ok("公告已更新", announcementService.update(id, request));
    }

    /** 查询本届业务日志（可按业务类型/动作筛选） */
    @GetMapping("/admin/meets/{id}/operation-logs")
    public Result logs(@PathVariable Long id,
                       @RequestParam(required = false) String businessType,
                       @RequestParam(required = false) String action,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "10") int size) {
        PageVO<OperationLogVO> result = operationLogService.listByMeet(id, businessType, action, page, size);
        return Result.ok(result);
    }
}
