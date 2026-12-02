package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.dto.LoginMember;
import com.boxoffice.filter.LoginFilter;
import com.boxoffice.service.MemberService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** 로그인 (04_member, FR-11) */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient MemberService service = new MemberService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        show(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        LoginMember member;
        try {
            member = service.login(request.getParameter("loginId"), request.getParameter("password"));
        } catch (SQLException e) {
            log("[로그인] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
            show(request, response);
            return;
        }
        if (member == null) {
            // 어느 쪽이 틀렸는지 알리지 않는다 (EX-17)
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("loginError", true);
            show(request, response);
            return;
        }
        finish(request, response, member);
    }

    private void show(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setAttribute("hasBack", hasBack(request));
        String loginId = request.getParameter("loginId");
        request.setAttribute("loginId", loginId == null || loginId.length() > 100 ? "" : loginId.strip());
        request.getRequestDispatcher("/WEB-INF/views/member/login.jsp").forward(request, response);
    }

    static boolean isLoggedIn(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(LoginMember.SESSION_KEY) != null;
    }

    /**
     * 로그인 뒤 돌아갈 주소가 있는지 — 가입 화면(JoinServlet)도 같이 쓴다.
     * 메뉴에서 직접 연 화면(need 표시 없는 GET)이면 예전에 적어 둔 주소를 지운다 (W2).
     */
    static boolean hasBack(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        if ("GET".equals(request.getMethod()) && request.getParameter(LoginFilter.NEED_PARAM) == null) {
            session.removeAttribute(LoginFilter.BACK_KEY);
        }
        return session.getAttribute(LoginFilter.BACK_KEY) != null;
    }

    /** 로그인 처리 — 가입(JoinServlet)도 같이 쓴다 */
    static void finish(HttpServletRequest request, HttpServletResponse response, LoginMember member) throws IOException {
        HttpSession session = request.getSession();
        String back = (String) session.getAttribute(LoginFilter.BACK_KEY);
        session.removeAttribute(LoginFilter.BACK_KEY);
        // 로그인 전의 세션 번호를 남이 알고 있어도 쓸 수 없게 새 번호로 바꾼다 (L4)
        request.changeSessionId();
        session.setAttribute(LoginMember.SESSION_KEY, member);
        response.sendRedirect(back == null ? request.getContextPath() + "/" : back);
    }
}
