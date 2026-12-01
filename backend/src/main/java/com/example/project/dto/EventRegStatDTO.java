package com.example.project.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 项目报名统计载体（缓存内容的一部分）。
 */
@Data
public class EventRegStatDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long eventId;

    private String eventName;

    private String genderGroup;

    /** 有效报名人数（三种有效状态） */
    private Long validCount;
}
