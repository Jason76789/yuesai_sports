package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 组内成员 VO（赛程展示/导出用）。
 */
@Data
public class ScheduleMemberVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long groupId;

    private Long registrationId;

    private Integer positionNo;

    private String realName;

    private String departmentName;

    /** 参赛号 R%06d */
    private String participantNo;
}
