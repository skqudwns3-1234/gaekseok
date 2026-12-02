package com.boxoffice.filter;

import java.io.IOException;

import com.boxoffice.dto.LoginMember;
import com.boxoffice.service.WatchService;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 회원 화면(/my)과 관리자 화면(/admin)을 요청마다 확인한다 (04_member, L1, NFR-05).
 * 서블릿마다 확인하면 하나만 빠뜨려도 뚫리므로 한 곳에서 막는다.
 */
@WebFilter({"/my/*", "/admin/*"})
public class LoginFilter implements Filter {

    /** 로그인 뒤 돌아갈 주소를 적어 두는 세션 속성 (L3) */
    public static final String BACK_KEY = "backTo";
    /** 이 필터가 보낸 로그인 화면이라는 표시. 주소가 아니라 표시뿐이라 남이 붙여도 다른 곳으로 보낼 수 없다 (W2) */
    public static final String NEED_PARAM = "need";
    private static final int MAX_BACK = 500;

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        // 로그아웃한 뒤 뒤로 가기로 보이지 않게 (B16). NoStoreFilter도 하지만 회원 화면은 이 필터만으로도 지켜지게 둔다
        response.setHeader("Cache-Control", "no-store");

        HttpSession session = request.getSession(false);
        LoginMember member = session == null ? null : (LoginMember) session.getAttribute(LoginMember.SESSION_KEY);
        if (member == null) {
            rememberBack(request);
            response.sendRedirect(request.getContextPath() + "/login?" + NEED_PARAM + "=1");
            return;
        }
        if (request.getServletPath().startsWith("/admin") && !member.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);  // EX-14
            return;
        }
        // 회원 서블릿은 이 값을 쓴다 — 처리하는 사이 다른 탭에서 로그아웃해도 사라지지 않는다 (05)
        request.setAttribute(LoginMember.SESSION_KEY, member);
        chain.doFilter(request, response);
    }

    /** 상세를 보는 사이 로그인이 끝난 채 "보고 싶어요"를 눌렀으면 그 영화로 돌아오게 한다 (05 Y2) */
    private static void rememberMovie(HttpServletRequest request, HttpSession session) {
        String code = request.getParameter("code");
        if ("/my/wish".equals(request.getServletPath()) && WatchService.isCode(code)) {
            session.setAttribute(BACK_KEY, request.getContextPath() + "/my/movie?code=" + code);
        }
    }

    /** 보려던 주소를 적는다. POST는 다시 보낼 수 없으므로 적지 않고, 우리 앱의 주소일 때만 적는다 */
    private static void rememberBack(HttpServletRequest request) {
        HttpSession session = request.getSession();
        session.removeAttribute(BACK_KEY);
        if (!"GET".equals(request.getMethod())) {
            rememberMovie(request, session);
            return;
        }
        String query = request.getQueryString();
        String back = request.getRequestURI() + (query == null ? "" : "?" + query);
        // "//gaekseok/…"처럼 빗금 두 개로 시작하면 브라우저가 다른 서버로 간다
        if (back.length() <= MAX_BACK && back.startsWith(request.getContextPath() + "/")) {
            session.setAttribute(BACK_KEY, back);
        }
    }
}
