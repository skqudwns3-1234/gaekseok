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

// 로그인 화면 : /login (FR-11)
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient MemberService service = new MemberService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. 이미 로그인했으면 홈으로
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        // 2. 로그인 화면 표시
        show(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. 이미 로그인했으면 홈으로
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        LoginMember member;
        // 2. 아이디·비밀번호 확인 : 틀리면 member는 null
        try {
            member = service.login(request.getParameter("loginId"), request.getParameter("password"));
        } catch (SQLException e) {
            log("[로그인] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
            show(request, response);
            return;
        }
        // 3. 틀렸으면 로그인 화면 다시 표시
        if (member == null) {
            // 아이디와 비밀번호 중 어느 쪽이 틀렸는지 알리지 않음 (EX-17)
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("loginError", true);
            show(request, response);
            return;
        }
        // 4. 로그인 처리 후 보려던 화면으로 redirect
        finish(request, response, member);
    }

    // 로그인 화면 표시 : 적었던 아이디는 다시 채움 (100자를 넘으면 비움)
    private void show(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setAttribute("hasBack", hasBack(request));
        String loginId = request.getParameter("loginId");
        request.setAttribute("loginId", loginId == null || loginId.length() > 100 ? "" : loginId.strip());
        request.getRequestDispatcher("/WEB-INF/views/member/login.jsp").forward(request, response);
    }

    // 로그인 상태 확인 : 가입 화면도 같이 사용
    static boolean isLoggedIn(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(LoginMember.SESSION_KEY) != null;
    }

    // 로그인 뒤 돌아갈 주소가 있는지 확인 : 가입 화면(JoinServlet)도 같이 사용
    // 메뉴에서 직접 연 화면(need 표시 없는 GET)이면 예전에 적어 둔 주소 삭제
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

    // 로그인 처리 : 가입(JoinServlet)도 같이 사용
    static void finish(HttpServletRequest request, HttpServletResponse response, LoginMember member) throws IOException {
        HttpSession session = request.getSession();
        String back = (String) session.getAttribute(LoginFilter.BACK_KEY);
        session.removeAttribute(LoginFilter.BACK_KEY);
        // 세션 번호 바꾸기 : 로그인 전의 세션 번호를 남이 알고 있어도 사용할 수 없도록
        request.changeSessionId();
        session.setAttribute(LoginMember.SESSION_KEY, member);
        response.sendRedirect(back == null ? request.getContextPath() + "/" : back);
    }
}
