package com.boxoffice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.boxoffice.api.KobisClient;
import com.boxoffice.api.KobisException;
import com.boxoffice.api.KobisParser;
import com.boxoffice.dao.BoxOfficeDao;
import com.boxoffice.dao.CollectLogDao;
import com.boxoffice.dao.MovieDao;
import com.boxoffice.dto.CollectLog;
import com.boxoffice.dto.CollectResult;
import com.boxoffice.dto.CollectStatus;
import com.boxoffice.dto.DailyBoxOffice;
import com.boxoffice.dto.FillResult;
import com.boxoffice.dto.Movie;
import com.boxoffice.util.DBUtil;

/**
 * 박스오피스 수집 (01_collect, FR-01·02·03).
 *
 * - 한 날짜의 10줄은 한 트랜잭션(모두 저장되거나 모두 안 됨), 영화 상세는 영화마다 따로 한 트랜잭션.
 *   상세가 실패해도 박스오피스는 남아야 하기 때문 (EX-08)
 * - KOBIS를 기다리는 동안에는 DB 연결을 잡고 있지 않는다
 * - 수집은 한 번에 하나만 (BR-17)
 */
public class CollectService {

    public static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    /** 받을 수 있는 가장 이른 날 (BR-03, PRD Q7) */
    public static final LocalDate FIRST_DAY = LocalDate.of(2025, 1, 1);
    /** 한 번에 받을 수 있는 최대 날짜 수 (BR-03, C2) */
    public static final int MAX_DAYS = 31;
    /** 이 시각 전에는 어제 자료를 받지 않는다 — KOBIS의 전날 통계는 다음 날 오전까지 바뀐다 (BR-02, E09) */
    private static final LocalTime SETTLED_AT = LocalTime.NOON;
    /** 이만큼 연속으로 실패하면 멈춘다 (C4) */
    private static final int MAX_STREAK = 3;
    /** 기본 화면을 열 때 이만큼의 최근 날짜에서 빈 날을 채운다 (02 전체 점검 S1) */
    private static final int RECENT_DAYS = 7;
    /** 빈 날을 채우느라 화면이 너무 오래 기다리지 않게 — 넘으면 남은 날은 다음에 (S1) */
    private static final Duration RECENT_LIMIT = Duration.ofSeconds(20);

    private static final Logger LOG = Logger.getLogger(CollectService.class.getName());

    /** 지금 수집 중인가. 서블릿 객체가 여럿이어도 하나만 있도록 static */
    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);

    /** 자동 보충이 실패하면 10분 동안 다시 부르지 않는다 (02_boxoffice E3). 서블릿이 여럿이어도 함께 쓰도록 static */
    private static final RetryGuard GUARD = new RetryGuard(Duration.ofMinutes(10));

    private final KobisClient client;
    private final RetryGuard guard;
    private final MovieDao movieDao = new MovieDao();
    private final BoxOfficeDao boxOfficeDao = new BoxOfficeDao();
    private final CollectLogDao logDao = new CollectLogDao();

    public CollectService() {
        this(new KobisClient());
    }

    /** 확인용 — 실패하는 KobisClient를 넣어 볼 때 (src/test) */
    public CollectService(KobisClient client) {
        this(client, GUARD);
    }

    /** 확인용 — 쉬는 시간을 따로 두고 볼 때 (src/test) */
    CollectService(KobisClient client, RetryGuard guard) {
        this.client = client;
        this.guard = guard;
    }

    /** 지금 받을 수 있는 마지막 날 — 낮 12시 전이면 그저께, 뒤면 어제 (BR-02) */
    public static LocalDate lastDay() {
        return lastDay(LocalDateTime.now(SEOUL));
    }

    /** 시각을 넣어 확인할 수 있게 나눔 (src/test) */
    static LocalDate lastDay(LocalDateTime now) {
        return now.toLocalDate().minusDays(now.toLocalTime().isBefore(SETTLED_AT) ? 2 : 1);
    }

    /**
     * 관리자 기간 수집 (FR-01). 기간 검사는 Servlet이 먼저 하지만 여기서도 다시 막는다.
     *
     * @return 결과. 이미 다른 수집이 도는 중이면 null
     */
    public CollectResult collect(LocalDate from, LocalDate to) throws SQLException {
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days < 1 || days > MAX_DAYS || from.isBefore(FIRST_DAY) || to.isAfter(lastDay())) {
            throw new IllegalArgumentException("수집 기간이 규칙(BR-03)에 맞지 않음");
        }
        return run("ADMIN", from, to);
    }

    /** 없는 날짜 자동 보충 (FR-02). 이미 있으면 부르지 않고 기록도 남기지 않는다 */
    public FillResult fillDay(LocalDate day) throws SQLException {
        if (day.isBefore(FIRST_DAY) || day.isAfter(lastDay())) {
            return FillResult.OUT_OF_RANGE;
        }
        if (exists(day)) {
            return FillResult.ALREADY;
        }
        if (guard.isResting(day, now())) {
            return FillResult.WAITING;
        }
        CollectResult result = run("AUTO", day, day);
        if (result == null) {
            return FillResult.BUSY;
        }
        if (result.getFailedDays() > 0) {
            guard.failed(day, result.isKobisDown(), now());
            return FillResult.FAILED;
        }
        return FillResult.SAVED;
    }

    /**
     * 기본 화면용 자동 보충 (S1). 마지막 날을 먼저 받고, 되면 최근 7일의 빈 날도 채운다 —
     * 화면을 며칠 안 열어도 N일차 비교와 돌파 기록에 구멍이 나지 않게.
     *
     * @param first 저장된 가장 이른 날. 이보다 앞은 받지 않는다 (E2)
     * @return 마지막 날(end)의 결과. 빈 날을 못 채워도 화면은 보여 줄 수 있다
     */
    public FillResult fillRecent(LocalDate end, LocalDate first) throws SQLException {
        FillResult result = fillDay(end);
        if (!result.isStored()) {
            return result;
        }
        Instant startedAt = now();
        LocalDate from = end.minusDays(RECENT_DAYS - 1);
        for (LocalDate day : missingDays(from.isBefore(first) ? first : from, end)) {
            FillResult filled = fillDay(day);
            // 하나라도 실패하거나 다른 수집이 시작됐으면 그만. 쉬는 날짜(WAITING)는 건너뛰기만 한다
            if (filled == FillResult.FAILED || filled == FillResult.BUSY
                    || Duration.between(startedAt, now()).compareTo(RECENT_LIMIT) > 0) {
                break;
            }
        }
        return result;
    }

    public CollectStatus getStatus() throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return boxOfficeDao.getStatus(conn);
        }
    }

    public List<CollectLog> getRecentLogs(int limit) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return logDao.findRecent(conn, limit);
        }
    }

    private CollectResult run(String trigger, LocalDate from, LocalDate to) throws SQLException {
        // false였을 때만 true로 바꾸고 들어간다 — 확인과 바꾸기가 한 번에 일어나 두 요청이 같이 통과하지 못한다
        if (!RUNNING.compareAndSet(false, true)) {
            return null;
        }
        try {
            LocalDateTime startedAt = LocalDateTime.now(SEOUL);
            CollectResult result = new CollectResult(from, to);
            collectDays(result, "ADMIN".equals(trigger));
            if (result.getSavedDays() > 0) {
                guard.succeeded();
            }
            writeLog(trigger, result, startedAt);
            return result;
        } finally {
            // 중간에 무슨 예외가 나도 반드시 풀어 준다. 빠뜨리면 서버를 다시 켤 때까지 수집이 막힌다
            RUNNING.set(false);
        }
    }

    private void collectDays(CollectResult result, boolean retryOldDetails) throws SQLException {
        Set<String> triedDetails = new HashSet<>();
        Streak dayStreak = new Streak();
        Streak detailStreak = new Streak();
        LocalDate to = result.getToDt();

        for (LocalDate day = result.getFromDt(); !day.isAfter(to); day = day.plusDays(1)) {
            if (exists(day)) {
                result.addSkipped();
                continue;
            }
            try {
                List<DailyBoxOffice> rows = KobisParser.parseDaily(client.getDailyBoxOffice(day), day);
                if (saveDay(day, rows)) {
                    result.addSaved();
                } else {
                    result.addSkipped();
                }
                dayStreak.reset();
            } catch (KobisException e) {
                result.addFailedDay(day, e.getMessage());
                if (e.getKind() != KobisException.Kind.DATA) {
                    result.setKobisDown(true);
                }
                dayStreak.fail(e.isFatal());
                if (dayStreak.mustStop()) {
                    result.setStopReason(e.isFatal() ? e.getMessage() : MAX_STREAK + "일 연속 실패");
                    result.setNotTriedDays((int) ChronoUnit.DAYS.between(day, to));
                    return;
                }
                continue;
            } catch (SQLException e) {
                LOG.log(Level.SEVERE, "[수집] " + day + " 저장 실패", e);
                result.addFailedDay(day, "DB 저장 실패 " + e.getErrorCode());
                dayStreak.fail(false);
                if (dayStreak.mustStop()) {
                    result.setStopReason(MAX_STREAK + "일 연속 실패");
                    result.setNotTriedDays((int) ChronoUnit.DAYS.between(day, to));
                    return;
                }
                continue;
            }
            collectDetails(withoutDetail(day), result, triedDetails, detailStreak);
            if (detailStreak.isFatal()) {
                result.setStopReason(detailStreak.getReason());
                result.setNotTriedDays((int) ChronoUnit.DAYS.between(day, to));
                return;
            }
        }
        if (retryOldDetails) {
            // 예전에 실패한 상세를 다시 시도 (BR-04)
            collectDetails(withoutDetail(null), result, triedDetails, detailStreak);
            if (detailStreak.isFatal()) {
                result.setStopReason(detailStreak.getReason());
            }
        }
    }

    /** 영화 상세 (FR-03). 실패하면 detail_loaded=FALSE로 남아 다음 수집 때 다시 시도된다 */
    private void collectDetails(List<String> codes, CollectResult result, Set<String> tried, Streak streak) {
        for (String code : codes) {
            if (tried.contains(code)) {
                continue;
            }
            if (streak.mustStop()) {
                // 연결이 이어서 끊기면 남은 상세는 이번에 시도하지 않는다 — 화면에 그렇게 알린다 (R5)
                if (!streak.isFatal()) {
                    result.setDetailsStopped(true);
                }
                return;
            }
            tried.add(code);
            try {
                saveDetail(KobisParser.parseMovie(client.getMovieInfo(code), code));
                result.addNewMovie();
                streak.reset();
            } catch (KobisException e) {
                LOG.warning("[수집] 영화 " + code + " 상세 실패: " + e.getMessage());
                result.addFailedDetail();
                // 내용이 이상한 것은 그 영화만의 문제라 세지 않는다. 연결 문제와 치명적 문제만 센다
                if (e.getKind() != KobisException.Kind.DATA) {
                    streak.fail(e.isFatal(), e.getMessage());
                }
            } catch (SQLException e) {
                LOG.log(Level.SEVERE, "[수집] 영화 " + code + " 상세 저장 실패", e);
                result.addFailedDetail();
            }
        }
    }

    // 아래 now·exists·missingDays·withoutDetail·saveDay·saveDetail·writeLog는 DB 없이 흐름만 확인할 때 바꿔 끼울 수 있게 protected (src/test)

    protected Instant now() {
        return Instant.now();
    }

    protected boolean exists(LocalDate day) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return boxOfficeDao.existsDate(conn, day);
        }
    }

    /** from~to 중 저장되지 않은 날, 이른 날부터 */
    protected List<LocalDate> missingDays(LocalDate from, LocalDate to) throws SQLException {
        List<LocalDate> stored;
        try (Connection conn = DBUtil.getConnection()) {
            stored = boxOfficeDao.findDays(conn, from, to);
        }
        List<LocalDate> missing = new ArrayList<>();
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            if (!stored.contains(day)) {
                missing.add(day);
            }
        }
        return missing;
    }

    protected List<String> withoutDetail(LocalDate day) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return day == null ? movieDao.findWithoutDetail(conn) : movieDao.findWithoutDetail(conn, day);
        }
    }

    /**
     * 하루 10줄을 한 트랜잭션으로 저장한다.
     *
     * @return 저장했으면 true, 그 사이 다른 쪽이 같은 날짜를 먼저 저장했으면 false (D3)
     */
    protected boolean saveDay(LocalDate day, List<DailyBoxOffice> rows) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                movieDao.insertBasic(conn, rows);
                boxOfficeDao.insertAll(conn, rows);
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                if (boxOfficeDao.existsDate(conn, day)) {
                    return false;
                }
                throw e;
            } catch (RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    protected void saveDetail(Movie movie) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                movieDao.updateDetail(conn, movie);
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    protected void writeLog(String trigger, CollectResult result, LocalDateTime startedAt) throws SQLException {
        CollectLog log = new CollectLog();
        log.setTriggerType(trigger);
        log.setFromDt(result.getFromDt());
        log.setToDt(result.getToDt());
        log.setStartedAt(startedAt);
        log.setFinishedAt(LocalDateTime.now(SEOUL));
        log.setSavedDays(result.getSavedDays());
        log.setSkippedDays(result.getSkippedDays());
        log.setFailedDays(result.getFailedDays());
        log.setNewMovies(result.getNewMovies());
        log.setMessage(result.toLogMessage());
        try (Connection conn = DBUtil.getConnection()) {
            logDao.insert(conn, log);
        }
        if (log.getMessage() != null) {
            LOG.warning("[수집] " + trigger + " " + result.getFromDt() + "~" + result.getToDt() + " " + log.getMessage());
        }
    }

    /** 연속 실패를 세는 작은 도우미 */
    private static class Streak {
        private int count;
        private boolean fatal;
        private String reason;

        void fail(boolean isFatal) {
            fail(isFatal, null);
        }

        void fail(boolean isFatal, String why) {
            count++;
            if (isFatal) {
                fatal = true;
                reason = why;
            }
        }

        void reset() {
            count = 0;
        }

        boolean mustStop() {
            return fatal || count >= MAX_STREAK;
        }

        boolean isFatal() {
            return fatal;
        }

        String getReason() {
            return reason;
        }
    }
}
