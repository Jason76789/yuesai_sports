package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 赛程分组 VO：含场地/时段与成员，未安排组带原因。
 */
@Data
public class ScheduleGroupVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long eventId;

    private String eventName;

    private Integer groupNo;

    private Long slotId;

    private Long venueId;

    private String venueName;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String unassignedReason;

    private List<ScheduleMemberVO> members = new ArrayList<>();
}
