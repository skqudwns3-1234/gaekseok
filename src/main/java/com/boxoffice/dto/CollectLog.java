package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 수집 기록 한 줄 (collect_logs). 수집이 끝날 때 넣는다 (design 5.9).
 * message에는 인증키·비밀번호를 넣지 않는다 (NFR-04).
 */
public class CollectLog {

    private int logId;
    private String triggerType;  // ADMIN / AUTO
    private LocalDate fromDt;
    private LocalDate toDt;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private int savedDays;
    private int skippedDays;
    private int failedDays;
    private int newMovies;
    private String message;  // 실패 이유 요약, 없으면 null

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM.dd HH:mm");

    /** 화면용 글자 — JSTL fmt:formatDate는 LocalDate를 받지 못해서 여기서 바꾼다 (NFR-10) */
    public String getPeriodText() {
        return fromDt.equals(toDt) ? DAY.format(fromDt) : DAY.format(fromDt) + " ~ " + DAY.format(toDt);
    }

    public String getStartedText() {
        return TIME.format(startedAt);
    }

    public String getTriggerText() {
        return "ADMIN".equals(triggerType) ? "관리자" : "자동 보충";
    }

    public int getLogId() {
        return logId;
    }

    public void setLogId(int logId) {
        this.logId = logId;
    }

    public String getTriggerType() {
        return triggerType;
    }

    public void setTriggerType(String triggerType) {
        this.triggerType = triggerType;
    }

    public LocalDate getFromDt() {
        return fromDt;
    }

    public void setFromDt(LocalDate fromDt) {
        this.fromDt = fromDt;
    }

    public LocalDate getToDt() {
        return toDt;
    }

    public void setToDt(LocalDate toDt) {
        this.toDt = toDt;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }

    public int getSavedDays() {
        return savedDays;
    }

    public void setSavedDays(int savedDays) {
        this.savedDays = savedDays;
    }

    public int getSkippedDays() {
        return skippedDays;
    }

    public void setSkippedDays(int skippedDays) {
        this.skippedDays = skippedDays;
    }

    public int getFailedDays() {
        return failedDays;
    }

    public void setFailedDays(int failedDays) {
        this.failedDays = failedDays;
    }

    public int getNewMovies() {
        return newMovies;
    }

    public void setNewMovies(int newMovies) {
        this.newMovies = newMovies;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
