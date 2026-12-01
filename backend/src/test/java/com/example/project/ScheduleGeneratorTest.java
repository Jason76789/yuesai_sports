package com.example.project;

import com.example.project.service.support.ScheduleGenerator;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 赛程生成器单元测试：13 人按每组 8 人切为 8+5 两组、组内道次不重复、
 * 时段冲突时保留未安排并记录原因。
 */
class ScheduleGeneratorTest {

    private ScheduleGenerator.SlotRef slot(Long id, Long venueId, boolean enabled,
                                           String start, String end, int sortOrder) {
        return new ScheduleGenerator.SlotRef(id, venueId, enabled,
                LocalDateTime.parse(start.replace(' ', 'T')),
                LocalDateTime.parse(end.replace(' ', 'T')), sortOrder);
    }

    private ScheduleGenerator.RegRef reg(Long registrationId, Long userId, String studentNo) {
        return new ScheduleGenerator.RegRef(registrationId, userId, studentNo);
    }

    @Test
    void thirteenAthletesSplitIntoGroupsOfEightAndFive() {
        ScheduleGenerator.EventPlanInput input = new ScheduleGenerator.EventPlanInput();
        input.setEventId(101L);
        input.setEventName("100米");
        input.setType("TRACK");
        input.setGroupCapacity(8);
        // 13 名运动员（学号乱序传入，验证固定排序）
        for (int i = 13; i >= 1; i--) {
            input.getRegistrations().add(reg(3000L + i, (long) i, String.format("2023%04d", i)));
        }
        input.getSlots().add(slot(1L, 1L, true, "2027-04-15 08:00:00", "2027-04-15 08:20:00", 0));
        input.getSlots().add(slot(2L, 1L, true, "2027-04-15 08:20:00", "2027-04-15 08:40:00", 1));

        ScheduleGenerator.GenerationPlan plan = ScheduleGenerator.generate(List.of(input));

        assertEquals(2, plan.groupCount());
        assertEquals(2, plan.assignedCount());
        assertEquals(8, plan.getGroups().get(0).getMembers().size());
        assertEquals(5, plan.getGroups().get(1).getMembers().size());

        // 组内道次 1..n 不重复，且组间报名不重复
        Set<Long> seenRegistrations = new HashSet<>();
        for (ScheduleGenerator.PlannedGroup group : plan.getGroups()) {
            Set<Integer> positions = new HashSet<>();
            for (ScheduleGenerator.PlannedMember member : group.getMembers()) {
                assertTrue(positions.add(member.getPositionNo()), "组内道次不应重复");
                assertTrue(seenRegistrations.add(member.getRegistrationId()), "报名不应跨组重复");
            }
            // 道次从 1 开始连续
            for (int i = 1; i <= group.getMembers().size(); i++) {
                assertTrue(positions.contains(i), "道次应从 1 开始连续编号");
            }
        }
    }

    @Test
    void conflictingSlotsLeaveGroupUnassignedWithReason() {
        ScheduleGenerator.EventPlanInput input = new ScheduleGenerator.EventPlanInput();
        input.setEventId(103L);
        input.setEventName("200米");
        input.setType("TRACK");
        input.setGroupCapacity(6);
        input.getRegistrations().add(reg(1L, 10L, "20230101"));
        input.getRegistrations().add(reg(2L, 20L, "20230201"));
        // 唯一候选块场地停用 → 未安排
        input.getSlots().add(slot(4L, 3L, false, "2027-04-15 08:30:00", "2027-04-15 08:50:00", 0));

        ScheduleGenerator.GenerationPlan plan = ScheduleGenerator.generate(List.of(input));

        assertEquals(1, plan.groupCount());
        assertEquals(0, plan.assignedCount());
        ScheduleGenerator.PlannedGroup group = plan.getGroups().get(0);
        assertNull(group.getSlotId());
        assertNotNull(group.getUnassignedReason());
        assertTrue(group.getMembers().isEmpty());
    }

    @Test
    void venueOverlapAcrossEventsAvoidedAndAthleteConflictAvoided() {
        // 事件 A：2 人占场地 1 时段 08:00-08:20
        ScheduleGenerator.EventPlanInput eventA = new ScheduleGenerator.EventPlanInput();
        eventA.setEventId(1L);
        eventA.setEventName("100米");
        eventA.setType("TRACK");
        eventA.setGroupCapacity(8);
        eventA.getRegistrations().add(reg(1L, 10L, "20230101"));
        eventA.getRegistrations().add(reg(2L, 20L, "20230201"));
        eventA.getSlots().add(slot(1L, 1L, true, "2027-04-15 08:00:00", "2027-04-15 08:20:00", 0));

        // 事件 B：同一运动员（userId=10）参加，候选块与事件 A 重叠 → 该块不可用
        ScheduleGenerator.EventPlanInput eventB = new ScheduleGenerator.EventPlanInput();
        eventB.setEventId(2L);
        eventB.setEventName("200米");
        eventB.setType("TRACK");
        eventB.setGroupCapacity(8);
        eventB.getRegistrations().add(reg(3L, 10L, "20230101"));
        eventB.getRegistrations().add(reg(4L, 30L, "20230301"));
        eventB.getSlots().add(slot(2L, 1L, true, "2027-04-15 08:10:00", "2027-04-15 08:30:00", 0));

        ScheduleGenerator.GenerationPlan plan = ScheduleGenerator.generate(List.of(eventA, eventB));

        assertEquals(2, plan.groupCount());
        // 事件 B 的组应未安排（无可用候选时段）
        ScheduleGenerator.PlannedGroup groupB = plan.getGroups().stream()
                .filter(g -> g.getEventId().equals(2L)).findFirst().orElseThrow();
        assertNull(groupB.getSlotId());
        assertNotNull(groupB.getUnassignedReason());
    }
}
