package com.example.project.service;

import com.example.project.vo.OperationLogVO;
import com.example.project.vo.PageVO;

/**
 * 业务操作日志服务。
 */
public interface OperationLogService {

    /** 按届查询业务日志（可按 businessType / action 筛选） */
    PageVO<OperationLogVO> listByMeet(Long meetId, String businessType, String action, int page, int size);
}
