package com.boxoffice.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.boxoffice.dao.BoxOfficeDao;
import com.boxoffice.dao.MemberDao;
import com.boxoffice.dao.MovieDao;
import com.boxoffice.dao.WatchRecordDao;
import com.boxoffice.dao.WishDao;
import com.boxoffice.dto.Movie;
import com.boxoffice.dto.MovieRow;
import com.boxoffice.dto.MovieSearch;
import com.boxoffice.dto.MyMovie;
import com.boxoffice.dto.WatchForm;
import com.boxoffice.dto.WatchPage;
import com.boxoffice.dto.WatchRecord;
import com.boxoffice.dto.WatchRow;
import com.boxoffice.util.DBUtil;

/** 관람 기록 (05_watch-wish, FR-12·18, BR-12·13·14) */
public class WatchService {

    /** 저장 결과 */
    public enum Saved { OK, OK_UNWISHED, SAME_DAY, NOT_FOUND, NO_MEMBER }

    /** 영화 고르기에 보이는 수 */
    public static final int MAX_RESULTS = 10;
    static final int MAX_REVIEW = 100;
    private static final int BEFORE_OPEN = 30;  // 시사회 (RQ18)
    private static final LocalDate NO_OPEN_FIRST = LocalDate.of(1900, 1, 1);
    private static final String RATING = "[1-4](\\.[0-9])?|5(\\.0)?";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final WatchRecordDao recordDao = new WatchRecordDao();
    private final WishDao wishDao = new WishDao();
    private final MemberDao memberDao = new MemberDao();
    private final MovieDao movieDao = new MovieDao();
    private final BoxOfficeDao boxOfficeDao = new BoxOfficeDao();

    public static LocalDate today() {
        return LocalDate.now(CollectService.SEOUL);
    }

    /** 적을 수 있는 가장 이른 관람일 — 개봉 30일 전. 개봉일이 없으면 1900년 */
    public static LocalDate earliest(LocalDate openDt) {
        return openDt == null ? NO_OPEN_FIRST : openDt.minusDays(BEFORE_OPEN);
    }

    /**
     * @param keepDay 고치는 기록의 원래 관람일 — 이 날은 범위를 보지 않는다 (X7). 새로 쓸 때는 null
     */
    public static WatchForm check(String day, String rating, String review, LocalDate openDt, LocalDate keepDay) {
        return check(day, rating, review, openDt, keepDay, today());
    }

    /** 입력 검사 (EX-18). today를 받아 시험에서 날짜를 바꿔 볼 수 있다 */
    static WatchForm check(String day, String rating, String review, LocalDate openDt, LocalDate keepDay, LocalDate today) {
        WatchForm form = new WatchForm();
        form.setDay(strip(day));
        form.setRating(strip(rating));
        form.setReview(review == null ? "" : review);
        checkDay(form, openDt, keepDay, today);
        checkRating(form);
        checkReview(form);
        return form;
    }

    private static String strip(String value) {
        return value == null ? "" : value.strip();
    }

    private static void checkDay(WatchForm form, LocalDate openDt, LocalDate keepDay, LocalDate today) {
        if (form.getDay().isEmpty()) {
            form.setDayError("관람일을 골라 주세요.");
            return;
        }
        LocalDate day;
        try {
            day = form.getDay().matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") ? LocalDate.parse(form.getDay()) : null;
        } catch (DateTimeParseException e) {
            day = null;  // 2026-02-30처럼 없는 날짜
        }
        if (day == null) {
            form.setDayError("날짜가 아니에요.");
        } else if (day.equals(keepDay)) {
            form.setDayValue(day);
        } else if (day.isAfter(today)) {
            form.setDayError("오늘(" + DAY.format(today) + ")까지 적을 수 있어요.");
        } else if (day.isBefore(earliest(openDt))) {
            form.setDayError(openDt == null ? DAY.format(NO_OPEN_FIRST) + "부터 적을 수 있어요."
                    : "개봉 " + BEFORE_OPEN + "일 전(" + DAY.format(earliest(openDt)) + ")부터 적을 수 있어요.");
        } else {
            form.setDayValue(day);
        }
    }

    /** DB는 3.25를 오류 없이 3.3으로 바꿔 저장하므로 글자 모양으로 먼저 막는다 (D4) */
    private static void checkRating(WatchForm form) {
        if (form.getRating().isEmpty()) {
            form.setRatingError("평점을 적어 주세요.");
        } else if (!form.getRating().matches(RATING)) {
            form.setRatingError("평점은 1.0~5.0, 소수 첫째 자리까지예요.");
        } else {
            form.setRatingValue(new BigDecimal(form.getRating()).setScale(1));
        }
    }

    /** 한 줄이므로 줄바꿈·제어 글자는 빈칸으로. 글자 방향을 뒤집는 글자는 뺀다. 안 보이는 글자뿐이면 없는 것으로 */
    private static void checkReview(WatchForm form) {
        String review = Normalizer.normalize(form.getReview(), Normalizer.Form.NFC)
                .replaceAll("[\\u202A-\\u202E\\u2066-\\u2069]", "")
                .replaceAll("[\\p{Cc}\\p{Zl}\\p{Zp}]+", " ").strip();
        if (review.isEmpty() || review.matches("[\\p{Z}\\p{Cf}]+")) {
            return;
        }
        // 이모지는 글자 두 개로 이루어져 있어 코드 포인트로 센다 (DB의 VARCHAR(100)과 같음)
        int length = review.codePointCount(0, review.length());
        if (length > MAX_REVIEW) {
            form.setReviewError("한줄평은 " + MAX_REVIEW + "자까지예요. 지금 " + length + "자예요.");
        } else {
            form.setReviewValue(review);
        }
    }

    /** 새 기록 저장 + 그 영화의 찜 지우기 — 함께 성공하거나 함께 실패 (BR-13) */
    public Saved add(int memberId, String movieCd, WatchForm form) throws SQLException {
        WatchRecord r = toRecord(memberId, form);
        r.setMovieCd(movieCd);
        return inTransaction(conn -> {
            if (!memberDao.lock(conn, memberId)) {
                return Saved.NO_MEMBER;
            }
            if (recordDao.existsSameDay(conn, memberId, movieCd, r.getWatchedOn(), 0)) {
                return Saved.SAME_DAY;
            }
            recordDao.insert(conn, r);
            return wishDao.delete(conn, memberId, movieCd) > 0 ? Saved.OK_UNWISHED : Saved.OK;
        });
    }

    /** 관람일·평점·한줄평만 고친다. 영화는 DB에 있는 것을 쓴다 (BR-12) */
    public Saved update(int memberId, int recordId, WatchForm form) throws SQLException {
        WatchRecord r = toRecord(memberId, form);
        r.setRecordId(recordId);
        return inTransaction(conn -> {
            if (!memberDao.lock(conn, memberId)) {
                return Saved.NO_MEMBER;
            }
            WatchRecord now = recordDao.findMine(conn, memberId, recordId);
            if (now == null) {
                return Saved.NOT_FOUND;
            }
            if (recordDao.existsSameDay(conn, memberId, now.getMovieCd(), r.getWatchedOn(), recordId)) {
                return Saved.SAME_DAY;
            }
            return recordDao.update(conn, r) > 0 ? Saved.OK : Saved.NOT_FOUND;
        });
    }

    private static WatchRecord toRecord(int memberId, WatchForm form) {
        if (!form.isValid()) {
            throw new IllegalArgumentException("검사를 통과하지 않은 관람 기록");
        }
        WatchRecord r = new WatchRecord();
        r.setMemberId(memberId);
        r.setWatchedOn(form.getDayValue());
        r.setRating(form.getRatingValue());
        r.setReview(form.getReviewValue());
        return r;
    }

    /** 트랜잭션 하나에서 할 일 */
    private interface Work {
        Saved run(Connection conn) throws SQLException;
    }

    /** OK가 아니거나 오류가 나면 아무것도 남기지 않는다 */
    private static Saved inTransaction(Work work) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Saved saved = work.run(conn);
                if (saved == Saved.OK || saved == Saved.OK_UNWISHED) {
                    conn.commit();
                } else {
                    conn.rollback();
                }
                return saved;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /** 지웠으면 true. 없거나 남의 것이면 false (EX-15) */
    public boolean delete(int memberId, int recordId) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return recordDao.delete(conn, memberId, recordId) > 0;
        }
    }

    /** 없거나 남의 것이면 null (EX-15) */
    public WatchRecord find(int memberId, int recordId) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return recordDao.findMine(conn, memberId, recordId);
        }
    }

    /** 기록할 영화. 모양이 다르거나 수집된 영화가 아니면 null (RQ10) */
    public Movie findMovie(String code) throws SQLException {
        if (!isCode(code)) {
            return null;
        }
        try (Connection conn = DBUtil.getConnection()) {
            return movieDao.findByCode(conn, code);
        }
    }

    public static boolean isCode(String code) {
        return code != null && code.matches("[0-9]{8}");
    }

    /** 영화 고르기. 찾은 수를 돌려주고 앞의 10편을 rows에 담는다. 검색어가 비었으면 -1 */
    public int search(MovieSearch search, List<MovieRow> rows) throws SQLException {
        if (search.getCompactQ().isEmpty()) {
            return -1;
        }
        try (Connection conn = DBUtil.getConnection()) {
            rows.addAll(movieDao.search(conn, search, MAX_RESULTS, 0));
            return movieDao.count(conn, search);
        }
    }

    /** 내 기록 목록. 쪽이 범위를 넘으면 마지막 쪽 */
    public WatchPage list(int memberId, int page) throws SQLException {
        WatchPage result = new WatchPage();
        try (Connection conn = DBUtil.getConnection()) {
            recordDao.count(conn, memberId, result);
            result.setPage(Math.min(page, result.getLastPage()));
            result.setRows(recordDao.findAll(conn, memberId, WatchPage.PAGE_SIZE, (result.getPage() - 1) * WatchPage.PAGE_SIZE));
            for (WatchRow row : result.getRows()) {
                row.setReleaseText(needsTopDays(row.getOpenDt(), row.getWatchedOn(), row.getRank())
                        ? longRunText(conn, row) : shortText(row.getOpenDt(), row.getWatchedOn()));
            }
        }
        return result;
    }

    /** 개봉 1년 뒤(재개봉일 수 있음)나 개봉일 없는 영화는 그날 10위 안일 때만 일차를 안다 (FR-18) */
    static boolean needsTopDays(LocalDate openDt, LocalDate day, Integer rank) {
        return rank != null && (openDt == null || day.isAfter(openDt.plusYears(1)));
    }

    /** 개봉일만으로 알 수 있는 글자. 알 수 없으면 null */
    static String shortText(LocalDate openDt, LocalDate day) {
        if (openDt == null || day.isAfter(openDt.plusYears(1))) {
            return null;
        }
        return day.isBefore(openDt) ? "개봉 전 상영" : "개봉 " + (ChronoUnit.DAYS.between(openDt, day) + 1) + "일차";
    }

    /** 날짜별·상세와 같은 계산 (ReleaseDay) */
    private String longRunText(Connection conn, WatchRow row) throws SQLException {
        List<LocalDate> topDays = boxOfficeDao.findTopDays(conn, row.getMovieCd(), row.getWatchedOn());
        LocalDate base = topDays.get(0);
        if (ReleaseDay.isReissue(row.getOpenDt(), base)) {
            Set<LocalDate> stored = new HashSet<>(boxOfficeDao.findDays(conn, base, row.getWatchedOn()));
            base = ReleaseDay.reissueStart(topDays, stored);
        }
        return ReleaseDay.of(row.getOpenDt(), base, row.getWatchedOn()).getHeroText();
    }

    /** 영화 상세에 보일 내 상태 (Y10) */
    public MyMovie mine(int memberId, String movieCd) throws SQLException {
        MyMovie my = new MyMovie();
        try (Connection conn = DBUtil.getConnection()) {
            my.setWished(wishDao.exists(conn, memberId, movieCd));
            recordDao.fillMine(conn, memberId, movieCd, my);
        }
        return my;
    }
}
