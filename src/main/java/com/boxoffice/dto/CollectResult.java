package com.boxoffice.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 수집 한 번의 결과. 01_collect.
 * redirect 뒤 화면에 한 번 보여 주려고 세션에 잠깐 담기므로 Serializable로 둔다.
 * 실패 이유에는 우리가 정한 문구만 넣는다 — KOBIS 호출 예외의 원래 메시지에는 인증키가 들어갈 수 있다 (X1).
 */
public class CollectResult implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final int LOG_MESSAGE_MAX = 500;

    private final LocalDate fromDt;
    private final LocalDate toDt;
    private int savedDays;
    private int skippedDays;
    private int newMovies;
    private int failedDetails;
    private boolean detailsStopped;
    private boolean kobisDown;
    private int notTriedDays;
    private String stopReason;
    private final List<String> failures = new ArrayList<>();

    public CollectResult(LocalDate fromDt, LocalDate toDt) {
        this.fromDt = fromDt;
        this.toDt = toDt;
    }

    public void addSaved() {
        savedDays++;
    }

    public void addSkipped() {
        skippedDays++;
    }

    public void addNewMovie() {
        newMovies++;
    }

    public void addFailedDetail() {
        failedDetails++;
    }

    /** 연결·키·거절처럼 다른 날짜를 불러도 똑같이 실패할 문제가 있었음 (02_boxoffice E3) */
    public void setKobisDown(boolean kobisDown) {
        this.kobisDown = kobisDown;
    }

    /** 연결이 이어서 끊겨 남은 상세를 시도하지 않았음 (R5) */
    public void setDetailsStopped(boolean detailsStopped) {
        this.detailsStopped = detailsStopped;
    }

    public void addFailedDay(LocalDate day, String reason) {
        failures.add(DAY.format(day) + " (" + reason + ")");
    }

    public void setNotTriedDays(int notTriedDays) {
        this.notTriedDays = notTriedDays;
    }

    public void setStopReason(String stopReason) {
        this.stopReason = stopReason;
    }

    public LocalDate getFromDt() {
        return fromDt;
    }

    public LocalDate getToDt() {
        return toDt;
    }

    public int getSavedDays() {
        return savedDays;
    }

    public int getSkippedDays() {
        return skippedDays;
    }

    public int getFailedDays() {
        return failures.size();
    }

    public int getNewMovies() {
        return newMovies;
    }

    public int getFailedDetails() {
        return failedDetails;
    }

    public boolean isKobisDown() {
        return kobisDown;
    }

    public boolean isDetailsStopped() {
        return detailsStopped;
    }

    public int getNotTriedDays() {
        return notTriedDays;
    }

    /** 도중에 멈춘 이유. 끝까지 했으면 null */
    public String getStopReason() {
        return stopReason;
    }

    public List<String> getFailures() {
        return failures;
    }

    /** 수집 기록(collect_logs.message)에 남길 요약. 문제가 없으면 null */
    public String toLogMessage() {
        StringBuilder sb = new StringBuilder();
        if (stopReason != null) {
            sb.append("멈춤: ").append(stopReason).append(" / 시도 안 한 날 ").append(notTriedDays).append("일. ");
        }
        if (failedDetails > 0) {
            sb.append("상세 실패 ").append(failedDetails).append("편. ");
        }
        if (detailsStopped) {
            sb.append("상세 연결이 이어서 끊겨 남은 상세는 시도 안 함. ");
        }
        if (!failures.isEmpty()) {
            sb.append("실패: ").append(String.join(", ", failures));
        }
        if (sb.length() == 0) {
            return null;
        }
        return sb.length() > LOG_MESSAGE_MAX ? sb.substring(0, LOG_MESSAGE_MAX - 1) + "…" : sb.toString();
    }
}
