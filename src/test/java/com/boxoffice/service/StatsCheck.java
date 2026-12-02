package com.boxoffice.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.boxoffice.dto.LongRunRow;
import com.boxoffice.dto.MonthRow;
import com.boxoffice.dto.Share;
import com.boxoffice.dto.StatsPage;

/**
 * 통계 계산 확인 (09_stats, FR-16). Eclipse에서 Run As → Java Application.
 * DB를 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다. 숫자는 시험용으로 지어낸 값이다.
 */
public class StatsCheck {

    private static int failures = 0;

    public static void main(String[] args) {
        months();
        pick();
        genres();
        longRuns();
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    private static MonthRow month(String ym, int days, long audience, String first, String last) {
        MonthRow m = new MonthRow();
        m.setMonth(YearMonth.parse(ym));
        m.setDays(days);
        m.setAudience(audience);
        m.setFirstDay(LocalDate.parse(first));
        m.setLastDay(LocalDate.parse(last));
        return m;
    }

    private static List<MonthRow> sample() {
        List<MonthRow> list = new ArrayList<>();
        list.add(month("2026-01", 31, 7_555_438, "2026-01-01", "2026-01-31"));
        list.add(month("2026-02", 28, 11_476_990, "2026-02-01", "2026-02-28"));
        list.add(month("2026-08", 31, 19_150_912, "2026-08-01", "2026-08-31"));
        list.add(month("2026-12", 1, 67_411, "2026-12-01", "2026-12-01"));
        return list;
    }

    private static void months() {
        List<MonthRow> list = sample();
        StatsRule.widths(list);
        check("V2 가장 많은 달이 100", list.get(2).getWidthText().equals("100.0") && list.get(0).getWidthText().equals("39.5"));
        check("V3 다 찬 달", list.get(0).getDaysText().equals("31일") && list.get(1).getDaysText().equals("28일"));
        check("V3 덜 찬 달", list.get(3).getDaysText().equals("12.01까지 · 1일치"));
        check("숫자 쉼표·글자", list.get(2).getAudienceText().equals("19,150,912") && list.get(2).getLabel().equals("8월") && list.get(2).getValue().equals("2026-08"));
        List<MonthRow> zero = new ArrayList<>();
        zero.add(month("2026-01", 1, 0, "2026-01-01", "2026-01-01"));
        StatsRule.widths(zero);
        check("관객 0 — 나누기 없이 0", zero.get(0).getWidthText().equals("0.0"));
        List<MonthRow> gap = new ArrayList<>();
        gap.add(month("2025-11", 30, 100, "2025-11-01", "2025-11-30"));
        gap.add(month("2026-02", 28, 200, "2026-02-01", "2026-02-28"));
        List<MonthRow> filled = StatsRule.fill(gap);
        check("U2 빈 달을 채움 (11·12·1·2월)", filled.size() == 4 && filled.get(1).isMissing() && filled.get(2).isMissing() && filled.get(1).getDaysText().equals("자료 없음"));
        check("U1 두 해면 연도", filled.get(0).getLabel().equals("2025.11") && filled.get(3).getLabel().equals("2026.02"));
        check("U1 한 해면 월만", StatsRule.fill(sample()).get(0).getLabel().equals("1월"));
        List<MonthRow> sameYear = StatsRule.fill(sample());
        check("U2 한 해 안의 빈 달도 (1·2·…·12월 = 12줄)", sameYear.size() == 12 && sameYear.get(2).isMissing() && !sameYear.get(7).isMissing());
        StatsPage gp = new StatsPage();
        check("U2 빈 달은 고를 수 없음", StatsRule.pickMonth("2026-03", sameYear, gp) == null && gp.getNotice() != null);
        check("U2 채운 달은 그대로", StatsRule.fill(new ArrayList<>()).isEmpty());
        check("G1 자료 없음", new StatsPage().isNoData() && new StatsPage().getStoredText().isEmpty());
    }

    private static void pick() {
        List<MonthRow> list = sample();
        StatsPage page = new StatsPage();
        check("V1 빈 값은 전체", StatsRule.pickMonth(null, list, page) == null && StatsRule.pickMonth("  ", list, page) == null && page.getNotice() == null);
        check("V1 저장된 달", YearMonth.of(2026, 8).equals(StatsRule.pickMonth("2026-08", list, page)) && page.getNotice() == null);
        check("V1 앞뒤 공백", YearMonth.of(2026, 8).equals(StatsRule.pickMonth(" 2026-08 ", list, page)));
        for (String bad : new String[] {"2026-8", "2026-13", "abc", "2026-05", "2027-01", "2025-12", "2026-08-01", "２０２６-08", "2026-08' OR 1=1", "x".repeat(500)}) {
            StatsPage p = new StatsPage();
            check("G2 " + (bad.length() > 20 ? "아주 긴 값" : bad), StatsRule.pickMonth(bad, list, p) == null && p.getNotice() != null);
        }
        LocalDate first = LocalDate.of(2026, 1, 1);
        LocalDate last = LocalDate.of(2026, 12, 1);
        LocalDate[] all = StatsRule.period(null, first, last);
        check("기간 전체", all[0].equals(first) && all[1].equals(last));
        LocalDate[] aug = StatsRule.period(YearMonth.of(2026, 8), first, last);
        check("기간 8월", aug[0].equals(LocalDate.of(2026, 8, 1)) && aug[1].equals(LocalDate.of(2026, 8, 31)));
        LocalDate[] dec = StatsRule.period(YearMonth.of(2026, 12), first, last);
        check("기간 덜 찬 달은 저장된 날까지", dec[1].equals(last));
        StatsPage p = new StatsPage();
        p.setMonth(YearMonth.of(2026, 8));
        check("기간 글자", p.getPeriodText().equals("2026년 8월") && new StatsPage().getPeriodText().equals("전체 기간") && p.getMonthValue().equals("2026-08"));
    }

    private static void genres() {
        Map<String, Double> audience = new HashMap<>();
        audience.put("드라마", 50.0);
        audience.put("액션", 30.0);
        audience.put("", 15.0);
        audience.put("뮤지컬", 2.0);
        audience.put("전쟁", 2.0);
        audience.put("가족", 1.0);
        List<Share> rows = StatsRule.genres(audience);
        check("V5 많은 순", rows.get(0).getName().equals("드라마") && rows.get(1).getName().equals("액션"));
        check("V5 빈 글자는 미상", rows.get(2).getName().equals("미상") && rows.get(2).getPublicRounded() == 15);
        Share rest = rows.get(rows.size() - 1);
        check("V5 3% 미만은 그 밖", rows.size() == 4 && rest.getName().equals("그 밖 3개") && rest.getPublicRounded() == 5);
        check("V5 그 밖 수 세기", GenreShare.restCount(rows) == 3);
        check("자료 없음", StatsRule.genres(new HashMap<>()).isEmpty());
    }

    private static void longRuns() {
        LocalDate first = LocalDate.of(2026, 1, 1);
        List<LongRunRow> rows = new ArrayList<>();
        rows.add(run("2025-12-31", "2026-01-01", "2026-01-01"));
        rows.add(run("2016-12-07", "2026-11-11", "2026-11-11"));
        rows.add(run(null, "2026-03-01", "2026-03-01"));
        rows.add(run("2026-02-04", "2026-01-27", "2026-01-27"));
        StatsRule.marks(rows, first);
        check("V6 저장 첫날부터 10위 안", rows.get(0).isBefore() && !rows.get(0).isReissue());
        check("V8 재개봉", rows.get(1).isReissue() && !rows.get(1).isBefore());
        check("개봉일 없음", !rows.get(2).isReissue() && rows.get(2).getYearText().equals("미상"));
        check("개봉 전 상영은 재개봉 아님", !rows.get(3).isReissue());
        StatsPage page = new StatsPage();
        page.setStoredFirst(first);
        page.setLongRuns(rows);
        check("V6 범례", page.isAnyBefore() && page.getFirstShort().equals("1.1"));
        check("U3 재개봉 범례", page.isAnyReissue());
        StatsPage none = new StatsPage();
        none.setLongRuns(new ArrayList<>());
        check("U3 재개봉 없으면 범례 없음", !none.isAnyReissue());
    }

    private static LongRunRow run(String open, String firstTop, String firstDay) {
        LongRunRow r = new LongRunRow();
        r.setMovieNm("시험");
        r.setOpenDt(open == null ? null : LocalDate.parse(open));
        r.setFirstTopDay(LocalDate.parse(firstTop));
        r.setFirstDay(LocalDate.parse(firstDay));
        r.setLastDay(LocalDate.parse(firstDay).plusDays(10));
        return r;
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
