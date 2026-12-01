package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.dto.ScheduleGenerateRequest;
import com.example.project.dto.ScheduleGroupAdjustRequest;
import com.example.project.service.ScheduleService;
import com.example.project.vo.ScheduleVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员·赛程编排接口：生成/调整/发布/撤销/导出。
 */
@RestController
public class AdminScheduleController {

    private final ScheduleService scheduleService;

    public AdminScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    /** 草稿/正式赛程及未安排信息、scheduleVersion */
    @GetMapping("/admin/meets/{id}/schedule")
    public Result getSchedule(@PathVariable Long id) {
        return Result.ok(scheduleService.adminSchedule(id));
    }

    /** 生成初稿（CLOSED 且截止已到、审核完成后替换草稿；携带 scheduleVersion） */
    @PostMapping("/admin/meets/{id}/schedule/generate")
    public Result generate(@PathVariable Long id,
                           @Valid @RequestBody ScheduleGenerateRequest request) {
        ScheduleVO vo = scheduleService.generate(id, request);
        String message = vo.getUnassigned() == null || vo.getUnassigned().isEmpty()
                ? "赛程初稿已生成"
                : String.format("已生成赛程初稿，存在 %d 组未安排", vo.getUnassigned().size());
        return Result.ok(message, vo);
    }

    /** 单组调整：仅改 slotId 与组内顺序（携带 scheduleVersion） */
    @PutMapping("/admin/schedule-groups/{id}")
    public Result adjustGroup(@PathVariable Long id,
                              @Valid @RequestBody ScheduleGroupAdjustRequest request) {
        scheduleService.adjustGroup(id, request);
        return Result.ok("分组已调整", null);
    }

    /** 发布（全量校验后发布；0 参赛项目设 NOT_REQUIRED） */
    @PostMapping("/admin/meets/{id}/schedule/publish")
    public Result publish(@PathVariable Long id,
                          @Valid @RequestBody ScheduleGenerateRequest request) {
        return Result.ok("赛程已发布", scheduleService.publish(id, request));
    }

    /** 撤销发布（CLOSED 且全届无成绩记录；无参赛项目恢复 DRAFT） */
    @PostMapping("/admin/meets/{id}/schedule/unpublish")
    public Result unpublish(@PathVariable Long id,
                            @Valid @RequestBody ScheduleGenerateRequest request) {
        scheduleService.unpublish(id, request);
        return Result.ok("赛程发布已撤销", null);
    }

    /** 导出已发布秩序册 Excel（正式数据重新查库） */
    @GetMapping("/admin/meets/{id}/schedule/export")
    public void export(@PathVariable Long id, HttpServletResponse response) {
        scheduleService.exportXlsx(id, response);
    }
}
