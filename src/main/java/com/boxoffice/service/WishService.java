package com.boxoffice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.boxoffice.dao.MemberDao;
import com.boxoffice.dao.MovieDao;
import com.boxoffice.dao.WishDao;
import com.boxoffice.dto.EndingAlerts;
import com.boxoffice.dto.Movie;
import com.boxoffice.dto.WishRow;
import com.boxoffice.service.EndingRule.Level;
import com.boxoffice.util.DBUtil;

/** 보고 싶은 영화 (05_watch-wish, FR-13). 켜기와 끄기를 따로 받아 두 번 눌러도 뒤집히지 않는다 (Y1) */
public class WishService {

    public enum Result { OK, NO_MOVIE, NO_MEMBER }

    private final WishDao wishDao = new WishDao();
    private final MovieDao movieDao = new MovieDao();
    private final MemberDao memberDao = new MemberDao();

    /** 이미 담은 영화면 담긴 그대로 (EX-19) */
    public Result add(int memberId, String code) throws SQLException {
        return change(memberId, code, true);
    }

    /** 담지 않은 영화면 그대로 */
    public Result remove(int memberId, String code) throws SQLException {
        return change(memberId, code, false);
    }

    /** 회원 줄을 잠가 켜기·끄기·기록 저장이 동시에 와도 하나씩 처리한다 — 잠그지 않으면 서로 기다리다 오류가 난다(교착) */
    private Result change(int memberId, String code, boolean wish) throws SQLException {
        if (!WatchService.isCode(code)) {
            return Result.NO_MOVIE;
        }
        try (Connection conn = DBUtil.getConnection()) {
            if (movieDao.findByCode(conn, code) == null) {
                return Result.NO_MOVIE;
            }
            conn.setAutoCommit(false);
            try {
                if (!memberDao.lock(conn, memberId)) {
                    conn.rollback();
                    return Result.NO_MEMBER;  // 로그인한 뒤 회원이 지워짐
                }
                if (!wish) {
                    wishDao.delete(conn, memberId, code);
                } else if (!wishDao.exists(conn, memberId, code)) {
                    wishDao.insert(conn, memberId, code);
                }
                conn.commit();
                return Result.OK;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /** 안내에 쓸 영화 제목. add·remove가 OK를 돌려준 코드만 받는다 */
    public String title(String code) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            Movie movie = movieDao.findByCode(conn, code);
            return movie == null ? "" : movie.getMovieNm();
        }
    }

    /** 찜 목록 — 영화마다 종료 임박 단계와 이유가 붙어 있다 (07) */
    public List<WishRow> list(int memberId) throws SQLException {
        List<WishRow> rows;
        try (Connection conn = DBUtil.getConnection()) {
            rows = wishDao.findAll(conn, memberId);
        }
        for (WishRow row : rows) {
            EndingRule.apply(row, row.getBasis());
        }
        warningsFirst(rows);
        return rows;
    }

    /** 종료 임박 → 내려갔을 수 있어요 → 나머지. 같은 단계 안에서는 담은 순 그대로 (07 Q1) — sort는 같은 값의 순서를 바꾸지 않는다 */
    static void warningsFirst(List<WishRow> rows) {
        rows.sort(Comparator.comparingInt(row -> row.getLevel() == Level.SOON ? 0 : row.getLevel() == Level.GONE ? 1 : 2));
    }

    /** 홈 카드 — 종료 임박이 없으면 null (카드를 숨김, AC-05-2) */
    public EndingAlerts alerts(int memberId) throws SQLException {
        return alerts(list(memberId), WatchService.today());
    }

    /** 홈 카드. 이미 읽은 찜 목록에서 만든다 — HomeServlet은 찜이 0편인지도 같이 본다 (07 Q2) */
    public static EndingAlerts alerts(List<WishRow> rows, LocalDate today) {
        List<WishRow> soon = new ArrayList<>();
        for (WishRow row : rows) {
            if (row.getLevel() == Level.SOON) {
                soon.add(row);
            }
        }
        if (soon.isEmpty()) {
            return null;
        }
        soon.sort(EndingRule.URGENT);
        EndingAlerts alerts = new EndingAlerts();
        alerts.setTotal(soon.size());
        alerts.setItems(new ArrayList<>(soon.subList(0, Math.min(EndingAlerts.MAX, soon.size()))));
        alerts.setBasisText(EndingRule.basisText(soon.get(0).getBasis()));
        alerts.setStaleText(EndingRule.staleText(soon.get(0).getBasis(), today));
        return alerts;
    }
}
