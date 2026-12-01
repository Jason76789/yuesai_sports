package com.example.project;

import com.example.project.entity.ResultEntity;
import com.example.project.service.support.RankingCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 排名积分计算单元测试：并列 1/2/2/4 名次与并列 6.5 分用例。
 * 积分方案 [9,7,6,5,4,3,2,1]；成绩方向 ASC（径赛计时，小值优先）。
 */
class RankingCalculatorTest {

    private ResultEntity normal(Long registrationId, String score) {
        ResultEntity result = new ResultEntity();
        result.setRegistrationId(registrationId);
        result.setStatus("NORMAL");
        result.setScore(new BigDecimal(score));
        return result;
    }

    private ResultEntity abnormal(Long registrationId, String status) {
        ResultEntity result = new ResultEntity();
        result.setRegistrationId(registrationId);
        result.setStatus(status);
        result.setScore(null);
        return result;
    }

    @Test
    void tiedSecondPlaceSharesPoints() {
        List<BigDecimal> pointsRule = List.of(
                new BigDecimal("9"), new BigDecimal("7"), new BigDecimal("6"),
                new BigDecimal("5"), new BigDecimal("4"), new BigDecimal("3"),
                new BigDecimal("2"), new BigDecimal("1"));

        List<ResultEntity> results = List.of(
                normal(1L, "12.100"),
                normal(2L, "12.300"),
                normal(3L, "12.300"),
                normal(4L, "12.900"),
                normal(5L, "13.100"),
                normal(6L, "13.400"),
                normal(7L, "13.700"),
                abnormal(8L, "DNS"),
                abnormal(9L, "FOUL"));

        Map<Long, RankingCalculator.RankOutcome> outcomes =
                RankingCalculator.calculate("ASC", new BigDecimal("11.800"), pointsRule, results);

        // 竞赛排名并列跳号：1,2,2,4,5,6,7
        assertEquals(1, outcomes.get(1L).getRankNo());
        assertEquals(2, outcomes.get(2L).getRankNo());
        assertEquals(2, outcomes.get(3L).getRankNo());
        assertEquals(4, outcomes.get(4L).getRankNo());
        assertEquals(5, outcomes.get(5L).getRankNo());

        // 并列组积分 = (7+6)/2 = 6.5000（HALF_UP 4 位）
        assertEquals(0, new BigDecimal("6.5000").compareTo(outcomes.get(2L).getPoints()));
        assertEquals(0, new BigDecimal("6.5000").compareTo(outcomes.get(3L).getPoints()));
        assertEquals(0, new BigDecimal("9.0000").compareTo(outcomes.get(1L).getPoints()));
        assertEquals(0, new BigDecimal("5.0000").compareTo(outcomes.get(4L).getPoints()));

        // DNS / FOUL：名次为空、积分 0
        assertNull(outcomes.get(8L).getRankNo());
        assertEquals(0, BigDecimal.ZERO.compareTo(outcomes.get(8L).getPoints()));
        assertNull(outcomes.get(9L).getRankNo());
        assertEquals(0, BigDecimal.ZERO.compareTo(outcomes.get(9L).getPoints()));
    }

    @Test
    void recordBrokenOnlyWhenStrictlyBetter() {
        List<BigDecimal> pointsRule = List.of(new BigDecimal("9"));
        List<ResultEntity> results = List.of(
                normal(1L, "11.500"),   // 严格优于 11.800 → 破纪录
                normal(2L, "11.800"));  // 持平纪录 → 不标记

        Map<Long, RankingCalculator.RankOutcome> outcomes =
                RankingCalculator.calculate("ASC", new BigDecimal("11.800"), pointsRule, results);

        assertEquals(1, outcomes.get(1L).getRecordBroken());
        assertEquals(0, outcomes.get(2L).getRecordBroken());
    }

    @Test
    void descendingDirectionPrefersLargerValue() {
        List<BigDecimal> pointsRule = List.of(new BigDecimal("9"), new BigDecimal("7"));
        List<ResultEntity> results = List.of(
                normal(1L, "5.200"),
                normal(2L, "6.100"));

        Map<Long, RankingCalculator.RankOutcome> outcomes =
                RankingCalculator.calculate("DESC", null, pointsRule, results);

        assertEquals(1, outcomes.get(2L).getRankNo());
        assertEquals(2, outcomes.get(1L).getRankNo());
    }

    @Test
    void ranksBeyondPointsRuleGetZero() {
        List<BigDecimal> pointsRule = List.of(new BigDecimal("9"), new BigDecimal("7"));
        List<ResultEntity> results = List.of(
                normal(1L, "10.0"),
                normal(2L, "11.0"),
                normal(3L, "12.0"));

        Map<Long, RankingCalculator.RankOutcome> outcomes =
                RankingCalculator.calculate("ASC", null, pointsRule, results);

        assertEquals(0, new BigDecimal("9.0000").compareTo(outcomes.get(1L).getPoints()));
        assertEquals(0, new BigDecimal("7.0000").compareTo(outcomes.get(2L).getPoints()));
        assertEquals(0, BigDecimal.ZERO.compareTo(outcomes.get(3L).getPoints()));
        assertTrue(outcomes.get(3L).getRankNo() == 3);
    }
}
