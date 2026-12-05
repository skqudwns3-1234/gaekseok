package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.service.ReportService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 내 취향 리포트 화면 : /my/report (FR-15)
// 읽기만 하므로 GET만, 주소에 회원 번호가 없어 남의 리포트는 볼 수 없음
@WebServlet("/my/report")
public class ReportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient ReportService service = new ReportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 1. 로그인한 회원의 리포트를 조회해 request 객체에 저장
            request.setAttribute("report", service.load(MyPage.memberId(request)));
        } catch (SQLException e) {
            // DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구
            log("[취향 리포트] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        // 2. report.jsp로 포워딩
        request.getRequestDispatcher("/WEB-INF/views/my/report.jsp").forward(request, response);
    }
}
