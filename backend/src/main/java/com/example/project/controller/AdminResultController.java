package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.dto.ResultBatchSaveRequest;
import com.example.project.dto.ResultUnpublishRequest;
import com.example.project.service.ResultService;
import com.example.project.vo.ResultVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理员·成绩管理接口：/admin/events/{id}/results/**。
 */
@RestController
public class AdminResultController {

    private final ResultService resultService;

    public AdminResultController(ResultService resultService) {
        this.resultService = resultService;
    }

    /** 参赛名单和成绩草稿 */
    @GetMapping("/admin/events/{id}/results")
    public Result list(@PathVariable Long id) {
        List<ResultVO> list = resultService.adminList(id);
        return Result.ok(list);
    }

    /** 批量保存草稿成绩（RUNNING 且赛程已发布；整批成功或全回滚；记录 UPDATE 前后值） */
    @PutMapping("/admin/events/{id}/results")
    public Result saveBatch(@PathVariable Long id,
                            @Valid @RequestBody ResultBatchSaveRequest request) {
        resultService.saveBatch(id, request);
        return Result.ok("成绩已保存", null);
    }

    /** 发布成绩（全体状态齐全后计算排名、积分、纪录，写 PUBLISH 日志） */
    @PostMapping("/admin/events/{id}/results/publish")
    public Result publish(@PathVariable Long id) {
        resultService.publish(id);
        return Result.ok("成绩已发布", null);
    }

    /** 撤销发布（RUNNING 时填原因，写 UNPUBLISH 日志） */
    @PostMapping("/admin/events/{id}/results/unpublish")
    public Result unpublish(@PathVariable Long id,
                            @Valid @RequestBody ResultUnpublishRequest request) {
        resultService.unpublish(id, request);
        return Result.ok("成绩发布已撤销", null);
    }
}
