package com.boxoffice.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.json.JSONObject;

import com.boxoffice.api.KobisClient;
import com.boxoffice.api.KobisException;
import com.boxoffice.api.KobisParser;
import com.boxoffice.dto.CollectResult;
import com.boxoffice.dto.FillResult;
import com.boxoffice.util.DBUtil;

/**
 * 수집 서비스 확인 (01_collect). Eclipse에서 Run As → Java Application.
 *
 * 주의: 진짜 DB에 2026-06-01 ~ 06-07을 저장하고 수집 기록(collect_logs)도 남긴다. 가짜 데이터는 넣지 않고 지우지도 않는다.
 * 06-01~06-04가 비어 있을 때 한 번 돌리는 용도 — 이미 있으면 시작하지 않는다.
 */
public class CollectServiceCheck {

    private static final String FAKE_KEY = "FAKEKEY0000000000000000000000000";
    private static int failures = 0;

    public static void main(String[] args) throws Exception {
        if (count("SELECT COUNT(*) FROM daily_box_offices WHERE target_dt BETWEEN '2026-06-01' AND '2026-06-07'") > 0) {
            System.out.println("06-01~06-07 자료가 이미 있어 시작하지 않음");
            return;
        }

        // X3·X9: 06-02만 연결 실패, 상세는 모두 빈 응답 → 그 날만 실패하고 박스오피스는 남는다
        CollectResult r = new CollectService(new Tricky() {
            @Override
            protected String change(String path, String value) throws KobisException {
                if (value.equals("20260602")) {
                    throw new KobisException(KobisException.Kind.NETWORK, "일부러 실패");
                }
                return path.contains("searchMovieInfo") ? "{\"movieInfoResult\":{\"movieInfo\":{\"movieCd\":null}}}" : null;
            }
        }).collect(day(1), day(3));
        check("X3 하루만 실패: " + text(r), r.getSavedDays() == 2 && r.getFailedDays() == 1 && r.getStopReason() == null);
        check("X9 상세 실패여도 박스오피스 저장", rows(1) == 10 && rows(2) == 0 && rows(3) == 10
                && r.getFailedDetails() > 0 && r.getNewMovies() == 0);
        check("X9 detail_loaded=FALSE로 남음", count("SELECT COUNT(*) FROM movies WHERE detail_loaded") == 0
                && count("SELECT COUNT(*) FROM movie_genres") == 0);

        // X11: 이미 있는 날은 부르지 않는다
        Tricky counting = new Tricky();
        r = new CollectService(counting).collect(day(1), day(1));
        check("X11 건너뜀, 박스오피스 호출 0: " + text(r), r.getSkippedDays() == 1 && counting.dailyCalls.get() == 0);
        check("BR-04 예전에 실패한 상세를 다시 받음", r.getNewMovies() > 0
                && count("SELECT COUNT(*) FROM movies WHERE detail_loaded = FALSE") == 0);
        check("AC-03-1 장르·국가가 저장됨", count("SELECT COUNT(*) FROM movies m WHERE NOT EXISTS "
                + "(SELECT 1 FROM movie_nations n WHERE n.movie_cd = m.movie_cd)") == 0);
        counting = new Tricky();
        r = new CollectService(counting).collect(day(1), day(1));
        check("AC-03-2 있는 상세는 다시 안 부름", counting.movieCalls.get() == 0 && r.getNewMovies() == 0);

        // X4: 계속 실패하면 3일에서 멈춘다
        r = new CollectService(new Tricky() {
            @Override
            protected String change(String path, String value) throws KobisException {
                throw new KobisException(KobisException.Kind.NETWORK, "일부러 실패");
            }
        }).collect(day(4), day(10));
        check("X4 3일 연속 실패면 멈춤: " + text(r), r.getFailedDays() == 3 && r.getNotTriedDays() == 4 && r.getStopReason() != null);

        // X2: 키 오류는 바로 멈춘다
        r = new CollectService(new FakeKey()).collect(day(4), day(6));
        check("X2 키 오류는 하루 만에 멈춤: " + text(r), r.getFailedDays() == 1 && r.getNotTriedDays() == 2);

        // X10: 10번째 줄이 DB에 안 들어가면 그 날 0줄, 새 영화 줄도 되돌림
        int moviesBefore = count("SELECT COUNT(*) FROM movies");
        r = new CollectService(new Tricky() {
            @Override
            protected String change(String path, String value) throws KobisException {
                JSONObject o = new JSONObject(real(path, "targetDt", value));
                o.getJSONObject("boxOfficeResult").getJSONArray("dailyBoxOfficeList").getJSONObject(9).put("salesShare", "99999.9");
                return o.toString();
            }
        }).collect(day(4), day(4));
        check("X10 도중 실패하면 0줄: " + text(r), r.getFailedDays() == 1 && rows(4) == 0 && count("SELECT COUNT(*) FROM movies") == moviesBefore);

        // X14: 예상 못 한 예외 뒤에도 다음 수집이 된다
        try {
            new CollectService(new Tricky() {
                @Override
                protected String change(String path, String value) {
                    throw new IllegalStateException("일부러");
                }
            }).collect(day(4), day(4));
            check("X14 예외가 나와야 함", false);
        } catch (IllegalStateException e) {
            r = new CollectService(new Tricky()).collect(day(1), day(1));
            check("X14 예외 뒤 다음 수집이 막히지 않음", r != null && r.getSkippedDays() == 1);
        }

        // X12: 같은 날짜를 두 곳에서 동시에 저장
        var rows = KobisParser.parseDaily(new Tricky().getDailyBoxOffice(day(4)), day(4));
        CollectService direct = new CollectService(new Tricky());
        AtomicInteger saved = new AtomicInteger();
        AtomicInteger skipped = new AtomicInteger();
        AtomicInteger errors = new AtomicInteger();
        together(() -> {
            try {
                (direct.saveDay(day(4), rows) ? saved : skipped).incrementAndGet();
            } catch (SQLException e) {
                errors.incrementAndGet();
                System.out.println("   SQL 오류 " + e.getErrorCode());
            }
        });
        check("X12 동시 저장: 저장 " + saved + " 건너뜀 " + skipped + " 오류 " + errors,
                saved.get() == 1 && skipped.get() == 1 && rows(4) == 10);

        // X13: 동시에 두 번 수집 — 하나는 null. 첫 호출을 붙잡아 두어 겹치게 한다
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CollectResult[] slow = new CollectResult[1];
        Thread t = new Thread(() -> {
            try {
                slow[0] = new CollectService(new Tricky() {
                    @Override
                    protected String change(String path, String value) {
                        started.countDown();
                        try {
                            release.await();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        return null;
                    }
                }).collect(day(5), day(5));
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
        t.start();
        started.await();
        check("X13 수집 중 또 수집하면 거절", new CollectService(new Tricky()).collect(day(6), day(6)) == null && rows(6) == 0);
        check("X13 자동 보충도 거절", new CollectService(new Tricky()).fillDay(day(6)) == FillResult.BUSY && rows(6) == 0);
        release.countDown();
        t.join();
        check("X13 먼저 시작한 것은 끝까지", slow[0] != null && slow[0].getSavedDays() == 1 && rows(5) == 10);

        // FR-02 자동 보충
        check("AC-02-1 자동 보충", new CollectService(new Tricky()).fillDay(day(6)) == FillResult.SAVED && rows(6) == 10);
        check("자동 보충 — 있는 날짜는 기록도 안 남김", new CollectService(new Tricky()).fillDay(day(6)) == FillResult.ALREADY);
        check("자동 보충 — 오늘은 안 부름", new CollectService(new Tricky()).fillDay(CollectService.lastDay().plusDays(1)) == FillResult.OUT_OF_RANGE);

        // 마무리: 진짜로 06-01~06-07 (02는 X3에서 일부러 실패시켜 비어 있으므로 02·07이 저장됨)
        r = new CollectService().collect(day(1), day(7));
        check("마무리 06-01~07: " + text(r), r.getSavedDays() == 2 && r.getSkippedDays() == 5 && r.getFailedDays() == 0);
        check("7일 × 10줄", count("SELECT COUNT(*) FROM daily_box_offices WHERE target_dt BETWEEN '2026-06-01' AND '2026-06-07'") == 70);
        check("상세 못 받은 영화 0", count("SELECT COUNT(*) FROM movies WHERE detail_loaded = FALSE") == 0);
        check("X1 수집 기록에 가짜 키 없음", count("SELECT COUNT(*) FROM collect_logs WHERE message LIKE '%" + FAKE_KEY + "%'") == 0);
        String key = com.boxoffice.util.ApiConfig.getKobisKey();
        check("X1 수집 기록에 진짜 키 없음", countLike(key) == 0);
        System.out.println("영화 " + count("SELECT COUNT(*) FROM movies") + "편, 수집 기록 " + count("SELECT COUNT(*) FROM collect_logs") + "줄");
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    /** 진짜 KOBIS를 부르되, change()가 값을 주면 그것을 대신 돌려준다 */
    private static class Tricky extends KobisClient {
        final AtomicInteger dailyCalls = new AtomicInteger();
        final AtomicInteger movieCalls = new AtomicInteger();

        @Override
        protected String fetch(String path, String name, String value) throws KobisException {
            (path.contains("searchMovieInfo") ? movieCalls : dailyCalls).incrementAndGet();
            String changed = change(path, value);
            return changed != null ? changed : super.fetch(path, name, value);
        }

        protected String change(String path, String value) throws KobisException {
            return null;
        }

        protected String real(String path, String name, String value) throws KobisException {
            return super.fetch(path, name, value);
        }
    }

    private static class FakeKey extends KobisClient {
        FakeKey() {
            super("https://www.kobis.or.kr/kobisopenapi/webservice/rest", FAKE_KEY);
        }
    }

    private static void together(Runnable action) throws InterruptedException {
        CountDownLatch go = new CountDownLatch(1);
        Thread[] threads = new Thread[2];
        for (int i = 0; i < 2; i++) {
            threads[i] = new Thread(() -> {
                try {
                    go.await();
                    action.run();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            threads[i].start();
        }
        go.countDown();
        for (Thread t : threads) {
            t.join();
        }
    }

    private static LocalDate day(int d) {
        return LocalDate.of(2026, 6, d);
    }

    private static int rows(int d) throws SQLException {
        return count("SELECT COUNT(*) FROM daily_box_offices WHERE target_dt = '" + day(d) + "'");
    }

    /** 이 확인 클래스 안의 고정된 문장만 받는다 */
    private static int count(String sql) throws SQLException {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static int countLike(String value) throws SQLException {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM collect_logs WHERE INSTR(COALESCE(message, ''), ?) > 0")) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static String text(CollectResult r) {
        return r == null ? "null" : "저장 " + r.getSavedDays() + " 건너뜀 " + r.getSkippedDays() + " 실패 " + r.getFailedDays()
                + " 새 영화 " + r.getNewMovies() + " 상세 실패 " + r.getFailedDetails() + " / " + r.toLogMessage();
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
