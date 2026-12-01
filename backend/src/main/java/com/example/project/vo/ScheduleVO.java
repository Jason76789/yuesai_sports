package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 赛程 VO：分组列表 + 版本号 + 未安排信息。
 */
@Data
public class ScheduleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long meetId;

    private String meetName;

    private String scheduleStatus;

    private Integer scheduleVersion;

    private List<ScheduleGroupVO> groups = new ArrayList<>();

    private List<UnassignedGroupVO> unassigned = new ArrayList<>();

    /** 已安排组数（发布结果回显用） */
    private Integer assignedCount;

    /** 总组数 */
    private Integer groupCount;
}
