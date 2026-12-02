package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** 관객 돌파 기준 하나의 결과 (06_compare, FR-09, BR-09) */
public class Milestone {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    /** 돌파 기준 (BR-09). 계산(MilestoneRule)과 SQL(BoxOfficeDao)이 같이 쓴다 */
    public static final int[] LEVELS = {1_000_000, 2_000_000, 3_000_000, 5_000_000, 7_000_000, 10_000_000};

    public enum State {
        /** 전날 누적 < 기준 ≤ 그날 누적 — 돌파한 날을 안다 */
        DONE,
        /** 처음 저장된 날에 이미 넘어 있었다 */
        BEFORE,
        /** 10위 밖에 있던 사이에 넘었다 */
        OUTSIDE,
        /** 넘은 사이에 저장되지 않은 날이 있다 (H10) */
        UNKNOWN,
        /** 아직 못 넘었다 */
        NOT_YET
    }

    private final int level;  // 1000000 …
    private final State state;
    private final LocalDate day;  // DONE일 때만
    private final String dayText;  // 10일차 · 개봉 전 상영
    private final long nth;  // DONE일 때만. 개봉 전이면 0 이하

    public Milestone(int level, State state) {
        this(level, state, null, null, 0);
    }

    public Milestone(int level, State state, LocalDate day, String dayText, long nth) {
        this.level = level;
        this.state = state;
        this.day = day;
        this.dayText = dayText;
        this.nth = nth;
    }

    /** 100만 · 1,000만 */
    public String getLevelText() {
        return String.format("%,d만", level / 10000);
    }

    /** 돌파한 날이 아닌 나머지 경우의 글자 */
    public String getStateText() {
        switch (state) {
            case BEFORE:
                return "수집 전 돌파";
            case OUTSIDE:
                return "10위 밖에서 넘음";
            case UNKNOWN:
                return "자료 없음";
            case NOT_YET:
                return "아직";
            default:
                return getDateText();
        }
    }

    public String getDateText() {
        return day == null ? "" : DAY.format(day);
    }

    public boolean isDone() {
        return state == State.DONE;
    }

    /** 어떻게든 넘었는가 (채운 점으로 보인다) */
    public boolean isPassed() {
        return state != State.NOT_YET;
    }

    public int getLevel() {
        return level;
    }

    public State getState() {
        return state;
    }

    public LocalDate getDay() {
        return day;
    }

    public String getDayText() {
        return dayText;
    }

    public long getNth() {
        return nth;
    }
}
