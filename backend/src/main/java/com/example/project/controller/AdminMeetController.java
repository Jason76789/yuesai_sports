package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.dto.EventUpsertRequest;
import com.example.project.dto.MeetCreateRequest;
import com.example.project.dto.MeetTransitionRequest;
import com.example.project.dto.MeetUpdateRequest;
import com.example.project.service.EventService;
import com.example.project.service.MeetService;
import com.example.project.vo.EventVO;
import com.example.project.vo.MeetVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员·赛事与项目配置接口：/admin/meets /admin/events（配置类）。
 */
@RestController
public class AdminMeetController {

    private final MeetService meetService;

    private final EventService eventService;

    public AdminMeetController(MeetService meetService, EventService eventService) {
        this.meetService = meetService;
        this.eventService = eventService;
    }

    /** 全部赛事（含草稿） */
    @GetMapping("/admin/meets")
    public Result list() {
        return Result.ok(meetService.list());
    }

    /** 创建草稿赛事 */
    @PostMapping("/admin/meets")
    public Result create(@Valid @RequestBody MeetCreateRequest request) {
        MeetVO vo = meetService.create(request);
        return Result.ok("赛事已创建", vo);
    }

    /** 更新可编辑规则（报名开放后锁定兼项上限与积分方案） */
    @PutMapping("/admin/meets/{id}")
    public Result update(@PathVariable Long id, @Valid @RequestBody MeetUpdateRequest request) {
        return Result.ok("赛事已更新", meetService.update(id, request));
    }

    /** 状态流转（仅相邻状态及无成绩时 RUNNING→CLOSED） */
    @PostMapping("/admin/meets/{id}/transition")
    public Result transition(@PathVariable Long id, @Valid @RequestBody MeetTransitionRequest request) {
        meetService.transition(id, request);
        return Result.ok("赛事状态已变更", null);
    }

    /** 创建项目 */
    @PostMapping("/admin/meets/{id}/events")
    public Result createEvent(@PathVariable Long id, @Valid @RequestBody EventUpsertRequest request) {
        EventVO vo = eventService.create(id, request);
        return Result.ok("项目已创建", vo);
    }

    /** 编辑项目 */
    @PutMapping("/admin/events/{id}")
    public Result updateEvent(@PathVariable Long id, @Valid @RequestBody EventUpsertRequest request) {
        return Result.ok("项目已更新", eventService.update(id, request));
    }

    /** 删除项目（仅无报名、无赛程的草稿项目） */
    @DeleteMapping("/admin/events/{id}")
    public Result deleteEvent(@PathVariable Long id) {
        eventService.delete(id);
        return Result.ok("项目已删除", null);
    }

    /** 管理端项目候选时段列表（供配置页复用） */
    @GetMapping("/admin/meets/{id}/events")
    public Result listMeetEvents(@PathVariable Long id,
                                 @RequestParam(required = false) String genderGroup) {
        return Result.ok(eventService.listByMeet(id, genderGroup));
    }
}
