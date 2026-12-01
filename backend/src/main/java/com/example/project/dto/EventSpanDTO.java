package com.example.project.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 运动员已报项目的预计/实际时段载体，用于兼项时间冲突校验。
 */
@Data
public class EventSpanDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long eventId;

    private String eventName;

    /** 项目预计开始 */
    private LocalDateTime expectedStart;

    /** 项目预计结束 */
    private LocalDateTime expectedEnd;

    /** 已编排的实际开始（赛程生成后非空，优先于预计时段） */
    private LocalDateTime actualStart;

    /** 已编排的实际结束 */
    private LocalDateTime actualEnd;
}
