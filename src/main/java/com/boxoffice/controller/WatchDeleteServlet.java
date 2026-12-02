package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.dto.WatchRecord;
import com.boxoffice.service.WatchService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 관람 기록 지우기 (05_watch-wish, FR-12). GET은 확인 화면만, 지우는 것은 POST (Y7) */
@WebServlet("/my/watched/delete")
public class WatchDeleteServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient WatchService service = new WatchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            WatchRecord record = service.find(MyPage.memberId(request), MyPage.id(request.getParameter("id")));
            if (record == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // EX-15
                return;
            }
            request.setAttribute("record", record);
            request.setAttribute("dayText", record.getWatchedOn().toString().replace('-', '.'));
            request.setAttribute("yearText", record.getOpenDt() == null ? "미상" : String.valueOf(record.getOpenDt().getYear()));
            show(request, response);
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            if (!service.delete(MyPage.memberId(request), MyPage.id(request.getParameter("id")))) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // EX-15
                return;
            }
            MyPage.flash(request, "지웠어요.");
            response.sendRedirect(MyPage.listUrl(request));
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    private void dbError(HttpServletRequest request, HttpServletResponse response, SQLException e)
            throws ServletException, IOException {
        log("[관람 기록] 지우기 실패: " + e.getMessage(), e);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        request.setAttribute("dbError", true);
        show(request, response);
    }

    private void show(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        MyPage.keepListPage(request);
        request.getRequestDispatcher("/WEB-INF/views/my/watch-delete.jsp").forward(request, response);
    }
}
