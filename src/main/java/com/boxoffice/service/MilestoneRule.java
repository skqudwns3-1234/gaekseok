package com.boxoffice.service;

import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.Milestone;
import com.boxoffice.dto.TrendRow;

/**
 * 관객 돌파 계산 (06_compare, BR-09). DB를 쓰지 않는다 — MovieService.build가 만든 흥행 추이를 읽는다.
 * 돌파일은 "바로 전날 줄이 있고, 전날 누적 < 기준 ≤ 그날 누적"인 날이다.
 */
public final class MilestoneRule {

    private MilestoneRule() {
    }

    /** @param trend 이른 날부터, 10위 밖 구간(gap)이 사이에 들어 있는 추이 */
    public static List<Milestone> of(List<TrendRow> trend) {
        List<Milestone> result = new ArrayList<>();
        for (int level : Milestone.LEVELS) {
            result.add(find(trend, level));
        }
        return result;
    }

    private static Milestone find(List<TrendRow> trend, int level) {
        TrendRow before = null;
        TrendRow gap = null;
        for (TrendRow row : trend) {
            if (row.isGap()) {
                gap = row;
                continue;
            }
            if (row.getAudiAcc() >= level) {
                if (before == null) {
                    return new Milestone(level, Milestone.State.BEFORE);
                }
                if (gap == null) {
                    return new Milestone(level, Milestone.State.DONE, row.getDay(), row.getDayText(), row.getNth());
                }
                return new Milestone(level, gap.isUnknown() ? Milestone.State.UNKNOWN : Milestone.State.OUTSIDE);
            }
            before = row;
            gap = null;
        }
        return new Milestone(level, Milestone.State.NOT_YET);
    }
}
