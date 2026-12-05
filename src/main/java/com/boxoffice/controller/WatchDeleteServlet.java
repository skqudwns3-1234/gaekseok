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

// 관람 기록 삭제 : /my/watched/delete?id= (FR-12)
// GET은 확인 화면만, 실제 삭제는 POST
@WebServlet("/my/watched/delete")
public class WatchDeleteServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient WatchService service = new WatchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 1. 내 기록 한 건 조회
            WatchRecord record = service.find(MyPage.memberId(request), MyPage.id(request.getParameter("id")));
            if (record == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // 없거나 남의 기록 : 404 (EX-15)
                return;
            }
            // 2. 확인 화면에 보일 값을 request 객체에 저장
            request.setAttribute("record", record);
            request.setAttribute("dayText", record.getWatchedOn().toString().replace('-', '.'));
            request.setAttribute("yearText", record.getOpenDt() == null ? "미상" : String.valueOf(record.getOpenDt().getYear()));
            // 3. watch-delete.jsp로 포워딩
            show(request, response);
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 1. 내 기록 삭제
            if (!service.delete(MyPage.memberId(request), MyPage.id(request.getParameter("id")))) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // 없거나 남의 기록 : 404 (EX-15)
                return;
            }
            // 2. 안내를 담고 보던 목록 쪽으로 redirect
            MyPage.flash(request, "지웠어요.");
            response.sendRedirect(MyPage.listUrl(request));
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    // DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구
    private void dbError(HttpServletRequest request, HttpServletResponse response, SQLException e)
            throws ServletException, IOException {
        log("[관람 기록] 지우기 실패: " + e.getMessage(), e);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        request.setAttribute("dbError", true);
        show(request, response);
    }

    // 확인 화면 표시 : 돌아갈 목록 쪽도 같이 담음
    private void show(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        MyPage.keepListPage(request);
        request.getRequestDispatcher("/WEB-INF/views/my/watch-delete.jsp").forward(request, response);
    }
}
