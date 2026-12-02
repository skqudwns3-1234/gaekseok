package com.boxoffice.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.boxoffice.dto.MyMovie;
import com.boxoffice.dto.WatchForm;
import com.boxoffice.dto.WatchPage;
import com.boxoffice.dto.WatchRow;
import com.boxoffice.dto.WishRow;

/**
 * 관람 기록 규칙 확인 (05_watch-wish). Eclipse에서 Run As → Java Application.
 * DB를 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다. 오늘은 2026-12-01로 고정한다.
 */
public class WatchCheck {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
    private static final LocalDate OPEN = LocalDate.of(2026, 2, 4);
    private static int failures = 0;

    public static void main(String[] args) {
        day();
        rating();
        review();
        release();
        texts();
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    private static void day() {
        dayIs("C1 없음", null, OPEN, "관람일을 골라 주세요.");
        dayIs("C1 공백", "  ", OPEN, "관람일을 골라 주세요.");
        for (String bad : new String[] {"2026-02-30", "2026/12/01", "20261201", "어제", "2026-1-2", "+12026-01-01", "２０２６-01-01", "2026-12-01T00:00"}) {
            dayIs("C1 " + bad, bad, OPEN, "날짜가 아니에요.");
        }
        dayIs("C2 내일", "2026-12-02", OPEN, "오늘(2026.12.01)까지 적을 수 있어요.");
        dayIs("C2 오늘", "2026-12-01", OPEN, null);
        dayIs("C2 앞뒤 공백", " 2026-12-01 ", OPEN, null);
        dayIs("C2 개봉 30일 전", "2026-01-05", OPEN, null);
        dayIs("C2 개봉 31일 전", "2026-01-04", OPEN, "개봉 30일 전(2026.01.05)부터 적을 수 있어요.");
        dayIs("C3 개봉일 없음 1900", "1900-01-01", null, null);
        dayIs("C3 개봉일 없음 1899", "1899-12-31", null, "1900.01.01부터 적을 수 있어요.");
        dayIs("C3 개봉 전 영화 시사회", "2026-11-28", LocalDate.of(2026, 12, 3), null);
        dayIs("C3 한참 뒤 개봉", "2026-12-01", LocalDate.of(2027, 3, 1), "개봉 30일 전(2027.01.30)부터 적을 수 있어요.");
        LocalDate early = LocalDate.of(1950, 1, 1);
        check("X7 고칠 때 원래 날은 받아 줌", WatchService.check("1950-01-01", "4", "", OPEN, early, TODAY).getDayError() == null);
        check("X7 원래 날이 아니면 범위대로", WatchService.check("1950-01-02", "4", "", OPEN, early, TODAY).getDayError() != null);
        check("X7 원래 날이어도 모양은 봄", WatchService.check("1950/01/01", "4", "", OPEN, early, TODAY).getDayError() != null);
        check("C2 검사한 값", form("2026-02-21", "4", "").getDayValue().equals(LocalDate.of(2026, 2, 21)));
        check("C1 적은 값은 그대로", form("2026/12/01", "x", "y").getDay().equals("2026/12/01"));
    }

    private static void rating() {
        for (String ok : new String[] {"1", "1.0", "4", "4.5", "3.3", "5", "5.0", " 4.5 "}) {
            check("C4 됨 " + ok, form("2026-12-01", ok, "").getRatingError() == null);
        }
        for (String bad : new String[] {"0.9", "0", "5.1", "6", "3.25", "4.", ".5", "abc", "４.５", "4,5", "-1", "+4", "4e0", "4 .5", "04", "4.5\n5", "1.00"}) {
            check("C4 안 됨 " + bad.replace('\n', '/'), "평점은 1.0~5.0, 소수 첫째 자리까지예요.".equals(form("2026-12-01", bad, "").getRatingError()));
        }
        check("C4 없음", "평점을 적어 주세요.".equals(form("2026-12-01", null, "").getRatingError()));
        check("C4 4는 4.0으로", form("2026-12-01", "4", "").getRatingValue().toString().equals("4.0"));
    }

    private static void review() {
        check("C5 없음", form("2026-12-01", "4", null).isValid() && form("2026-12-01", "4", null).getReviewValue() == null);
        check("C5 공백만", reviewOf("   \n\t ") == null);
        check("C5 안 보이는 글자만", reviewOf("\u200B\u200D") == null);
        check("C5 100자", "가".repeat(100).equals(reviewOf("가".repeat(100))));
        check("C5 101자", "한줄평은 100자까지예요. 지금 101자예요.".equals(form("2026-12-01", "4", "가".repeat(101)).getReviewError()));
        check("C5 이모지 100개", reviewOf("🎬".repeat(100)) != null);
        check("C5 이모지 101개", form("2026-12-01", "4", "🎬".repeat(101)).getReviewError() != null);
        check("C5 앞뒤 공백은 세지 않음", reviewOf("  " + "가".repeat(100) + "  ") != null);
        check("C5 태그는 글자 그대로", "<script>alert(1)</script>".equals(reviewOf("<script>alert(1)</script>")));
        check("C5 줄바꿈은 빈칸 하나", "가 나".equals(reviewOf("가\r\n\r\n나")));
        check("C5 방향 뒤집기 글자 뺌", "가나".equals(reviewOf("가\u202E나")));
        check("C5 자모로 나뉜 글자", "가".equals(reviewOf("\u1100\u1161")));
        check("C5 이음 글자는 남김", "👨\u200D👩\u200D👧".equals(reviewOf("👨\u200D👩\u200D👧")));
    }

    private static void release() {
        LocalDate old = LocalDate.of(2016, 12, 7);
        check("C25 개봉 전", "개봉 전 상영".equals(WatchService.shortText(OPEN, OPEN.minusDays(1))));
        check("C25 개봉일", "개봉 1일차".equals(WatchService.shortText(OPEN, OPEN)));
        check("C25 18일차", "개봉 18일차".equals(WatchService.shortText(OPEN, LocalDate.of(2026, 2, 21))));
        check("C25 딱 1년", "개봉 366일차".equals(WatchService.shortText(OPEN, OPEN.plusYears(1))));
        check("C25 1년 넘음", WatchService.shortText(OPEN, OPEN.plusYears(1).plusDays(1)) == null);
        check("C25 개봉일 없음", WatchService.shortText(null, TODAY) == null);
        check("C25 재개봉 10위 안", WatchService.needsTopDays(old, LocalDate.of(2026, 11, 15), 5));
        check("C25 재개봉 10위 밖", !WatchService.needsTopDays(old, LocalDate.of(2026, 5, 5), null));
        check("C25 개봉일 없음 10위 안", WatchService.needsTopDays(null, TODAY, 3));
        check("C25 보통", !WatchService.needsTopDays(OPEN, LocalDate.of(2026, 2, 21), 1));
        check("C25 글자 셋", "개봉 18일차 · 그날 1위".equals(when(1, true, "개봉 18일차")) && "그날 10위 밖".equals(when(null, true, null)) && "개봉 2일차 · 순위 자료 없음".equals(when(null, false, "개봉 2일차")));
    }

    private static void texts() {
        WatchPage page = new WatchPage();
        check("C23 0개", page.getLastPage() == 1);
        page.setTotal(20);
        check("C23 20개", page.getLastPage() == 1);
        page.setTotal(21);
        check("C23 21개", page.getLastPage() == 2 && page.getPages().size() == 2);
        MyMovie my = new MyMovie();
        check("C26 기록 없음", my.getLastText().isEmpty());
        my.setLastDay(LocalDate.of(2026, 11, 22));
        my.setLastRating(new BigDecimal("5.0"));
        check("C26 마지막", "마지막 2026.11.22 · 평점 5.0".equals(my.getLastText()));
        WishRow wish = new WishRow();
        check("찜 자료 없음", wish.getStateText().equals("순위 자료 없음") && wish.getYearText().equals("미상"));
        wish.setLastTopDay(LocalDate.of(2026, 11, 26));
        check("찜 마지막", wish.getStateText().equals("마지막 10위 안 2026.11.26"));
        wish.setNowRank(2);
        check("찜 지금", wish.getStateText().equals("지금 2위"));
        check("코드 모양", WatchService.isCode("20242837") && !WatchService.isCode(null) && !WatchService.isCode("2024283") && !WatchService.isCode("2024283A") && !WatchService.isCode("20242837 "));
    }

    private static String when(Integer rank, boolean stored, String release) {
        WatchRow row = new WatchRow();
        row.setRank(rank);
        row.setStored(stored);
        row.setReleaseText(release);
        return row.getWhenText();
    }

    private static WatchForm form(String day, String rating, String review) {
        return WatchService.check(day, rating, review, OPEN, null, TODAY);
    }

    private static String reviewOf(String review) {
        return form("2026-12-01", "4", review).getReviewValue();
    }

    private static void dayIs(String name, String day, LocalDate open, String error) {
        String actual = WatchService.check(day, "4", "", open, null, TODAY).getDayError();
        check(name, error == null ? actual == null : error.equals(actual));
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
