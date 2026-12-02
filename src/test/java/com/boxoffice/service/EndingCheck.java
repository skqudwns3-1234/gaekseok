package com.boxoffice.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.EndingAlerts;
import com.boxoffice.dto.WishRow;
import com.boxoffice.service.EndingRule.Level;

/**
 * 상영 종료 임박 규칙 확인 (07_ending-alert, BR-08). Eclipse에서 Run As → Java Application.
 * DB를 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다. 기준일은 2026-12-01로 고정한다.
 */
public class EndingCheck {

    private static final LocalDate BASIS = LocalDate.of(2026, 12, 1);
    private static int failures = 0;

    public static void main(String[] args) {
        screens();
        out();
        upcoming();
        home();
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    private static WishRow row(String open, Integer rank, Integer now, Integer before, String lastTop, Integer lastRank, int outDays) {
        WishRow r = new WishRow();
        r.setMovieCd("20000000");
        r.setMovieNm("시험");
        r.setOpenDt(open == null ? null : LocalDate.parse(open));
        r.setNowRank(rank);
        r.setNowScreens(now);
        r.setPrevScreens(before);
        r.setLastTopDay(lastTop == null ? null : LocalDate.parse(lastTop));
        r.setLastRank(lastRank);
        r.setOutDays(outDays);
        r.setBasis(BASIS);
        EndingRule.apply(r, BASIS);
        return r;
    }

    private static WishRow inTop(int now, Integer before) {
        return row("2026-11-11", 7, now, before, "2026-12-01", 7, 0);
    }

    private static void screens() {
        WishRow lala = row("2016-12-07", 9, 158, 379, "2026-12-01", 9, 0);
        check("라라랜드 379 → 158", lala.getLevel() == Level.SOON && "스크린 7일 전 379 → 158 (−58%)".equals(lala.getReason()));
        check("D4 정확히 절반은 아님", inTop(50, 100).getLevel() == Level.NONE);
        check("D4 절반보다 하나 적음", inTop(49, 100).getLevel() == Level.SOON);
        check("D4 49.9% 줆", inTop(501, 1000).getLevel() == Level.NONE);
        check("D4 7일 전 49개", inTop(10, 49).getLevel() == Level.NONE);
        check("D4 7일 전 50개", inTop(10, 50).getLevel() == Level.SOON);
        check("D4 늘어남", inTop(900, 400).getLevel() == Level.NONE && inTop(900, 400).getReason().equals("지금 7위"));
        check("D2·D3 7일 전 자료 없음", inTop(10, null).getLevel() == Level.NONE);
        check("기준일 스크린 없음", row("2026-11-11", 7, null, 500, "2026-12-01", 7, 0).getLevel() == Level.NONE);
        check("큰 수 쉼표", "스크린 7일 전 1,198 → 455 (−62%)".equals(inTop(455, 1198).getReason()));
        check("반올림", inTop(333, 1000).getReason().endsWith("(−67%)"));
    }

    private static void out() {
        WishRow job = row("2026-11-04", null, null, null, "2026-11-24", 8, 7);
        check("최종면접 7일째", job.getLevel() == Level.SOON && "10위 밖 7일째 · 마지막 11.24 8위".equals(job.getReason()));
        check("D5 14일째", row("2026-11-04", null, null, null, "2026-11-10", 8, 14).getLevel() == Level.SOON);
        check("D5 15일째", row("2026-11-04", null, null, null, "2026-11-10", 8, 15).getLevel() == Level.GONE);
        WishRow old = row("2026-05-20", null, null, null, "2026-05-27", 6, 180);
        check("D5 오래됨", old.getLevel() == Level.GONE && "마지막 10위 안 2026.05.27".equals(old.getReason()));
        check("마지막 순위 없음", row("2026-11-04", null, null, null, "2026-11-24", null, 3).getReason().equals("10위 밖 3일째 · 마지막 11.24"));
        check("D6 개봉일 없음 10위 밖", row(null, null, null, null, "2026-11-28", 4, 2).getLevel() == Level.SOON);
        check("D6 개봉일 없음 10위 안 급감", row(null, 3, 10, 100, "2026-12-01", 3, 0).getLevel() == Level.SOON);
        check("D8 다시 10위 안", row("2026-11-04", 9, 300, null, "2026-12-01", 9, 0).getLevel() == Level.NONE);
    }

    private static void upcoming() {
        WishRow shin = row("2026-12-03", 10, 400, null, "2026-11-28", 10, 2);
        check("D6 개봉 전 상영", shin.getLevel() == Level.UPCOMING && "12.03 개봉 예정".equals(shin.getReason()));
        check("D6 개봉 전에 급감해도 개봉 예정", row("2026-12-03", 5, 10, 100, "2026-12-01", 5, 0).getLevel() == Level.UPCOMING);
        check("개봉일이 기준일이면 개봉 예정 아님", row("2026-12-01", 5, 100, null, "2026-12-01", 5, 0).getLevel() == Level.NONE);
        WishRow none = new WishRow();
        EndingRule.apply(none, null);
        check("D10 자료 없음", none.getLevel() == Level.NONE && "순위 자료 없음".equals(none.getReason()));
        check("D9 4일 전", "4일 전 자료라 지금과 다를 수 있어요".equals(EndingRule.staleText(BASIS, BASIS.plusDays(4))));
        check("D9 3일 전", EndingRule.staleText(BASIS, BASIS.plusDays(3)).isEmpty() && EndingRule.basisText(BASIS).equals("12.01 박스오피스 기준"));
    }

    private static void home() {
        List<WishRow> rows = new ArrayList<>();
        rows.add(inTop(900, 1000));
        check("D1 경고 없음", WishService.alerts(rows, BASIS) == null && WishService.alerts(new ArrayList<>(), BASIS) == null);
        rows.add(inTop(100, 1000));
        rows.add(row("2026-11-04", null, null, null, "2026-11-24", 8, 7));
        rows.add(inTop(400, 1000));
        rows.add(row("2026-11-04", null, null, null, "2026-11-29", 9, 2));
        rows.add(row("2026-05-20", null, null, null, "2026-05-27", 6, 180));
        EndingAlerts a = WishService.alerts(rows, BASIS);
        check("D1 4편 → 3편 + 모두 보기", a.getTotal() == 4 && a.getItems().size() == 3 && a.isMore());
        check("Z8 급한 순: 10위 밖 오래된 것부터", a.getItems().get(0).getOutDays() == 7 && a.getItems().get(1).getOutDays() == 2);
        check("Z8 그다음 많이 준 것", a.getItems().get(2).getDrop() > 0.85);
        check("내려갔을 수 있어요는 홈에 없음", a.getItems().stream().noneMatch(r -> r.getLevel() == Level.GONE));
        check("기준일 글자", a.getBasisText().equals("12.01 박스오피스 기준") && a.getStaleText().isEmpty());
        List<WishRow> sorted = new ArrayList<>(rows);
        WishService.warningsFirst(sorted);
        check("Q1 경고 먼저", sorted.get(0).getLevel() == Level.SOON && sorted.get(3).getLevel() == Level.SOON
                && sorted.get(4).getLevel() == Level.GONE && sorted.get(5).getLevel() == Level.NONE);
        check("Q1 같은 단계는 원래 순서", sorted.get(0) == rows.get(1) && sorted.get(1) == rows.get(2) && sorted.get(2) == rows.get(3));
        rows.subList(1, rows.size()).clear();
        rows.add(row("2026-11-04", null, null, null, "2026-11-24", 8, 7));
        check("1편이면 모두 보기 없음", !WishService.alerts(rows, BASIS).isMore());
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
