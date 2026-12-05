package com.boxoffice.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;

import com.boxoffice.dto.WishRow;

// 상영 종료 임박 판단 : DB 없이 계산만 함 (BR-08, FR-14)
// 기준일은 가장 최근에 수집한 날, 찜한 영화마다 위에서부터 처음 맞는 것 하나만 붙임
// 1. 개봉일이 기준일보다 뒤 → 개봉 예정
// 2. 기준일과 7일 전(같은 요일) 모두 10위 안, 7일 전 스크린 50개 이상, 절반 넘게 줆 → 종료 임박
// 3. 기준일에 10위 밖, 마지막 10위 뒤 저장된 날로 14일 이내 → 종료 임박
// 4. 10위 밖 15일 넘음 → 내려갔을 수 있어요
// 근거 : 저장된 334일의 끝난 10위 구간 149개 분석
public final class EndingRule {

    public enum Level { NONE, UPCOMING, SOON, GONE }

    // 스크린 감소 기준 : 7일 전보다 이 비율 넘게 줄면 종료 임박
    static final double DROP = 0.5;
    // 비율을 보는 최소 스크린 수 : 3개 → 1개 같은 작은 변화 제외
    static final int MIN_SCREENS = 50;
    // 10위 밖으로 나간 뒤 종료 임박으로 보는 일수
    static final int OUT_DAYS = 14;
    // 오래된 자료 안내 기준 : 기준일이 오늘보다 3일 넘게 지나면 안내
    static final int STALE_DAYS = 3;

    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("MM.dd");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    // 홈 카드 정렬 : 10위 밖으로 오래 나간 것, 그다음 스크린이 많이 준 것 순
    public static final Comparator<WishRow> URGENT = Comparator.comparingInt(WishRow::getOutDays).reversed()
            .thenComparing(Comparator.comparingDouble(WishRow::getDrop).reversed());

    private EndingRule() {
    }

    // 판단 결과 적기 : row에 단계와 이유 한 줄, basis가 없으면(박스오피스가 하나도 없음) 경고 없음
    public static void apply(WishRow row, LocalDate basis) {
        row.setLevel(Level.NONE);
        row.setReason(row.getStateText());
        if (basis == null) {
            return;
        }
        if (row.getOpenDt() != null && row.getOpenDt().isAfter(basis)) {
            row.setLevel(Level.UPCOMING);
            row.setReason(SHORT.format(row.getOpenDt()) + " 개봉 예정");
        } else if (row.getNowRank() != null) {
            Integer before = row.getPrevScreens();
            Integer now = row.getNowScreens();
            if (before != null && now != null && before >= MIN_SCREENS && now < before * (1 - DROP)) {
                row.setDrop(1 - (double) now / before);
                row.setLevel(Level.SOON);
                row.setReason(String.format("스크린 7일 전 %,d → %,d (−%d%%)", before, now, Math.round(row.getDrop() * 100)));
            }
        } else if (row.getLastTopDay() != null && row.getOutDays() > 0) {
            if (row.getOutDays() <= OUT_DAYS) {
                row.setLevel(Level.SOON);
                row.setReason("10위 밖 " + row.getOutDays() + "일째 · 마지막 " + SHORT.format(row.getLastTopDay())
                        + (row.getLastRank() == null ? "" : " " + row.getLastRank() + "위"));
            } else {
                row.setLevel(Level.GONE);
                row.setReason("마지막 10위 안 " + DAY.format(row.getLastTopDay()));
            }
        }
    }

    // 기준일 안내 문구 : 예) 12.04 박스오피스 기준
    public static String basisText(LocalDate basis) {
        return basis == null ? "" : SHORT.format(basis) + " 박스오피스 기준";
    }

    // 오래된 자료일 때만 안내, 아니면 빈 글자
    public static String staleText(LocalDate basis, LocalDate today) {
        if (basis == null) {
            return "";
        }
        long days = ChronoUnit.DAYS.between(basis, today);
        return days > STALE_DAYS ? days + "일 전 자료라 지금과 다를 수 있어요" : "";
    }
}
