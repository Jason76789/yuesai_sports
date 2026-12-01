package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.service.RegistrationService;
import com.example.project.vo.PageVO;
import com.example.project.vo.RegistrationVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 运动员报名接口：/events/{id}/registration /registrations/mine /withdraw。
 */
@RestController
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    /** 本人报名/重提（不接受用户 ID、院系 ID 与审核状态，后端从登录态读取） */
    @PostMapping("/events/{id}/registration")
    public Result submit(@PathVariable Long id) {
        RegistrationVO vo = registrationService.submit(id);
        return Result.ok("报名成功，等待院系审核", vo);
    }

    /** 我的报名（可按赛事、状态筛选） */
    @GetMapping("/registrations/mine")
    public Result mine(@RequestParam(required = false) Long meetId,
                       @RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "10") int size) {
        PageVO<RegistrationVO> result = registrationService.mine(meetId, status, page, size);
        return Result.ok(result);
    }

    /** 撤回本人报名（仍在报名期内） */
    @PostMapping("/registrations/{id}/withdraw")
    public Result withdraw(@PathVariable Long id) {
        registrationService.withdraw(id);
        return Result.ok("报名已撤回", null);
    }
}
