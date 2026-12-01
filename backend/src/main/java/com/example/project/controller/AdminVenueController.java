package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.dto.EventSlotUpsertRequest;
import com.example.project.dto.VenueUpsertRequest;
import com.example.project.entity.EventSlot;
import com.example.project.entity.Venue;
import com.example.project.service.EventService;
import com.example.project.service.VenueService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理员·场地与候选时段接口：/admin/venues /admin/events/{id}/slots /admin/slots/{id}。
 */
@RestController
public class AdminVenueController {

    private final VenueService venueService;

    private final EventService eventService;

    public AdminVenueController(VenueService venueService, EventService eventService) {
        this.venueService = venueService;
        this.eventService = eventService;
    }

    /** 场地列表 */
    @GetMapping("/admin/venues")
    public Result listVenues() {
        List<Venue> list = venueService.list();
        return Result.ok(list);
    }

    /** 新增场地 */
    @PostMapping("/admin/venues")
    public Result createVenue(@Valid @RequestBody VenueUpsertRequest request) {
        return Result.ok("场地已创建", venueService.create(request));
    }

    /** 编辑/停用场地（无删除） */
    @PutMapping("/admin/venues/{id}")
    public Result updateVenue(@PathVariable Long id, @Valid @RequestBody VenueUpsertRequest request) {
        return Result.ok("场地已更新", venueService.update(id, request));
    }

    /** 项目候选时段列表 */
    @GetMapping("/admin/events/{id}/slots")
    public Result listSlots(@PathVariable Long id) {
        List<EventSlot> list = eventService.slotList(id);
        return Result.ok(list);
    }

    /** 新增候选块（立即校验类型、时间范围和道数） */
    @PostMapping("/admin/events/{id}/slots")
    public Result createSlot(@PathVariable Long id, @Valid @RequestBody EventSlotUpsertRequest request) {
        eventService.createSlot(id, request);
        return Result.ok("候选时段已创建", null);
    }

    /** 修改候选块（未被赛程引用） */
    @PutMapping("/admin/slots/{id}")
    public Result updateSlot(@PathVariable Long id, @Valid @RequestBody EventSlotUpsertRequest request) {
        eventService.updateSlot(id, request);
        return Result.ok("候选时段已更新", null);
    }

    /** 删除候选块（未被赛程引用） */
    @DeleteMapping("/admin/slots/{id}")
    public Result deleteSlot(@PathVariable Long id) {
        eventService.deleteSlot(id);
        return Result.ok("候选时段已删除", null);
    }
}
