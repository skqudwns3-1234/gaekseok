package com.boxoffice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.boxoffice.dao.ReportDao;
import com.boxoffice.dao.StatsDao;
import com.boxoffice.dto.MonthRow;
import com.boxoffice.dto.StatsPage;
import com.boxoffice.util.DBUtil;

/** 통계 (09_stats, FR-16). 저장된 자료만 읽고 계산은 StatsRule에 맡긴다 */
public class StatsService {

    private final StatsDao statsDao = new StatsDao();
    private final ReportDao reportDao = new ReportDao();

    public StatsPage load(String monthParam) throws SQLException {
        StatsPage page = new StatsPage();
        try (Connection conn = DBUtil.getConnection()) {
            List<MonthRow> months = statsDao.findMonths(conn);
            if (months.isEmpty()) {
                return page;  // 자료 0일 (G1)
            }
            months = StatsRule.fill(months);
            StatsRule.widths(months);
            page.setMonths(months);
            page.setStoredFirst(months.get(0).getFirstDay());
            page.setStoredLast(months.get(months.size() - 1).getLastDay());
            YearMonth month = StatsRule.pickMonth(monthParam, months, page);
            page.setMonth(month);
            LocalDate[] period = StatsRule.period(month, page.getStoredFirst(), page.getStoredLast());
            page.setGenres(StatsRule.genres(reportDao.findPublicGenres(conn, period[0], period[1])));
            page.setLongRuns(statsDao.findLongRuns(conn, period[0], period[1], StatsRule.LONG_RUNS));
            StatsRule.marks(page.getLongRuns(), page.getStoredFirst());
        }
        return page;
    }
}
