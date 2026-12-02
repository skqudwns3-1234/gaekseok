package com.boxoffice.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.CompareMovie;
import com.boxoffice.dto.ComparePage;
import com.boxoffice.dto.CompareRow;
import com.boxoffice.dto.Milestone;
import com.boxoffice.dto.MilestoneNews;
import com.boxoffice.dto.Movie;
import com.boxoffice.dto.TrendRow;

/**
 * 흥행 비교·관객 돌파 규칙 확인 (06_compare). Eclipse에서 Run As → Java Application.
 * DB를 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다.
 */
public class CompareCheck {

    private static final LocalDate LATEST = d("2026-11-30");
    private static int failures = 0;

    public static void main(String[] args) {
        codes();
        milestones();
        movies();
        tables();
        news();
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    private static void codes() {
        check("N1 없음", CompareService.cleanCodes(null).isEmpty() && CompareService.cleanCodes("").isEmpty() && CompareService.cleanCodes(",,").isEmpty());
        check("N2 순서·중복·공백", CompareService.cleanCodes(" 20261807,20250654 ,20261807").equals(List.of("20261807", "20250654")));
        check("N2 글자·7자리·9자리·태그·전각", CompareService.cleanCodes("abc,2026180,202618077,<script>,２０２６１８０７").isEmpty());
        check("N2 아주 긴 값", CompareService.cleanCodes("20261807," + "9".repeat(5000)).equals(List.of("20261807")));
    }

    /** BR-09. 줄: 날짜 누적 */
    private static void milestones() {
        check("N14 넘은 날", one("2026-11-25", 100, "2026-11-25 900000", "2026-11-26 1000001").equals("2026.11.26 2일차"));
        check("N14 딱 같으면 그날", one("2026-11-25", 100, "2026-11-25 999999", "2026-11-26 1000000").equals("2026.11.26 2일차"));
        check("N14 하나 모자라면 아직", one("2026-11-25", 100, "2026-11-25 900000", "2026-11-26 999999").equals("아직"));
        List<Milestone> two = list("2026-11-25", "2026-11-25 900000", "2026-11-26 2000000");
        check("N14 하루에 두 기준", two.get(0).getDay().equals(d("2026-11-26")) && two.get(1).getDay().equals(d("2026-11-26")) && two.get(2).getState() == Milestone.State.NOT_YET);
        check("N14 첫날 이미 넘음", one("2026-06-01", 100, "2026-11-25 1000000", "2026-11-26 1100000").equals("수집 전 돌파"));
        check("N14 첫날 이미 넘은 것만 수집 전", one("2026-06-01", 200, "2026-11-25 1000000", "2026-11-26 2100000").equals("2026.11.26 179일차"));
        check("N14 10위 밖에서 넘음", one("2026-11-20", 100, "2026-11-20 900000", "2026-11-22 1100000").equals("10위 밖에서 넘음"));
        check("N14 안 받은 날이 낌", unknown().equals("자료 없음"));
        check("N14 구간 앞에서 넘었으면 그날", one("2026-11-20", 100, "2026-11-20 900000", "2026-11-21 1100000", "2026-11-25 1200000").equals("2026.11.21 2일차"));
        check("N14 구간 뒤 이어진 날에 넘으면 그날", one("2026-11-20", 100, "2026-11-20 800000", "2026-11-25 900000", "2026-11-26 1100000").equals("2026.11.26 7일차"));
        check("N14 개봉 전에 넘음", one("2026-11-28", 100, "2026-11-25 900000", "2026-11-26 1100000").equals("2026.11.26 개봉 전 상영"));
        check("N17 재개봉작", one("2005-11-10", 100, "2026-11-27 3900000", "2026-11-28 3910000").equals("수집 전 돌파"));
        check("기준 글자", two.get(0).getLevelText().equals("100만") && two.get(5).getLevelText().equals("1,000만"));
    }

    private static String one(String open, int man, String... lines) {
        for (Milestone m : list(open, lines)) {
            if (m.getLevel() == man * 10000) {
                return m.isDone() ? m.getDateText() + " " + m.getDayText() : m.getStateText();
            }
        }
        return "없음";
    }

    private static List<Milestone> list(String open, String... lines) {
        return MovieService.build(movie("1", open), days(lines), all(), LATEST).getMilestones();
    }

    private static String unknown() {
        List<LocalDate> stored = all();
        stored.remove(d("2026-11-21"));
        return MovieService.build(movie("1", "2026-11-20"), days("2026-11-20 900000", "2026-11-22 1100000"), stored, LATEST).getMilestones().get(0).getStateText();
    }

    private static void movies() {
        CompareMovie m = cm("2026-11-20", "2026-11-18 10", "2026-11-19 20", "2026-11-20 30", "2026-11-22 50");
        check("N5 개봉 전은 빠짐", m.getByNth().size() == 2 && m.getByNth().get(1).getAudiAcc() == 30 && m.getByNth().get(3).getAudiAcc() == 50);
        check("N9 10위 밖", m.whyEmpty(2).equals("10위 밖") && m.whyEmpty(4).equals("10위 밖") && m.whyEmpty(11).equals("10위 밖") && m.whyEmpty(12).equals("아직"));
        check("기준 글자 " + m.getBasisText(), m.getBasisText().equals("11.30 기준 11일차"));
        List<LocalDate> stored = all();
        stored.remove(d("2026-11-21"));
        m = CompareService.toMovie(movie("1", "2026-11-20"), days("2026-11-20 30", "2026-11-22 50"), stored, LATEST);
        m.setStored(new java.util.HashSet<>(stored));
        check("N10 자료 없음", m.whyEmpty(2).equals("자료 없음"));

        m = cm("2005-11-10", "2026-01-25 573000", "2026-01-26 575000", "2026-11-27 609000", "2026-11-29 614784");
        check("N6 마지막 재개봉만", m.getByNth().size() == 2 && m.getByNth().get(1).getAudiAcc() == 609000 && m.getByNth().get(3).getAudiAcc() == 614784 && m.getStartDay().equals(d("2026-11-27")));
        check("N6 안내 " + m.getNotes(), m.getNotes().size() == 1 && m.getNotes().get(0).contains("첫 개봉") && m.getBasisText().equals("11.30 기준 재개봉 4일차"));

        m = cm(null, "2026-06-10 10", "2026-06-12 20");
        check("N7 개봉일 없음", m.getByNth().get(1) != null && m.getByNth().get(3) != null && m.getOpenText().equals("개봉일 미상") && m.getYearText().equals("미상"));
        m = cm("2026-01-10", "2026-04-10 5641602");
        check("N8 60일차 안에 없음 " + m.getNotes(), m.getByNth().isEmpty() && m.getNotes().get(0).contains("없어요"));
        m = cm("2026-06-01", "2026-06-01 1", "2026-07-30 2", "2026-07-31 3");
        check("N12 60일차까지", m.getByNth().size() == 2 && m.getByNth().get(60).getAudiAcc() == 2 && m.getNotes().get(0).contains("60일차 뒤"));
        m = cm("2026-12-09", "2026-11-29 10", "2026-11-30 20");
        check("개봉 전 영화", m.getBasisText().equals("개봉 전") && m.getByNth().isEmpty() && m.whyEmpty(1).equals("아직"));
    }

    private static CompareMovie cm(String open, String... lines) {
        CompareMovie m = CompareService.toMovie(movie("1", open), days(lines), all(), LATEST);
        m.setStored(new java.util.HashSet<>(all()));
        return m;
    }

    private static void tables() {
        ComparePage p = new ComparePage();
        p.getMovies().add(cm("2026-11-20", "2026-11-20 900000", "2026-11-21 1100000", "2026-11-22 1200000"));
        p.getMovies().add(cm("2026-11-28", "2026-11-28 10", "2026-11-29 1100000"));
        CompareService.fillTables(p);
        check("AC-08-2 N일차 줄 5개", p.getNthRows().size() == 5 && text(p.getNthRows().get(0)).equals("1일차: 900,000 | 10") && text(p.getNthRows().get(1)).equals("3일차: 1,200,000 | 10위 밖") && text(p.getNthRows().get(2)).equals("7일차: 10위 밖 | 아직"));
        check("전체 줄은 가장 오래된 영화까지", p.getAllRows().size() == 11);
        check("V3 아직 안 온 날 " + p.getBlankText(), p.getBlankText().equals("10위 밖이던 날 · 아직 안 온 날"));
        p.setAnyMissing(true);
        check("V3 저장 안 된 날", p.getBlankText().equals("10위 밖이던 날 · 저장되지 않은 날 · 아직 안 온 날"));
        check("차트 값", p.getAllRows().get(0).getCells().get(1).getData().equals("10") && p.getAllRows().get(4).getCells().get(0).getData().isEmpty());
        check("돌파 줄은 넘은 기준만 " + text(p.getMileRows().get(0)), p.getMileRows().size() == 1 && text(p.getMileRows().get(0)).equals("100만: *2일차* | *2일차*"));

        p = new ComparePage();
        p.setMetric("rank");
        p.getMovies().add(cm("2026-06-01", "2026-06-01 3", "2026-06-02 4"));
        p.getMovies().add(cm("2005-01-01", "2026-06-01 900000", "2026-06-02 1200000"));
        CompareService.fillTables(p);
        check("N13 순위", text(p.getNthRows().get(0)).equals("1일차: 1위 | 1위"));
        check("V3 다 지난 영화", p.getBlankText().equals("10위 밖이던 날"));
        check("N12 전체 줄 60개까지", p.getAllRows().size() == 60);
        check("재개봉은 굵게 안 함 " + text(p.getMileRows().get(0)), text(p.getMileRows().get(0)).equals("100만: 아직 | 재개봉 2일차"));

        p = new ComparePage();
        p.getMovies().add(named("11111111"));
        p.getMovies().add(named("22222222"));
        p.getMovies().add(named("33333333"));
        check("N23 빼기", p.getCodesWithout().equals(List.of("22222222,33333333", "11111111,33333333", "11111111,22222222")) && p.isFull() && p.getSlots().isEmpty());
        p.getMovies().remove(2);
        check("N23 담기", p.getCodesPrefix().equals("11111111,22222222,") && p.getSlots().equals(List.of(3)) && p.isReady());
    }

    private static CompareMovie named(String code) {
        return new CompareMovie(movie(code, "2026-01-01"));
    }

    private static String text(CompareRow row) {
        List<String> cells = new ArrayList<>();
        for (CompareRow.Cell c : row.getCells()) {
            cells.add(c.isBest() ? "*" + c.getText() + "*" : c.getText());
        }
        return row.getLabel() + ": " + String.join(" | ", cells);
    }

    private static void news() {
        List<MilestoneNews> all = new ArrayList<>();
        all.add(new MilestoneNews("1", "가", new Milestone(1000000, Milestone.State.DONE, d("2026-10-01"), "3일차", 1), true));
        all.add(new MilestoneNews("2", "나", new Milestone(1000000, Milestone.State.DONE, d("2026-11-01"), "3일차", 1), false));
        all.add(new MilestoneNews("3", "다", new Milestone(3000000, Milestone.State.DONE, d("2026-11-01"), "3일차", 1), false));
        all.add(new MilestoneNews("4", "라", new Milestone(2000000, Milestone.State.DONE, d("2026-10-30"), "3일차", 1), false));
        String names = "";
        for (MilestoneNews n : BoxOfficeService.latestNews(all)) {
            names += n.getMovieNm();
        }
        check("홈 최근 3건 " + names, names.equals("다나라"));
        check("V7 재개봉 표시", all.get(0).getDayText().equals("재개봉 3일차") && all.get(1).getDayText().equals("3일차"));
        check("N18 0건", BoxOfficeService.latestNews(new ArrayList<>()).isEmpty());
    }

    private static Movie movie(String code, String open) {
        Movie m = new Movie();
        m.setMovieCd(code);
        m.setOpenDt(open == null ? null : d(open));
        return m;
    }

    private static List<TrendRow> days(String... lines) {
        List<TrendRow> days = new ArrayList<>();
        for (String line : lines) {
            String[] v = line.split(" ");
            TrendRow r = new TrendRow();
            r.setDay(d(v[0]));
            r.setRank(1);
            r.setAudiCnt(1);
            r.setAudiAcc(Integer.parseInt(v[1]));
            r.setScrnCnt(1);
            days.add(r);
        }
        return days;
    }

    private static List<LocalDate> all() {
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate x = d("2026-01-01"); !x.isAfter(LATEST); x = x.plusDays(1)) {
            days.add(x);
        }
        return days;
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
