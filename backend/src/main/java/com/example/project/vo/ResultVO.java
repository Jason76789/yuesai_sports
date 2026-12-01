package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 成绩 VO：对外仅姓名/院系/参赛号/成绩数据，不含学号与手机号。
 */
@Data
public class ResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long registrationId;

    /** 参赛号 R%06d */
    private String participantNo;

    private String realName;

    private String departmentName;

    private Integer groupNo;

    private Integer positionNo;

    /** NORMAL / DNS / FOUL，未录入为 null */
    private String status;

    /** 成绩字符串（十进制字符串，避免浮点误差） */
    private String score;

    private Integer rankNo;

    /** 积分字符串 */
    private String points;

    private Integer recordBroken;
}
