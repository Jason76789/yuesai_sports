package com.example.project.service.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 赛程生成结果计划（纯数据载体，便于单测）。
 */
public class ScheduleGenerator {

    private ScheduleGenerator() {
    }

    /** 候选时段引用（含场地信息） */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SlotRef implements Serializable {
        private Long slotId;
        private Long venueId;
        private Boolean venueEnabled;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer sortOrder;
    }

    /** 参赛者引用 */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RegRef implements Serializable {
        private Long registrationId;
        private Long userId;
        private String studentNo;
    }

    /** 单个项目的生成输入 */
    @Data
    public static class EventPlanInput implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long eventId;
        private String eventName;
        private String type;
        private Integer groupCapacity;
        private List<RegRef> registrations = new ArrayList<>();
        private List<SlotRef> slots = new ArrayList<>();
    }

    /** 计划成员 */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlannedMember implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long registrationId;
        private Integer positionNo;
    }

    /** 计划分组 */
    @Data
    public static class PlannedGroup implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long eventId;
        private Integer groupNo;
        /** 选用的候选时段，未安排为 null */
        private Long slotId;
        private String unassignedReason;
        private List<PlannedMember> members = new ArrayList<>();
    }

    /** 整届生成计划 */
    @Data
    public static class GenerationPlan implements Serializable {
        private static final long serialVersionUID = 1L;
        private List<PlannedGroup> groups = new ArrayList<>();

        public int groupCount() {
            return groups.size();
        }

        public long assignedCount() {
            return groups.stream().filter(g -> g.getSlotId() != null).count();
        }
    }

    /**
     * 生成赛程计划（纯算法，无副作用，可单测）：
     * 按固定排序（学号→报名ID）切组，组数 = ceil(N/K)；
     * 逐组按 sort_order 尝试候选时段，校验场地启用、场地时间不重叠、运动员时段不冲突；
     * 径赛/田赛 position_no 均为 1..成员数（道次/出场序）；未找到时段保留未安排并记录原因。
     *
     * @param inputs 各项目生成输入（方法内按 eventId 排序处理）
     * @return 整届生成计划
     */
    public static GenerationPlan generate(List<EventPlanInput> inputs) {
        GenerationPlan plan = new GenerationPlan();
        // 本轮已占用时段（跨项目共用，用于场地重叠与运动员冲突判定）
        List<SlotRef> usedSlots = new ArrayList<>();
        // 运动员（userId）→ 已安排时段列表
        java.util.Map<Long, List<SlotRef>> athleteAssignments = new java.util.HashMap<>();

        List<EventPlanInput> ordered = new ArrayList<>(inputs);
        ordered.sort(java.util.Comparator.comparing(EventPlanInput::getEventId));

        for (EventPlanInput input : ordered) {
            int capacity = input.getGroupCapacity() == null || input.getGroupCapacity() < 1
                    ? 1 : input.getGroupCapacity();
            List<RegRef> regs = new ArrayList<>(input.getRegistrations());
            // 固定排序：学号（空排最后）→ 报名 ID
            regs.sort(java.util.Comparator
                    .comparing(RegRef::getStudentNo,
                            java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()))
                    .thenComparing(RegRef::getRegistrationId));

            int groupCount = regs.isEmpty() ? 0 : (regs.size() + capacity - 1) / capacity;
            int cursor = 0;
            for (int groupNo = 1; groupNo <= groupCount; groupNo++) {
                PlannedGroup group = new PlannedGroup();
                group.setEventId(input.getEventId());
                group.setGroupNo(groupNo);
                List<RegRef> members = regs.subList(cursor, Math.min(cursor + capacity, regs.size()));
                cursor += members.size();

                SlotRef chosen = null;
                // 候选块按编排尝试顺序排序
                List<SlotRef> slots = new ArrayList<>(input.getSlots());
                slots.sort(java.util.Comparator
                        .comparing(SlotRef::getSortOrder,
                                java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()))
                        .thenComparing(SlotRef::getSlotId));
                for (SlotRef slot : slots) {
                    if (!Boolean.TRUE.equals(slot.getVenueEnabled())) {
                        continue;
                    }
                    if (overlapsAny(usedSlots, slot)) {
                        continue;
                    }
                    if (anyAthleteConflict(athleteAssignments, members, slot)) {
                        continue;
                    }
                    chosen = slot;
                    break;
                }

                if (chosen == null) {
                    group.setUnassignedReason("没有可用候选时段（场地停用或与已安排时段冲突）");
                } else {
                    group.setSlotId(chosen.getSlotId());
                    usedSlots.add(chosen);
                    for (int i = 0; i < members.size(); i++) {
                        RegRef reg = members.get(i);
                        group.getMembers().add(new PlannedMember(reg.getRegistrationId(), i + 1));
                        athleteAssignments.computeIfAbsent(reg.getUserId(), k -> new ArrayList<>()).add(chosen);
                    }
                }
                plan.getGroups().add(group);
            }
        }
        return plan;
    }

    /** 场地重叠：同一场地且时间区间相交（首尾相接不算冲突） */
    private static boolean overlapsAny(List<SlotRef> used, SlotRef candidate) {
        for (SlotRef u : used) {
            if (!u.getVenueId().equals(candidate.getVenueId())) {
                continue;
            }
            if (u.getStartTime().isBefore(candidate.getEndTime())
                    && candidate.getStartTime().isBefore(u.getEndTime())) {
                return true;
            }
        }
        return false;
    }

    /** 运动员冲突：任一成员已有安排的时段与候选块相交 */
    private static boolean anyAthleteConflict(java.util.Map<Long, List<SlotRef>> assignments,
                                              List<RegRef> members, SlotRef candidate) {
        for (RegRef member : members) {
            List<SlotRef> assigned = assignments.get(member.getUserId());
            if (assigned == null) {
                continue;
            }
            for (SlotRef u : assigned) {
                if (u.getStartTime().isBefore(candidate.getEndTime())
                        && candidate.getStartTime().isBefore(u.getEndTime())) {
                    return true;
                }
            }
        }
        return false;
    }
}
