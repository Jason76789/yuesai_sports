package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作日志 VO。
 */
@Data
public class OperationLogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long meetId;

    private String businessType;

    private Long businessId;

    private String action;

    private String operatorName;

    private String reason;

    private String beforeData;

    private String afterData;

    private LocalDateTime createTime;
}
