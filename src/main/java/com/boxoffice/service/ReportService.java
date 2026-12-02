package com.boxoffice.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import com.boxoffice.dao.BoxOfficeDao;
import com.boxoffice.dao.ReportDao;
import com.boxoffice.dto.ReportPage;
import com.boxoffice.util.DBUtil;

/** 내 취향 리포트 (08_report, FR-15). 저장된 자료만 읽고 계산은 ReportRule에 맡긴다 */
public class ReportService {

    private final ReportDao reportDao = new ReportDao();
    private final BoxOfficeDao boxOfficeDao = new BoxOfficeDao();

    public ReportPage load(int memberId) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            Object[] summary = reportDao.findSummary(conn, memberId);
            Map<String, BigDecimal> ratings = reportDao.findLastRatings(conn, memberId);
            LocalDate first = (LocalDate) summary[1];
            LocalDate last = (LocalDate) summary[2];
            if (ratings.size() < ReportPage.MIN_MOVIES) {
                // 5편 미만이면 나머지는 읽지 않는다 (EX-20)
                return ReportRule.build((Integer) summary[0], first, last, ratings, null, null, null, null, null);
            }
            Object[] period = ReportRule.publicPeriod(first, last, boxOfficeDao.findFirstDay(conn), boxOfficeDao.findLastDay(conn));
            Map<String, Double> audience = period == null ? new HashMap<>()
                    : reportDao.findPublicGenres(conn, (LocalDate) period[0], (LocalDate) period[1]);
            return ReportRule.build((Integer) summary[0], first, last, ratings, reportDao.findGenres(conn, memberId),
                    reportDao.findNations(conn, memberId), reportDao.findDirectors(conn, memberId), audience, period);
        }
    }
}
