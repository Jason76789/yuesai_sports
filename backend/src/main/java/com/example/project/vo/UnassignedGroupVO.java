package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 未安排分组信息（生成结果与发布校验提示用）。
 */
@Data
public class UnassignedGroupVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long eventId;

    private String eventName;

    private Integer groupNo;

    private String reason;

    public UnassignedGroupVO() {
    }

    public UnassignedGroupVO(Long eventId, String eventName, Integer groupNo, String reason) {
        this.eventId = eventId;
        this.eventName = eventName;
        this.groupNo = groupNo;
        this.reason = reason;
    }
}
