package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.service.AnnouncementService;
import com.example.project.service.EventService;
import com.example.project.service.MeetService;
import com.example.project.service.ResultService;
import com.example.project.service.ScheduleService;
import com.example.project.service.StatisticsService;
import com.example.project.vo.EventVO;
import com.example.project.vo.MeetVO;
import com.example.project.vo.ScheduleVO;
import com.example.project.vo.StatisticsVO;
import com.example.project.vo.StandingsVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 通用查询接口（所有已登录角色）：/meets /events /schedule /results /standings /statistics /announcements。
 */
@RestController
public class MeetController {

    private final MeetService meetService;

    private final EventService eventService;

    private final ScheduleService scheduleService;

    private final ResultService resultService;

    private final StatisticsService statisticsService;

    private final AnnouncementService announcementService;

    public MeetController(MeetService meetService,
                          EventService eventService,
                          ScheduleService scheduleService,
                          ResultService resultService,
                          StatisticsService statisticsService,
                          AnnouncementService announcementService) {
        this.meetService = meetService;
        this.eventService = eventService;
        this.scheduleService = scheduleService;
        this.resultService = resultService;
        this.statisticsService = statisticsService;
        this.announcementService = announcementService;
    }

    /** 赛事列表（非管理员不显示草稿） */
    @GetMapping("/meets")
    public Result listMeets() {
        return Result.ok(meetService.list());
    }

    /** 赛事详情 */
    @GetMapping("/meets/{id}")
    public Result getMeet(@PathVariable Long id) {
        return Result.ok(meetService.get(id));
    }

    /** 项目列表（组别筛选） */
    @GetMapping("/meets/{id}/events")
    public Result listEvents(@PathVariable Long id,
                             @RequestParam(required = false) String genderGroup) {
        return Result.ok(eventService.listByMeet(id, genderGroup));
    }

    /** 项目详情 */
    @GetMapping("/events/{id}")
    public Result getEvent(@PathVariable Long id) {
        return Result.ok(eventService.get(id));
    }

    /** 已发布赛程（支持日期、场地、项目筛选） */
    @GetMapping("/meets/{id}/schedule")
    public Result getPublishedSchedule(@PathVariable Long id,
                                       @RequestParam(required = false) String date,
                                       @RequestParam(required = false) Long venueId,
                                       @RequestParam(required = false) Long eventId) {
        return Result.ok(scheduleService.published(id, date, venueId, eventId));
    }

    /** 已发布项目成绩 */
    @GetMapping("/events/{id}/results")
    public Result getPublishedResults(@PathVariable Long id) {
        return Result.ok(resultService.published(id));
    }

    /** 院系积分（按已发布成绩汇总） */
    @GetMapping("/meets/{id}/standings")
    public Result getStandings(@PathVariable Long id) {
        List<StandingsVO> standings = statisticsService.standings(id);
        return Result.ok(standings);
    }

    /** 已发布公告 */
    @GetMapping("/meets/{id}/announcements")
    public Result getAnnouncements(@PathVariable Long id) {
        return Result.ok(announcementService.published(id));
    }

    /** 报名统计 + 审核分布（按角色过滤） */
    @GetMapping("/meets/{id}/statistics")
    public Result getStatistics(@PathVariable Long id) {
        StatisticsVO overview = statisticsService.overview(id);
        return Result.ok(overview);
    }
}
