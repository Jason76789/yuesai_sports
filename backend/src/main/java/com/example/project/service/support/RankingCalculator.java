package com.example.project.service.support;

import com.example.project.entity.ResultEntity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 排名与积分计算器（纯函数，可单测）：
 * - 竞赛排名（并列跳号：1,2,2,4），同分按 BigDecimal.compareTo 判等；
 * - 并列组积分 =（第 r..r+n-1 名次积分之和）/ n，HALF_UP 保留 4 位；超出积分方案名次为 0；
 * - 破纪录：严格优于历史纪录（ASC 小于 / DESC 大于）才标记，持平不算；
 * - DNS / FOUL：名次为空、积分 0、不参与破纪录。
 */
public final class RankingCalculator {

    private RankingCalculator() {
    }

    /** 单条计算结果 */
    public static class RankOutcome {
        private Integer rankNo;
        private BigDecimal points;
        private int recordBroken;

        public Integer getRankNo() {
            return rankNo;
        }

        public BigDecimal getPoints() {
            return points;
        }

        public int getRecordBroken() {
            return recordBroken;
        }
    }

    /**
     * 计算某个项目全部成绩的名次/积分/破纪录。
     *
     * @param rankingDirection ASC 小值优先 / DESC 大值优先
     * @param recordValue      历史纪录（可空，表示无基准）
     * @param pointsRule       积分方案，下标 0 对应第 1 名，如 [9,7,6,5,4,3,2,1]
     * @param results          该项目全部成绩（含 DNS/FOUL）
     * @return registrationId -> 计算结果
     */
    public static Map<Long, RankOutcome> calculate(String rankingDirection,
                                                   BigDecimal recordValue,
                                                   List<BigDecimal> pointsRule,
                                                   List<ResultEntity> results) {
        boolean asc = "ASC".equalsIgnoreCase(rankingDirection);
        Map<Long, RankOutcome> outcomeMap = new HashMap<>();

        // 正常成绩按方向排序（score 非 null 才参与排名）
        List<ResultEntity> normal = new ArrayList<>();
        for (ResultEntity result : results) {
            if ("NORMAL".equals(result.getStatus()) && result.getScore() != null) {
                normal.add(result);
            } else {
                // DNS / FOUL：名次空、积分 0
                RankOutcome outcome = new RankOutcome();
                outcome.rankNo = null;
                outcome.points = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
                outcome.recordBroken = 0;
                outcomeMap.put(result.getRegistrationId(), outcome);
            }
        }
        Comparator<ResultEntity> comparator = Comparator.comparing(ResultEntity::getScore);
        if (!asc) {
            comparator = comparator.reversed();
        }
        normal.sort(comparator);

        // 竞赛排名：同分并列，下一名跳号
        int index = 0;
        while (index < normal.size()) {
            // 收集同分组
            int end = index;
            while (end < normal.size()
                    && normal.get(end).getScore().compareTo(normal.get(index).getScore()) == 0) {
                end++;
            }
            int groupSize = end - index;
            int startRank = index + 1;

            // 并列组积分 =（第 r..r+n-1 名次积分之和）/ n，HALF_UP 4 位
            BigDecimal sum = BigDecimal.ZERO;
            for (int rank = startRank; rank < startRank + groupSize; rank++) {
                sum = sum.add(pointsForRank(pointsRule, rank));
            }
            BigDecimal avg = sum.divide(BigDecimal.valueOf(groupSize), 4, RoundingMode.HALF_UP);

            for (int i = index; i < end; i++) {
                ResultEntity result = normal.get(i);
                RankOutcome outcome = new RankOutcome();
                outcome.rankNo = startRank;
                outcome.points = avg;
                outcome.recordBroken = isRecordBroken(result.getScore(), recordValue, asc) ? 1 : 0;
                outcomeMap.put(result.getRegistrationId(), outcome);
            }
            index = end;
        }
        return outcomeMap;
    }

    /** 第 rank 名的积分（超出积分方案为 0） */
    private static BigDecimal pointsForRank(List<BigDecimal> pointsRule, int rank) {
        if (pointsRule == null || rank < 1 || rank > pointsRule.size()) {
            return BigDecimal.ZERO;
        }
        BigDecimal points = pointsRule.get(rank - 1);
        return points == null ? BigDecimal.ZERO : points;
    }

    /** 严格优于历史纪录才标记破纪录；无纪录基准返回 false */
    private static boolean isRecordBroken(BigDecimal score, BigDecimal record, boolean asc) {
        if (record == null || score == null) {
            return false;
        }
        int cmp = score.compareTo(record);
        return asc ? cmp < 0 : cmp > 0;
    }
}
