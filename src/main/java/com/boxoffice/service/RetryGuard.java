package com.boxoffice.service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 자동 보충이 실패하면 잠시 다시 부르지 않게 기억한다 (02_boxoffice, E3).
 * KOBIS가 안 될 때 화면을 열 때마다 기다리지 않기 위해서다 (호출 한 번에 최대 연결 5초 + 읽기 10초).
 *
 * 여러 요청이 같이 쓰므로 volatile·ConcurrentHashMap. 서버를 다시 켜면 잊는다.
 */
class RetryGuard {

    private final Duration rest;
    private volatile Instant allUntil = Instant.EPOCH;
    private final Map<LocalDate, Instant> dayUntil = new ConcurrentHashMap<>();

    RetryGuard(Duration rest) {
        this.rest = rest;
    }

    boolean isResting(LocalDate day, Instant now) {
        return now.isBefore(allUntil) || now.isBefore(dayUntil.getOrDefault(day, Instant.EPOCH));
    }

    /** @param all 연결·키·거절처럼 다른 날짜도 똑같이 실패할 문제면 true, 그 날짜 내용만의 문제면 false */
    void failed(LocalDate day, boolean all, Instant now) {
        if (all) {
            allUntil = now.plus(rest);
        } else {
            dayUntil.put(day, now.plus(rest));
        }
    }

    /** 어느 날짜든 받는 데 성공했으면 KOBIS가 다시 되는 것 */
    void succeeded() {
        allUntil = Instant.EPOCH;
    }
}
