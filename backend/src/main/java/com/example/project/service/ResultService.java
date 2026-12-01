package com.example.project.service;

import com.example.project.dto.ResultBatchSaveRequest;
import com.example.project.dto.ResultUnpublishRequest;
import com.example.project.vo.ResultVO;

import java.util.List;

/**
 * 成绩服务：批量录入/发布/撤销（赛事行锁 + 项目行锁，BigDecimal 全程计算）。
 */
public interface ResultService {

    /** 已发布项目成绩（通用查询；未发布返回空列表） */
    List<ResultVO> published(Long eventId);

    /** 管理端参赛名单与成绩草稿 */
    List<ResultVO> adminList(Long eventId);

    /** 批量保存草稿成绩：RUNNING 且赛程已发布；整批成功或全回滚；记录 UPDATE 前后值 */
    void saveBatch(Long eventId, ResultBatchSaveRequest request);

    /** 发布成绩：全体状态齐全后计算排名/积分/纪录 */
    void publish(Long eventId);

    /** 撤销发布：RUNNING 时填原因；清空名次/积分/纪录标记，保留原始成绩为草稿 */
    void unpublish(Long eventId, ResultUnpublishRequest request);
}
