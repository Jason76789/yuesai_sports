package com.example.project.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 赛程分组：一个项目分多组；slot_id 为 NULL 表示未安排（附原因）。
 */
@Data
@TableName("schedule_group")
public class ScheduleGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long eventId;

    /** 组号，从 1 开始 */
    private Integer groupNo;

    /** 选用的候选时段，未安排为 NULL */
    private Long slotId;

    /** 未安排原因 */
    private String unassignedReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
