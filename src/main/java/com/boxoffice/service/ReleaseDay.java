package com.boxoffice.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

/**
 * 개봉 N일차 (BR-06) — 02 순위표, 03 상세, 06 비교가 같이 쓴다. DB를 쓰지 않는 계산만 한다.
 *
 * - 보통: 개봉일이 1일차
 * - 재개봉: 저장된 자료에서 처음 10위에 든 날이 개봉일보다 1년 넘게 뒤면, 이번 재개봉에서 처음 든 날이 1일차.
 *   저장된 날로 30일 넘게 10위 밖에 있다가 다시 들면 새 재개봉으로 본다 (F9, 이터널 선샤인 2026-01과 11월)
 * - 개봉일이 없으면: 처음 10위에 든 날이 1일차
 * - 개봉일보다 앞선 날(시사 등): 개봉 전
 */
public final class ReleaseDay {

    /** 재개봉작이 저장된 날로 이만큼 넘게 10위 밖에 있었으면 새로 센다 (F9) */
    static final int REISSUE_REST = 30;

    public enum Kind { NORMAL, BEFORE, REISSUE, UNKNOWN }

    private final Kind kind;
    private final long nth;

    private ReleaseDay(Kind kind, long nth) {
        this.kind = kind;
        this.nth = nth;
    }

    /**
     * @param openDt     개봉일, 없으면 null
     * @param firstTopDt 저장된 자료에서 처음 10위에 든 날 (재개봉이면 이번 재개봉에서 처음 든 날, reissueStart)
     * @param day        보려는 날
     */
    public static ReleaseDay of(LocalDate openDt, LocalDate firstTopDt, LocalDate day) {
        if (openDt == null) {
            return new ReleaseDay(Kind.UNKNOWN, nth(firstTopDt, day));
        }
        if (isReissue(openDt, firstTopDt)) {
            return new ReleaseDay(Kind.REISSUE, nth(firstTopDt, day));
        }
        long n = nth(openDt, day);
        return n < 1 ? new ReleaseDay(Kind.BEFORE, n) : new ReleaseDay(Kind.NORMAL, n);
    }

    /** 저장된 자료에서 처음 10위에 든 날이 개봉일보다 1년 넘게 뒤인가 */
    static boolean isReissue(LocalDate openDt, LocalDate firstTopDt) {
        return openDt != null && firstTopDt.isAfter(openDt.plusYears(1));
    }

    /**
     * 이번 재개봉에서 처음 10위에 든 날 (F9).
     *
     * @param topDays 10위 안에 든 날, 이른 날부터 (보려는 날까지만)
     * @param stored  저장된 날 — 아직 받지 않은 날은 쉰 것으로 세지 않는다
     */
    static LocalDate reissueStart(List<LocalDate> topDays, Set<LocalDate> stored) {
        LocalDate start = topDays.get(0);
        for (int i = 1; i < topDays.size(); i++) {
            if (storedBetween(topDays.get(i - 1), topDays.get(i), stored) > REISSUE_REST) {
                start = topDays.get(i);
            }
        }
        return start;
    }

    /** 두 날 사이(양 끝은 빼고)의 저장된 날 수 */
    static int storedBetween(LocalDate before, LocalDate after, Set<LocalDate> stored) {
        int count = 0;
        for (LocalDate d = before.plusDays(1); d.isBefore(after); d = d.plusDays(1)) {
            if (stored.contains(d)) {
                count++;
            }
        }
        return count;
    }

    private static long nth(LocalDate base, LocalDate day) {
        return ChronoUnit.DAYS.between(base, day) + 1;
    }

    public Kind getKind() {
        return kind;
    }

    /** 며칠째. BEFORE면 0 이하 */
    public long getNth() {
        return nth;
    }

    /** 순위표에 쓰는 짧은 글자 */
    public String getText() {
        switch (kind) {
            case BEFORE:
                return "개봉 전 상영";
            case UNKNOWN:
                return "10위 안 " + nth + "일차";
            default:
                return nth + "일차";
        }
    }

    /** 홈 1위 자리에 쓰는 글자 */
    public String getHeroText() {
        switch (kind) {
            case NORMAL:
                return "개봉 " + nth + "일차";
            case REISSUE:
                return "재개봉 " + nth + "일차";
            default:
                return getText();
        }
    }
}
