package com.boxoffice.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.boxoffice.api.KobisClient;
import com.boxoffice.dto.BoxOfficePage;
import com.boxoffice.dto.BoxOfficeRow;
import com.boxoffice.dto.FillResult;

/**
 * 박스오피스 화면 규칙 확인 (02_boxoffice). Eclipse에서 Run As → Java Application.
 * DB도 KOBIS도 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다.
 */
public class BoxOfficeCheck {

    private static int failures = 0;

    public static void main(String[] args) throws Exception {
        releaseDay();
        comeback();
        rowText();
        chooseDay();
        failedFill();
        comparing();
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    /** BR-06 */
    private static void releaseDay() {
        LocalDate open = d("2026-06-24");
        text("V12 개봉 첫날", open, open, open, "1일차", "개봉 1일차");
        text("V12 개봉 전날", open, d("2026-06-15"), d("2026-06-23"), "개봉 전 상영", "개봉 전 상영");
        text("V12 개봉 9일 전", open, d("2026-06-15"), d("2026-06-15"), "개봉 전 상영", "개봉 전 상영");
        text("V12 100일차", open, open, open.plusDays(99), "100일차", "개봉 100일차");
        text("V12 딱 1년 뒤 처음 든 것은 재개봉 아님", d("2025-06-24"), d("2026-06-24"), d("2026-06-24"), "366일차", "개봉 366일차");
        text("V12 1년 하루 뒤는 재개봉", d("2025-06-23"), d("2026-06-24"), d("2026-06-24"), "1일차", "재개봉 1일차");
        text("V12 재개봉 3일차", d("2005-11-10"), d("2026-11-27"), d("2026-11-29"), "3일차", "재개봉 3일차");
        text("V12 2월 29일 개봉, 1년 뒤", d("2024-02-29"), d("2025-02-28"), d("2025-02-28"), "366일차", "개봉 366일차");
        text("V12 2월 29일 개봉, 1년 하루 뒤", d("2024-02-29"), d("2025-03-01"), d("2025-03-01"), "1일차", "재개봉 1일차");
        text("V12 개봉일 없음", null, d("2026-11-20"), d("2026-11-24"), "10위 안 5일차", "10위 안 5일차");
    }

    private static void text(String name, LocalDate open, LocalDate first, LocalDate day, String text, String hero) {
        ReleaseDay r = ReleaseDay.of(open, first, day);
        check(name + " → " + r.getText() + " / " + r.getHeroText(), r.getText().equals(text) && r.getHeroText().equals(hero));
    }

    /** E5 역주행 경계 */
    private static void comeback() {
        LocalDate open = d("2026-03-01");
        back("V14 14일차는 아님", row(1, 2, "OLD", 10, open), open.plusDays(13), false);
        back("V14 15일차부터", row(1, 2, "OLD", 10, open), open.plusDays(14), true);
        back("V14 딱 1년까지", row(1, 2, "OLD", 10, open), open.plusYears(1), true);
        back("V14 1년 하루는 아님", row(1, 2, "OLD", 10, open), open.plusYears(1).plusDays(1), false);
        back("V14 5위까지", row(5, 2, "OLD", 10, open), open.plusDays(30), true);
        back("V14 6위는 아님", row(6, 2, "OLD", 10, open), open.plusDays(30), false);
        back("V14 1계단은 아님", row(1, 1, "OLD", 10, open), open.plusDays(30), false);
        back("V14 내려간 것은 아님", row(1, -3, "OLD", 10, open), open.plusDays(30), false);
        back("V14 관객이 그대로면 아님", row(1, 2, "OLD", 0, open), open.plusDays(30), false);
        back("V14 관객이 줄었으면 아님", row(1, 2, "OLD", -5, open), open.plusDays(30), false);
        back("V14 관객 증감을 모르면 아님", row(1, 2, "OLD", null, open), open.plusDays(30), false);
        back("V14 NEW는 아님", row(1, 2, "NEW", 10, open), open.plusDays(30), false);
        back("V14 개봉일이 없으면 아님", row(1, 2, "OLD", 10, null), open.plusDays(30), false);
        BoxOfficeRow reissue = row(1, 2, "OLD", 10, d("2005-11-10"));
        reissue.setFirstTopDt(d("2026-11-01"));
        back("V14 재개봉은 아님", reissue, d("2026-11-29"), false);
    }

    private static void back(String name, BoxOfficeRow row, LocalDate day, boolean expected) {
        if (row.getFirstTopDt() == null) {
            row.setFirstTopDt(row.getOpenDt() == null ? day : row.getOpenDt());
        }
        ReleaseDay release = ReleaseDay.of(row.getOpenDt(), row.getFirstTopDt(), day);
        check(name, BoxOfficeService.isComeback(row, release, day) == expected);
    }

    private static void rowText() {
        BoxOfficeRow r = row(1, 100, "OLD", 1, null);
        check("V13 ▲100", r.getChangeKind().equals("up") && r.getChangeText().equals("▲100") && r.getChangeLabel().equals("100계단 오름"));
        r = row(1, -5, "OLD", 1, null);
        check("V13 ▼5", r.getChangeKind().equals("down") && r.getChangeText().equals("▼5") && r.getChangeLabel().equals("5계단 내림"));
        r = row(1, 0, "OLD", 1, null);
        check("V13 변동 없음", r.getChangeKind().equals("same") && r.getChangeText().equals("–") && r.getChangeLabel().equals("변동 없음"));
        r = row(1, 0, "NEW", 1, null);
        check("V13 NEW", r.getChangeKind().equals("new") && r.getChangeText().equals("NEW") && r.getChangeLabel().equals("전날 순위에 없던 영화"));
        check("V12 개봉일 없음 글자", r.getOpenText().equals("개봉일 미상"));
        r.setAudiAcc(16924757);
        r.setAudiCnt(901577);
        check("V16 쉼표", r.getAudiAccText().equals("16,924,757") && r.getAudiCntText().equals("901,577"));
    }

    /** 볼 날짜 정하기. 저장: 2026-04-01 ~ 11-29, 받을 수 있는 마지막 날 11-29, 오늘 11-30 */
    private static void chooseDay() throws SQLException {
        shown("고르지 않음", null, "2026-11-29", null);
        shown("빈 값", "", "2026-11-29", null);
        shown("공백", "  ", "2026-11-29", null);
        shown("저장된 날", "2026-06-24", "2026-06-24", null);
        shown("앞뒤 공백", " 2026-06-24 ", "2026-06-24", null);
        shown("V1 글자", "abc", "2026-11-29", "날짜를 알아볼 수 없어요. 2026.11.29 자료를 보여 드려요.");
        shown("V1 없는 날짜", "2026-02-30", "2026-11-29", "날짜를 알아볼 수 없어요. 2026.11.29 자료를 보여 드려요.");
        shown("V1 다른 모양", "2026.06.24", "2026-11-29", "날짜를 알아볼 수 없어요. 2026.11.29 자료를 보여 드려요.");
        shown("V17 스크립트", "<script>alert(1)</script>", "2026-11-29", "날짜를 알아볼 수 없어요. 2026.11.29 자료를 보여 드려요.");
        shown("V2 오늘", "2026-11-30", "2026-11-29", "아직 집계 전이에요. 2026.11.29 자료를 보여 드려요.");
        shown("V2 먼 미래", "2999-12-31", "2026-11-29", "아직 집계 전이에요. 2026.11.29 자료를 보여 드려요.");
        shown("V4 저장된 첫 날보다 이름", "2026-03-31", "2026-04-01", "2026.04.01부터 볼 수 있어요. 2026.04.01 자료를 보여 드려요.");
        shown("V4 아주 옛날", "0001-01-01", "2026-04-01", "2026.04.01부터 볼 수 있어요. 2026.04.01 자료를 보여 드려요.");
        shown("V4 기원전", "-0001-01-01", "2026-04-01", "2026.04.01부터 볼 수 있어요. 2026.04.01 자료를 보여 드려요.");
        shown("V4 첫 날", "2026-04-01", "2026-04-01", null);

        // 낮 12시 전: 받을 수 있는 마지막 날이 11-28
        Fake f = new Fake();
        f.stored.remove(d("2026-11-29"));
        f.last = d("2026-11-28");
        BoxOfficePage p = f.load("2026-11-29");
        check("V3 낮 12시 전의 어제 → " + p.getNotice(), p.getDay().equals(d("2026-11-28")) && p.getNotice().equals("어제 자료는 낮 12시 뒤에 볼 수 있어요. 2026.11.28 자료를 보여 드려요."));
        p = f.load("2026-11-30");
        check("V3 낮 12시 전의 오늘", p.getNotice().equals("아직 집계 전이에요. 2026.11.28 자료를 보여 드려요."));

        f = new Fake();
        f.stored.clear();
        p = f.load(null);
        check("V9 저장된 자료가 없음", p.getRows().isEmpty() && p.getEmptyTitle().equals("아직 저장된 박스오피스가 없어요.") && p.getDay() == null && f.collect.calls == 0 && p.getTop() == null);

        // 이전·다음
        p = new Fake().load("2026-04-01");
        check("V19 첫 날에는 이전이 없음", p.getPrevIso() == null && "2026-04-02".equals(p.getNextIso()));
        p = new Fake().load(null);
        check("V19 마지막 날에는 다음이 없음", p.getNextIso() == null && "2026-11-28".equals(p.getPrevIso()) && p.getPrevText().equals("11.28"));
        check("날짜 글자 " + p.getDateText(), p.getDateText().equals("2026.11.29 (일)"));

        // PC 시계가 뒤로 간 경우 — 저장된 자료는 볼 수 있다
        f = new Fake();
        f.last = d("2026-11-01");
        p = f.load(null);
        check("시계가 뒤로 가도 저장된 최근 날", p.getDay().equals(d("2026-11-29")) && p.getNotice() == null);
    }

    private static void shown(String name, String param, String day, String notice) throws SQLException {
        Fake f = new Fake();
        BoxOfficePage p = f.load(param);
        check(name + " [" + param + "] → " + p.getDay() + " / " + p.getNotice(),
                p.getDay().equals(d(day)) && (notice == null ? p.getNotice() == null : notice.equals(p.getNotice())) && !p.getRows().isEmpty());
    }

    /** 없는 날짜를 받으려 했을 때 */
    private static void failedFill() throws SQLException {
        for (FillResult fail : new FillResult[] {FillResult.FAILED, FillResult.WAITING, FillResult.BUSY}) {
            Fake f = new Fake();
            f.stored.remove(d("2026-11-29"));
            f.collect.answer = fail;
            BoxOfficePage p = f.load(null);
            String why = fail == FillResult.BUSY ? "지금 새 자료를 받는 중이에요." : "지금은 새 자료를 받을 수 없어요.";
            check("V6·V7 고르지 않았을 때 " + fail + " → " + p.getNotice(),
                    p.getDay().equals(d("2026-11-28")) && p.getNotice().equals(why + " 저장된 2026.11.28 자료를 보여 드려요.") && !p.getRows().isEmpty());
            p = f.load("abc");
            check("V1 + V6 안내가 이어짐", p.getNotice().equals("날짜를 알아볼 수 없어요. " + why + " 저장된 2026.11.28 자료를 보여 드려요."));

            f = new Fake();
            f.stored.remove(d("2026-05-10"));
            f.collect.answer = fail;
            p = f.load("2026-05-10");
            String title = fail == FillResult.BUSY ? "지금 다른 자료를 받는 중이에요." : "2026.05.10 자료를 지금 받을 수 없어요.";
            check("V6·V7 고른 날짜 " + fail + " → " + p.getEmptyTitle(), p.getRows().isEmpty() && p.getEmptyTitle().equals(title)
                    && p.getDay().equals(d("2026-05-10")) && "2026-05-09".equals(p.getPrevIso()) && "2026-05-11".equals(p.getNextIso()) && "2026-11-29".equals(p.getLatestIso()));
        }
        Fake f = new Fake();
        f.stored.remove(d("2026-05-10"));
        BoxOfficePage p = f.load("2026-05-10");
        check("V5 없는 날짜를 받아서 보여 줌", p.getDay().equals(d("2026-05-10")) && !p.getRows().isEmpty() && p.getNotice() == null && f.collect.calls == 1);
        f = new Fake();
        f.load("2026-06-24");
        check("있는 날짜는 받지 않음", f.collect.fetched == 0);
        check("U9 고른 날짜는 그날만", f.collect.recentCalls == 0);
        f.load("2026-11-29");
        check("U9 마지막 날을 골라도 그날만", f.collect.recentCalls == 0);
        f.load("2026-03-31");
        check("U9 첫 날보다 이른 날을 고르면 첫 날만", f.collect.recentCalls == 0);
        f.load(null);
        f.load("");
        f.load("abc");
        f.load("2999-12-31");
        check("S1 고르지 않았거나 마지막 날로 돌려보낼 때는 빈 날까지", f.collect.recentCalls == 4);
    }

    /** 전날과 비교, 공동 순위 */
    private static void comparing() throws SQLException {
        Fake f = new Fake();
        f.rows.put(d("2026-06-23"), list(row("A", 1), row("B", 2), row("C", 3)));
        f.rows.put(d("2026-06-24"), list(row("A", 1), row("D", 2), row("B", 2), row("E", 4)));
        BoxOfficePage p = f.load("2026-06-24");
        check("새로 진입 D·E", names(p.getEntered()).equals("D2 E4"));
        check("10위 밖으로 C", names(p.getLeft()).equals("C3"));
        check("V11 공동 2위 표시", !p.getRows().get(0).isTied() && p.getRows().get(1).isTied() && p.getRows().get(2).isTied() && !p.getRows().get(3).isTied());
        check("V15 감독·장르", p.getTopDirectorText().equals("홍길동, 김감독") && p.getTopGenreText().equals("드라마"));
        f.rows.put(d("2026-06-23"), list());
        p = f.load("2026-06-24");
        check("V10 전날 자료가 없으면 비교 안 함", !p.isComparable() && p.getEntered().isEmpty() && p.getLeft().isEmpty());
        f.directors = new ArrayList<>();
        f.genres = new ArrayList<>();
        p = f.load("2026-06-24");
        check("V15 감독·장르가 없으면 빈 글자", p.getTopDirectorText().isEmpty() && p.getTopGenreText().isEmpty());
        f.rows.put(d("2026-06-24"), list(row("A", 1), row("D", 1)));
        check("공동 1위", f.load("2026-06-24").getTop().isTied());
    }

    private static String names(List<BoxOfficeRow> rows) {
        List<String> names = new ArrayList<>();
        rows.forEach(r -> names.add(r.getMovieNm() + r.getRank()));
        return String.join(" ", names);
    }

    private static List<BoxOfficeRow> list(BoxOfficeRow... rows) {
        return new ArrayList<>(List.of(rows));
    }

    private static BoxOfficeRow row(String name, int rank) {
        BoxOfficeRow r = row(rank, 0, "OLD", 0, d("2026-06-01"));
        r.setMovieCd(name);
        r.setMovieNm(name);
        r.setFirstTopDt(d("2026-06-01"));
        return r;
    }

    private static BoxOfficeRow row(int rank, int inten, String oldNew, Integer audiInten, LocalDate open) {
        BoxOfficeRow r = new BoxOfficeRow();
        r.setRank(rank);
        r.setRankInten(inten);
        r.setRankOldAndNew(oldNew);
        r.setAudiInten(audiInten);
        r.setOpenDt(open);
        return r;
    }

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    /** DB 대신 기억만 하는 서비스 */
    private static class Fake extends BoxOfficeService {
        final TreeMap<LocalDate, Boolean> stored = new TreeMap<>();
        final Map<LocalDate, List<BoxOfficeRow>> rows = new TreeMap<>();
        final FakeCollect collect;
        LocalDate last = d("2026-11-29");
        List<String> directors = List.of("홍길동", "김감독");
        List<String> genres = List.of("드라마");

        Fake() {
            this(new FakeCollect());
        }

        private Fake(FakeCollect collect) {
            super(collect);
            this.collect = collect;
            collect.owner = this;
            for (LocalDate day = d("2026-04-01"); !day.isAfter(d("2026-11-29")); day = day.plusDays(1)) {
                stored.put(day, true);
            }
        }

        @Override
        protected LocalDate lastDay() {
            return last;
        }

        @Override
        protected LocalDate today() {
            return d("2026-11-30");
        }

        @Override
        protected LocalDate firstStoredDay() {
            return stored.isEmpty() ? null : stored.firstKey();
        }

        @Override
        protected LocalDate lastStoredDay() {
            return stored.isEmpty() ? null : stored.lastKey();
        }

        @Override
        protected Day readDay(LocalDate day) {
            Day data = new Day();
            data.rows = rows.getOrDefault(day, list(row("가", 1), row("나", 2)));
            data.previous = rows.getOrDefault(day.minusDays(1), list(row("가", 1), row("나", 2)));
            data.directors = directors;
            data.genres = genres;
            return data;
        }
    }

    private static class FakeCollect extends CollectService {
        Fake owner;
        FillResult answer = FillResult.SAVED;
        int calls;
        int fetched;
        int recentCalls;

        FakeCollect() {
            super(new KobisClient());
        }

        @Override
        public FillResult fillRecent(LocalDate end, LocalDate first) {
            recentCalls++;
            return fillDay(end);
        }

        @Override
        public FillResult fillDay(LocalDate day) {
            calls++;
            if (day.isAfter(owner.last)) {
                return FillResult.OUT_OF_RANGE;
            }
            if (owner.stored.containsKey(day)) {
                return FillResult.ALREADY;
            }
            fetched++;
            if (answer == FillResult.SAVED) {
                owner.stored.put(day, true);
            }
            return answer;
        }
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
