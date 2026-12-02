package com.boxoffice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.boxoffice.dao.MemberDao;
import com.boxoffice.dao.MovieDao;
import com.boxoffice.dao.WishDao;
import com.boxoffice.dto.Movie;
import com.boxoffice.dto.WishRow;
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

    public List<WishRow> list(int memberId) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return wishDao.findAll(conn, memberId);
        }
    }
}
