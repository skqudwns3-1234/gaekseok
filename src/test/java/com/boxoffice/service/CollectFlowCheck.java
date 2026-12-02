package com.boxoffice.service;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

import org.json.JSONArray;
import org.json.JSONObject;

import com.boxoffice.api.KobisClient;
import com.boxoffice.api.KobisException;
import com.boxoffice.dto.CollectResult;
import com.boxoffice.dto.DailyBoxOffice;
import com.boxoffice.dto.FillResult;
import com.boxoffice.dto.Movie;

/**
 * 수집 흐름 확인 (01_collect 전체 점검, P112–P114). Eclipse에서 Run As → Java Application.
 *
 * DB도 KOBIS도 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다. CollectServiceCheck는 실제 DB에 처음 저장할 때 한 번만 돌릴 수 있어서,
 * 멈춤·건너뜀·연속 실패 같은 흐름은 여기서 본다.
 */
public class CollectFlowCheck {

    private static int failures = 0;

    public static void main(String[] args) throws Exception {
        // R1: 낮 12시 경계
        lastDay("R1 자정", "2026-11-30T00:00:00", "2026-11-28");
        lastDay("R1 낮 12시 직전", "2026-11-30T11:59:59.999999999", "2026-11-28");
        lastDay("R1 낮 12시", "2026-11-30T12:00:00", "2026-11-29");
        lastDay("R1 밤", "2026-11-30T23:59:59", "2026-11-29");
        lastDay("R1 새해 첫날 오전", "2026-01-01T00:10:00", "2025-12-30");
        lastDay("R1 3월 1일 오후", "2026-03-01T15:00:00", "2026-02-28");

        // R2: 받을 수 있는 범위 밖이면 부르지 않는다
        LocalDate first = CollectService.FIRST_DAY;
        LocalDate last = CollectService.lastDay();
        refused("R2 2024-12-31부터", LocalDate.of(2024, 12, 31), first.plusDays(3));
        refused("R2 기원전 1년", LocalDate.of(-1, 1, 1), LocalDate.of(-1, 1, 2));
        refused("R2 서기 1년", LocalDate.of(1, 1, 1), LocalDate.of(1, 1, 2));
        refused("R1 마지막 날 다음 날까지", last, last.plusDays(1));
        refused("BR-03 32일", first, first.plusDays(31));
        refused("BR-03 거꾸로", first.plusDays(1), first);
        Fake edge = new Fake();
        check("R2 2025-01-01은 받을 수 있음", edge.collect(first, first).getSavedDays() == 1);
        check("R1 마지막 날은 받을 수 있음", new Fake().collect(last, last).getSavedDays() == 1);
        Fake early = new Fake();
        check("R2 자동 보충도 2024년은 안 부름", early.fillDay(LocalDate.of(2024, 12, 31)) == FillResult.OUT_OF_RANGE && early.client.dailyCalls == 0);
        check("R1 자동 보충도 마지막 날 뒤는 안 부름", early.fillDay(last.plusDays(1)) == FillResult.OUT_OF_RANGE && early.client.dailyCalls == 0);

        recent();

        // X3: 하루만 실패하면 나머지는 계속
        Fake f = new Fake();
        f.client.failDays.put("20260602", KobisException.Kind.NETWORK);
        CollectResult r = f.collect(day(1), day(5));
        check("X3 하루만 실패 " + text(r), r.getSavedDays() == 4 && r.getFailedDays() == 1 && r.getStopReason() == null);

        // X4: 연속 3일이면 멈춤, 중간에 성공하면 다시 센다
        f = new Fake();
        for (int d = 2; d <= 9; d++) {
            f.client.failDays.put("2026060" + d, KobisException.Kind.NETWORK);
        }
        r = f.collect(day(1), day(9));
        check("X4 3일 연속이면 멈춤 " + text(r), r.getSavedDays() == 1 && r.getFailedDays() == 3 && r.getNotTriedDays() == 5 && f.client.dailyCalls == 4);
        f = new Fake();
        for (String d : new String[] {"20260601", "20260602", "20260604", "20260605"}) {
            f.client.failDays.put(d, KobisException.Kind.DATA);
        }
        r = f.collect(day(1), day(6));
        check("X4 사이에 성공하면 멈추지 않음 " + text(r), r.getSavedDays() == 2 && r.getFailedDays() == 4 && r.getStopReason() == null);

        // X2·X5: 키·faultInfo는 바로 멈춤
        for (KobisException.Kind kind : new KobisException.Kind[] {KobisException.Kind.KEY, KobisException.Kind.FAULT, KobisException.Kind.CONFIG}) {
            f = new Fake();
            f.client.failDays.put("20260602", kind);
            r = f.collect(day(1), day(5));
            check("X2·X5 " + kind + "는 바로 멈춤 " + text(r), r.getSavedDays() == 1 && r.getNotTriedDays() == 3 && r.getStopReason() != null);
        }

        // X11: 이미 있는 날은 부르지 않음
        f = new Fake();
        f.stored.add(day(1));
        f.stored.add(day(3));
        r = f.collect(day(1), day(3));
        check("X11 있는 날은 건너뜀 " + text(r), r.getSavedDays() == 1 && r.getSkippedDays() == 2 && f.client.dailyCalls == 1);

        // R5: 상세 연결이 3번 이어서 끊기면 남은 상세는 시도하지 않고, 박스오피스는 계속 저장
        f = new Fake();
        f.client.failAllDetails = KobisException.Kind.NETWORK;
        r = f.collect(day(1), day(4));
        check("R5 상세만 멈춤 " + text(r), r.getSavedDays() == 4 && f.client.movieCalls == 3 && r.getFailedDetails() == 3 && r.isDetailsStopped() && r.getStopReason() == null);
        check("R5 기록에도 남음", r.toLogMessage().contains("남은 상세는 시도 안 함"));

        // 상세 실패가 두 번이면 계속, 성공하면 다시 센다
        f = new Fake();
        f.client.failFirstDetails = 2;
        r = f.collect(day(1), day(1));
        check("R5 두 번 끊긴 뒤 성공하면 계속 " + text(r), f.client.movieCalls == 10 && r.getFailedDetails() == 2 && r.getNewMovies() == 8 && !r.isDetailsStopped());

        // 내용이 이상한 상세는 몇 편이든 세지 않고 다 시도
        f = new Fake();
        f.client.failAllDetails = KobisException.Kind.DATA;
        r = f.collect(day(1), day(1));
        check("상세 내용 문제는 다 시도 " + text(r), f.client.movieCalls == 10 && r.getFailedDetails() == 10 && !r.isDetailsStopped());

        // 상세에서 호출 제한(FAULT)이면 전체를 멈추고, R5 문구는 나오지 않음
        f = new Fake();
        f.client.failAllDetails = KobisException.Kind.FAULT;
        r = f.collect(day(1), day(4));
        check("X5 상세에서 거절되면 전체 멈춤 " + text(r), r.getSavedDays() == 1 && r.getNotTriedDays() == 3 && r.getStopReason() != null && !r.isDetailsStopped());

        // BR-04: 예전에 실패한 상세는 관리자 수집에서만 다시
        f = new Fake();
        f.oldWithoutDetail.add("20990001");
        f.stored.add(day(1));
        r = f.collect(day(1), day(1));
        check("BR-04 관리자 수집은 옛 상세를 다시 " + text(r), f.client.movieCalls == 1 && r.getNewMovies() == 1);
        f = new Fake();
        f.oldWithoutDetail.add("20990001");
        check("자동 보충은 그날 영화만", f.fillDay(day(1)) == FillResult.SAVED && f.client.movieCalls == 10 && f.logs == 1);
        f = new Fake();
        f.stored.add(day(1));
        check("자동 보충 — 있는 날은 기록도 없음", f.fillDay(day(1)) == FillResult.ALREADY && f.logs == 0);

        // E3: 실패하면 10분 동안 다시 부르지 않는다
        f = new Fake();
        f.client.failDays.put("20260601", KobisException.Kind.NETWORK);
        check("E3 연결 실패", f.fillDay(day(1)) == FillResult.FAILED && f.client.dailyCalls == 1 && f.logs == 1);
        check("E3 바로 다시 열면 안 부름", f.fillDay(day(1)) == FillResult.WAITING && f.client.dailyCalls == 1 && f.logs == 1);
        check("E3 연결 문제면 다른 날짜도 쉼", f.fillDay(day(2)) == FillResult.WAITING && f.client.dailyCalls == 1);
        f.clock = f.clock.plus(Duration.ofMinutes(10)).minusMillis(1);
        check("E3 10분 직전까지 쉼", f.fillDay(day(2)) == FillResult.WAITING);
        f.clock = f.clock.plusMillis(1);
        check("E3 10분이 지나면 다시 부름", f.fillDay(day(2)) == FillResult.SAVED && f.client.dailyCalls == 2);
        check("E3 다른 날짜를 받으면 쉬는 것도 풀림", f.fillDay(day(3)) == FillResult.SAVED);
        for (KobisException.Kind kind : new KobisException.Kind[] {KobisException.Kind.KEY, KobisException.Kind.FAULT, KobisException.Kind.CONFIG}) {
            f = new Fake();
            f.client.failDays.put("20260601", kind);
            check("E3 " + kind + "도 모두 쉼", f.fillDay(day(1)) == FillResult.FAILED && f.fillDay(day(2)) == FillResult.WAITING);
        }
        f = new Fake();
        f.client.failDays.put("20260601", KobisException.Kind.DATA);
        check("E3 내용 문제는 그 날짜만", f.fillDay(day(1)) == FillResult.FAILED && f.fillDay(day(1)) == FillResult.WAITING && f.fillDay(day(2)) == FillResult.SAVED);
        check("E3 다른 날짜를 받아도 그 날짜는 계속 쉼", f.fillDay(day(1)) == FillResult.WAITING);
        f = new Fake();
        f.failSave.add(day(1));
        check("E3 저장 실패도 그 날짜만", f.fillDay(day(1)) == FillResult.FAILED && f.fillDay(day(1)) == FillResult.WAITING && f.fillDay(day(2)) == FillResult.SAVED);
        f = new Fake();
        f.client.failDays.put("20260601", KobisException.Kind.NETWORK);
        f.fillDay(day(1));
        check("E3 관리자 수집은 쉬지 않음", f.collect(day(2), day(2)).getSavedDays() == 1);
        check("E3 관리자 수집이 성공하면 자동 보충도 다시 됨", f.fillDay(day(3)) == FillResult.SAVED);

        // DB 저장 실패
        f = new Fake();
        f.failSave.add(day(2));
        r = f.collect(day(1), day(3));
        check("X10 저장 실패는 그 날만 " + text(r), r.getSavedDays() == 2 && r.getFailedDays() == 1);
        f = new Fake();
        f.lostRace.add(day(1));
        r = f.collect(day(1), day(1));
        check("X12 다른 쪽이 먼저 저장했으면 건너뜀", r.getSkippedDays() == 1 && r.getSavedDays() == 0);

        // X14: 예상 못 한 예외 뒤에도 다시 수집할 수 있음
        f = new Fake();
        f.explode = true;
        try {
            f.collect(day(1), day(1));
            check("X14 예외가 나와야 함", false);
        } catch (IllegalStateException e) {
            check("X14 예외 뒤 다음 수집이 됨", new Fake().collect(day(1), day(1)).getSavedDays() == 1);
        }

        // X13: 동시에 두 번
        Fake slow = new Fake();
        slow.client.started = new CountDownLatch(1);
        slow.client.release = new CountDownLatch(1);
        CollectResult[] got = new CollectResult[1];
        Thread t = new Thread(() -> {
            try {
                got[0] = slow.collect(day(1), day(1));
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        });
        t.start();
        slow.client.started.await();
        Fake second = new Fake();
        check("X13 수집 중 또 수집하면 거절", second.collect(day(2), day(2)) == null && second.client.dailyCalls == 0);
        check("X13 자동 보충도 거절", second.fillDay(day(2)) == FillResult.BUSY && second.client.dailyCalls == 0);
        slow.client.release.countDown();
        t.join();
        check("X13 먼저 시작한 것은 끝까지", got[0] != null && got[0].getSavedDays() == 1);

        // 기록 길이
        f = new Fake();
        for (int d = 1; d <= 31; d++) {
            if (d % 3 != 0) {
                f.client.failDays.put(String.format("202607%02d", d), KobisException.Kind.DATA);
            }
        }
        r = f.collect(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31));
        check("기록 문장은 500자 이하 (" + r.toLogMessage().length() + "자, 실패 " + r.getFailedDays() + "일)", r.toLogMessage().length() <= 500 && r.getFailedDays() == 21);

        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    /** DB 대신 기억만 하는 서비스 */
    /** S1 기본 화면: 마지막 날 + 최근 7일의 빈 날 (U1~U8) */
    private static void recent() throws SQLException {
        LocalDate first = day(1);
        LocalDate end = day(20);
        Fake f = with(first, day(17));
        check("U1 3일 안 열었으면 모두 받음", f.fillRecent(end, first) == FillResult.SAVED && f.stored.containsAll(List.of(day(18), day(19), end)) && f.client.dailyCalls == 3);
        check("U1 마지막 날을 먼저 받음", f.client.called.equals(List.of("20260620", "20260618", "20260619")));
        check("U3 다 있으면 부르지도 기록하지도 않음", f.fillRecent(end, first) == FillResult.ALREADY && f.client.dailyCalls == 3 && f.logs == 3);
        f = with(first, end);
        f.stored.remove(day(16));
        check("U2 가운데 하루만 받음", f.fillRecent(end, first) == FillResult.ALREADY && f.client.called.equals(List.of("20260616")));
        f = with(first, day(10));
        check("U4 10일이면 최근 7일만", f.fillRecent(end, first) == FillResult.SAVED && f.client.dailyCalls == 7 && f.stored.contains(day(14)) && !f.stored.contains(day(13)));
        f = with(day(18), day(18));
        check("U5 저장된 첫 날 앞은 받지 않음", f.fillRecent(end, day(18)) == FillResult.SAVED && f.client.called.equals(List.of("20260620", "20260619")));
        f = with(first, day(17));
        f.client.failDays.put("20260620", KobisException.Kind.NETWORK);
        check("U6 마지막 날이 안 되면 빈 날은 시도하지 않음", f.fillRecent(end, first) == FillResult.FAILED && f.client.dailyCalls == 1);
        check("U6 다시 열면 부르지 않음", f.fillRecent(end, first) == FillResult.WAITING && f.client.dailyCalls == 1);
        f = with(first, day(17));
        f.client.failDays.put("20260618", KobisException.Kind.NETWORK);
        check("U7 빈 날에서 실패해도 마지막 날은 정상", f.fillRecent(end, first) == FillResult.SAVED && f.client.called.equals(List.of("20260620", "20260618")));
        check("U7 다시 열면 쉼", f.fillRecent(end, first) == FillResult.ALREADY && f.client.dailyCalls == 2);
        f.client.failDays.clear();
        f.clock = f.clock.plus(Duration.ofMinutes(10));
        check("U7 10분 뒤 나머지를 채움", f.fillRecent(end, first) == FillResult.ALREADY && f.stored.containsAll(List.of(day(18), day(19))));
        f = with(first, day(17));
        f.client.failDays.put("20260618", KobisException.Kind.DATA);
        f.fillRecent(end, first);
        check("U7 내용 문제인 날도 일단 멈춤", f.client.dailyCalls == 2 && !f.stored.contains(day(19)));
        f.fillRecent(end, first);
        check("U7 다음에는 그 날만 건너뛰고 채움", f.client.dailyCalls == 3 && f.stored.contains(day(19)) && !f.stored.contains(day(18)));
        f = with(first, day(10));
        f.tick = Duration.ofSeconds(7);
        f.fillRecent(end, first);
        check("U1 20초가 넘으면 남은 날은 다음에 (" + f.client.dailyCalls + "번)", f.client.dailyCalls > 1 && f.client.dailyCalls < 7);
        f = new Fake();
        check("받을 수 없는 날이면 아무것도 안 함", f.fillRecent(CollectService.lastDay().plusDays(1), first) == FillResult.OUT_OF_RANGE && f.client.dailyCalls == 0);
    }

    private static Fake with(LocalDate from, LocalDate to) {
        Fake f = new Fake();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            f.stored.add(d);
        }
        return f;
    }

    private static class Fake extends CollectService {
        Duration tick = Duration.ZERO;
        final FakeClient client;
        final Set<LocalDate> stored = new HashSet<>();
        final Set<LocalDate> failSave = new HashSet<>();
        final Set<LocalDate> lostRace = new HashSet<>();
        final List<String> oldWithoutDetail = new ArrayList<>();
        final Set<String> detailed = new HashSet<>();
        List<DailyBoxOffice> lastRows = new ArrayList<>();
        boolean explode;
        int logs;
        Instant clock = Instant.parse("2026-11-30T09:00:00Z");

        Fake() {
            this(new FakeClient());
        }

        private Fake(FakeClient client) {
            super(client, new RetryGuard(Duration.ofMinutes(10)));
            this.client = client;
        }

        @Override
        protected Instant now() {
            clock = clock.plus(tick);
            return clock;
        }

        @Override
        protected boolean exists(LocalDate day) {
            if (explode) {
                throw new IllegalStateException("일부러");
            }
            return stored.contains(day);
        }

        @Override
        protected boolean saveDay(LocalDate day, List<DailyBoxOffice> rows) throws SQLException {
            if (failSave.contains(day)) {
                throw new SQLException("일부러", "22001", 1406);
            }
            if (lostRace.contains(day)) {
                return false;
            }
            lastRows = rows;
            return stored.add(day);
        }

        @Override
        protected List<LocalDate> missingDays(LocalDate from, LocalDate to) {
            List<LocalDate> missing = new ArrayList<>();
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                if (!stored.contains(d)) {
                    missing.add(d);
                }
            }
            return missing;
        }

        @Override
        protected List<String> withoutDetail(LocalDate day) {
            List<String> codes = new ArrayList<>();
            if (day == null) {
                codes.addAll(oldWithoutDetail);
            } else {
                for (DailyBoxOffice row : lastRows) {
                    codes.add(row.getMovieCd());
                }
            }
            codes.removeAll(detailed);
            return codes;
        }

        @Override
        protected void saveDetail(Movie movie) {
            detailed.add(movie.getMovieCd());
        }

        @Override
        protected void writeLog(String trigger, CollectResult result, LocalDateTime startedAt) {
            logs++;
        }
    }

    /** KOBIS 대신 만든 응답을 돌려주는 클라이언트. 날마다 다른 영화 10편 */
    private static class FakeClient extends KobisClient {
        final java.util.Map<String, KobisException.Kind> failDays = new java.util.HashMap<>();
        KobisException.Kind failAllDetails;
        int failFirstDetails;
        final List<String> called = new ArrayList<>();
        int dailyCalls;
        int movieCalls;
        CountDownLatch started;
        CountDownLatch release;

        FakeClient() {
            super("https://example.invalid", "FAKE");
        }

        @Override
        protected String fetch(String path, String name, String value) throws KobisException {
            if (path.contains("searchMovieInfo")) {
                movieCalls++;
                if (failAllDetails != null || movieCalls <= failFirstDetails) {
                    throw new KobisException(failAllDetails == null ? KobisException.Kind.NETWORK : failAllDetails, "일부러 상세 실패");
                }
                return new JSONObject().put("movieInfoResult", new JSONObject().put("movieInfo",
                        new JSONObject().put("movieCd", value).put("movieNm", "영화 " + value))).toString();
            }
            dailyCalls++;
            called.add(value);
            if (started != null) {
                started.countDown();
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            KobisException.Kind kind = failDays.get(value);
            if (kind != null) {
                throw new KobisException(kind, "일부러 " + kind);
            }
            JSONArray list = new JSONArray();
            for (int i = 1; i <= 10; i++) {
                list.put(new JSONObject().put("rank", String.valueOf(i)).put("rankInten", "0").put("rankOldAndNew", "OLD")
                        .put("movieCd", value.substring(2) + String.format("%02d", i)).put("movieNm", "영화 " + i).put("openDt", "2026-05-01")
                        .put("audiCnt", "1").put("audiAcc", "1").put("scrnCnt", "1").put("showCnt", "1"));
            }
            return new JSONObject().put("boxOfficeResult", new JSONObject().put("showRange", value + "~" + value)
                    .put("dailyBoxOfficeList", list)).toString();
        }
    }

    private static void lastDay(String name, String now, String expected) {
        LocalDate got = CollectService.lastDay(LocalDateTime.parse(now));
        check(name + " " + now + " → " + got, got.equals(LocalDate.parse(expected)));
    }

    private static void refused(String name, LocalDate from, LocalDate to) throws SQLException {
        Fake f = new Fake();
        try {
            f.collect(from, to);
            check(name + " — 거절해야 함", false);
        } catch (IllegalArgumentException e) {
            check(name + " 거절, KOBIS 호출 0", f.client.dailyCalls == 0);
        }
    }

    private static LocalDate day(int d) {
        return LocalDate.of(2026, 6, d);
    }

    private static String text(CollectResult r) {
        return r == null ? "null" : "[저장 " + r.getSavedDays() + " 건너뜀 " + r.getSkippedDays() + " 실패 " + r.getFailedDays()
                + " 새 영화 " + r.getNewMovies() + " 상세 실패 " + r.getFailedDetails() + " 시도 안 한 날 " + r.getNotTriedDays() + "]";
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
