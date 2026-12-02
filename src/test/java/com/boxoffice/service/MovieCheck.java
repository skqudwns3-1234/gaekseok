package com.boxoffice.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import com.boxoffice.dto.Movie;
import com.boxoffice.dto.MovieDetailPage;
import com.boxoffice.dto.MovieListPage;
import com.boxoffice.dto.MovieSearch;
import com.boxoffice.dto.TrendRow;

/**
 * 영화 찾기·상세 규칙 확인 (03_movies). Eclipse에서 Run As → Java Application.
 * DB를 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다.
 */
public class MovieCheck {

    private static int failures = 0;

    public static void main(String[] args) {
        searchValues();
        paging();
        unknownFilters();
        reissue();
        detail();
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    private static void searchValues() {
        check("M1 % 이스케이프", like("200%").equals("%200!%%"));
        check("M1 _ 이스케이프", like("a_b").equals("%a!_b%"));
        check("M1 ! 이스케이프가 먼저", like("!%").equals("%!!!%%"));
        check("M1 \\와 '는 그대로", like("a\\'b").equals("%a\\'b%"));
        check("M4 띄어쓰기 무시", like(" 토이 스토리  5 ").equals("%토이스토리5%"));
        check("M4 전각 공백도", like("토이　스토리").equals("%토이스토리%"));
        check("T1 기호 무시", like("스파이더맨: 브랜드-뉴 ~데이·1,2.").equals("%스파이더맨브랜드뉴데이12%"));
        check("T1 % _ ! 는 남김", like("200%: a_b!").equals("%200!%a!_b!!%"));
        check("T1 기호만이면 조건 없음", of(": -", null, null, null, null, null).getCompactQ().isEmpty());
        check("T7 자모로 나뉜 한글", like(java.text.Normalizer.normalize("오디세이", java.text.Normalizer.Form.NFD)).equals("%오디세이%"));
        MovieSearch s = of("  ", null, null, null, null, null);
        check("M3 공백만이면 조건 없음", s.getCompactQ().isEmpty() && s.getQuery().isEmpty() && !s.isFiltered());
        check("M3 null도", of(null, null, null, null, null, null).getQ().isEmpty());
        check("M3 100자까지", of("가".repeat(150), null, null, null, null, null).getQ().equals("가".repeat(100)));
        String emoji = "🎬".repeat(150);
        check("M3 이모지를 반으로 자르지 않음", of(emoji, null, null, null, null, null).getQ().equals("🎬".repeat(100)));
        s = of("토이 스토리&x=1", "멜로/로맨스", "한국", "2026", "open", "3");
        check("M9 주소로 되돌리기 " + s.getQuery(), s.getQuery().equals("q=%ED%86%A0%EC%9D%B4+%EC%8A%A4%ED%86%A0%EB%A6%AC%26x%3D1&genre=%EB%A9%9C%EB%A1%9C%2F%EB%A1%9C%EB%A7%A8%EC%8A%A4&nation=%ED%95%9C%EA%B5%AD&year=2026&sort=open&"));
        check("M7 모르는 정렬은 누적", of(null, null, null, null, "abc; DROP TABLE movies", null).getSort().equals("acc"));
    }

    private static String like(String q) {
        return of(q, null, null, null, null, null).getLikeValue();
    }

    private static MovieSearch of(String q, String genre, String nation, String year, String sort, String page) {
        return MovieSearch.of(q, genre, nation, year, sort, page);
    }

    private static void paging() {
        String[][] cases = {{null, "1"}, {"", "1"}, {"0", "1"}, {"000", "1"}, {"-1", "1"}, {"abc", "1"}, {"1.5", "1"}, {"+3", "1"}, {"３", "1"}, {"7", "7"}, {"007", "7"}, {" 2 ", "2"},
                {"999999999", "999999999"}, {"2147483648", "2147483647"}, {"99999999999999999999", "2147483647"}};
        for (String[] c : cases) {
            check("M6 page=" + c[0], of(null, null, null, null, null, c[0]).getPage() == Integer.parseInt(c[1]));
        }
        check("쪽 수 0편", last(0) == 1);
        check("쪽 수 20편", last(20) == 1);
        check("쪽 수 21편", last(21) == 2);
        check("쪽 수 234편", last(234) == 12);
        check("쪽 번호 처음", pages(234, "1").equals(List.of(1, 2, 3, 0, 12)));
        check("쪽 번호 가운데", pages(234, "6").equals(List.of(1, 0, 4, 5, 6, 7, 8, 0, 12)));
        check("쪽 번호 끝", pages(234, "12").equals(List.of(1, 0, 10, 11, 12)));
        check("쪽 번호 빠짐없이", pages(100, "3").equals(List.of(1, 2, 3, 4, 5)));
    }

    private static int last(int total) {
        MovieListPage p = new MovieListPage(new MovieSearch());
        p.setTotal(total);
        return p.getLastPage();
    }

    private static List<Integer> pages(int total, String page) {
        MovieListPage p = new MovieListPage(of(null, null, null, null, null, page));
        p.setTotal(total);
        return p.getPages();
    }

    private static void unknownFilters() {
        check("M7 있는 값은 그대로", filter("드라마", "한국", "2026").equals("드라마 한국 2026"));
        check("M7 모르는 값은 뺌", filter("없는장르", "없는나라", "1800").equals("  "));
        check("M7 글자·SQL", filter("드라마' OR '1'='1", "한국 ", "abc").equals(" 한국 "));
        check("M8 미상", filter("", "", "none").equals("  none"));
        check("M7 대소문자가 다르면 모르는 값", filter("sf", "", "").equals("  "));
    }

    private static String filter(String genre, String nation, String year) {
        MovieListPage p = new MovieListPage(of(null, genre, nation, year, null, null));
        p.setGenres(List.of("SF", "드라마"));
        p.setNations(List.of("한국", "미국"));
        p.setYears(List.of("2026", "2025"));
        MovieService.dropUnknown(p);
        return p.getSearch().getGenre() + " " + p.getSearch().getNation() + " " + p.getSearch().getYear();
    }

    /** F9 재개봉 기준일 */
    private static void reissue() {
        LocalDate a = d("2026-01-25");
        check("M17 한 번만 들었으면 그날", start(a, all()).equals(a));
        check("M17 이어서 들면 처음", start(a.plusDays(2), all(), a, a.plusDays(1)).equals(a));
        check("M17 30일 쉬면 그대로", start(a.plusDays(31), all(), a).equals(a));
        check("M17 31일 쉬면 새로", start(a.plusDays(32), all(), a).equals(a.plusDays(32)));
        check("M17 두 번 쉬면 마지막", start(a.plusDays(100), all(), a, a.plusDays(50)).equals(a.plusDays(100)));
        check("M17 새로 센 뒤 짧게 쉬면 그 처음", start(a.plusDays(60), all(), a, a.plusDays(50)).equals(a.plusDays(50)));
        HashSet<LocalDate> stored = new HashSet<>(all());
        stored.removeIf(x -> x.isAfter(a) && x.isBefore(a.plusDays(59)));
        check("M17 저장 안 된 59일은 쉰 것으로 안 셈", start(a.plusDays(60), stored, a).equals(a));
        check("재개봉 판정 딱 1년", !ReleaseDay.isReissue(d("2025-01-25"), a));
        check("재개봉 판정 1년 하루", ReleaseDay.isReissue(d("2025-01-24"), a));
        check("개봉일 없으면 아님", !ReleaseDay.isReissue(null, a));
    }

    private static LocalDate start(LocalDate last, java.util.Set<LocalDate> stored, LocalDate... before) {
        List<LocalDate> days = new ArrayList<>(List.of(before));
        days.add(last);
        return ReleaseDay.reissueStart(days, stored);
    }

    private static java.util.Set<LocalDate> all() {
        java.util.Set<LocalDate> days = new HashSet<>();
        for (LocalDate x = d("2026-01-01"); !x.isAfter(d("2026-11-30")); x = x.plusDays(1)) {
            days.add(x);
        }
        return days;
    }

    private static void detail() {
        LocalDate latest = d("2026-11-30");
        MovieDetailPage edge = page("2005-11-10", latest, all(), "2026-01-25 8 1 1 1", "2026-02-25 8 1 1 1", "2026-03-29 8 1 1 1");
        check("M17 추이도 30일 쉬면 그대로, 31일이면 새로", text(edge, "2026-02-25").equals("32일차") && text(edge, "2026-03-29").equals("1일차"));
        // 이터널 선샤인 모양
        MovieDetailPage p = page("2005-11-10", latest, all(), "2026-01-25 8 4700 573000 100", "2026-01-26 10 2100 575000 90", "2026-11-27 10 2500 609000 120", "2026-11-29 8 5126 614784 130", "2026-11-30 9 1711 616495 105");
        check("M17 11-30은 재개봉 4일차 " + p.getHeroDayText(), "재개봉 4일차".equals(p.getHeroDayText()) && p.isReissue());
        check("M17 추이의 01-26은 2일차, 11-27은 1일차", text(p, "2026-01-26").equals("2일차") && text(p, "2026-11-27").equals("1일차"));
        check("AC-07-1 숫자 4개", p.getAudiAcc() == 616495 && p.getBestRank() == 8 && p.getDays() == 5 && p.getMaxScreens() == 130);
        check("M15 구간 글자", gaps(p).equals("2026.01.27 ~ 2026.11.26 · 304일 10위 밖 / 2026.11.28 · 1일 10위 밖"));
        check("M18 지금 9위", p.getStateText().equals("지금 9위"));

        HashSet<LocalDate> stored = new HashSet<>(all());
        stored.remove(d("2026-11-28"));
        p = page("2026-11-25", latest, stored, "2026-11-25 1 10 10 1", "2026-11-27 2 10 20 2", "2026-11-29 3 10 40 5");
        check("M15 저장 안 된 날이 섞임", gaps(p).equals("2026.11.26 · 1일 10위 밖 / 2026.11.28 · 1일 10위 밖이거나 저장되지 않음"));
        check("T2 저장 안 된 날이 낌", p.isAnyUnknown());
        check("M18 10위 밖 " + p.getStateText(), p.getStateText().equals("마지막 10위 안 2026.11.29") && p.getHeroDayText() == null);
        check("보통 영화는 쉬어도 개봉일부터", text(p, "2026-11-29").equals("5일차"));

        p = page("2026-11-25", latest, all(), "2026-11-20 1 10 10 1", "2026-11-25 1 10 20 1");
        check("T2 10위 밖뿐이면 아님", !p.isAnyUnknown() && p.getTrend().size() == 3);
        check("개봉 전", text(p, "2026-11-20").equals("개봉 전 상영"));
        p = page(null, latest, all(), "2026-06-10 1 10 10 1", "2026-08-10 1 10 20 1");
        check("M12 개봉일 없음", text(p, "2026-08-10").equals("10위 안 62일차") && p.getInfos().equals(List.of("개봉일 미상")));
        check("M14 하루뿐", page("2026-11-25", latest, all(), "2026-11-25 1 10 10 1").getTrend().size() == 1);

        Movie m = p.getMovie();
        m.setDirectors(List.of("가", "나"));
        m.setNations(List.of("한국"));
        m.setShowTm(0);
        m.setWatchGradeNm("전체관람가");
        check("M12 정보 순서, 0분은 뺌", p.getInfos().equals(List.of("가, 나 감독", "한국", "전체관람가", "개봉일 미상")));
    }

    private static MovieDetailPage page(String open, LocalDate latest, java.util.Set<LocalDate> stored, String... lines) {
        Movie m = new Movie();
        m.setOpenDt(open == null ? null : d(open));
        List<TrendRow> days = new ArrayList<>();
        for (String line : lines) {
            String[] v = line.split(" ");
            TrendRow r = new TrendRow();
            r.setDay(d(v[0]));
            r.setRank(Integer.parseInt(v[1]));
            r.setAudiCnt(Integer.parseInt(v[2]));
            r.setAudiAcc(Integer.parseInt(v[3]));
            r.setScrnCnt(Integer.parseInt(v[4]));
            days.add(r);
        }
        return MovieService.build(m, days, new ArrayList<>(stored), latest);
    }

    private static String text(MovieDetailPage p, String day) {
        for (TrendRow r : p.getTrend()) {
            if (!r.isGap() && r.getIso().equals(day)) {
                return r.getDayText();
            }
        }
        return "없음";
    }

    private static String gaps(MovieDetailPage p) {
        List<String> texts = new ArrayList<>();
        for (TrendRow r : p.getTrend()) {
            if (r.isGap()) {
                texts.add(r.getGapText());
            }
        }
        return String.join(" / ", texts);
    }

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
