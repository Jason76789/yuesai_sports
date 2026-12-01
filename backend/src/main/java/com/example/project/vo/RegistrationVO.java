package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报名展示 VO：含两级审核意见与计算字段 rejectReason。
 */
@Data
public class RegistrationVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long eventId;

    private String eventName;

    private String eventGender;

    private Long meetId;

    private String meetName;

    private Long userId;

    private String realName;

    /** 运动员学号（仅审核方可见） */
    private String studentNo;

    private Long departmentId;

    private String departmentName;

    private String status;

    private String leaderOpinion;

    private String adminOpinion;

    /** 计算字段：REJECTED 且本轮复核驳回取 adminOpinion，否则取本轮 leaderOpinion；非驳回为 null */
    private String rejectReason;

    /** 参赛号：R%06d（报名 ID 格式化） */
    private String participantNo;

    private LocalDateTime submittedAt;

    private LocalDateTime leaderReviewTime;

    private LocalDateTime adminReviewTime;

    /** 由服务层按 rejectReason 规则填充 */
    public void fillRejectReason() {
        if ("REJECTED".equals(this.status)) {
            this.rejectReason = this.adminOpinion != null ? this.adminOpinion : this.leaderOpinion;
        } else {
            this.rejectReason = null;
        }
    }

    /** 填充参赛号 */
    public void fillParticipantNo() {
        if (this.id != null) {
            this.participantNo = String.format("R%06d", this.id);
        }
    }
}
