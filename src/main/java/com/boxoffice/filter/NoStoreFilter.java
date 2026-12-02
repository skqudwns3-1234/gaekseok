package com.boxoffice.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 브라우저가 화면을 보관하지 않게 한다 (04 전체 점검 W1).
 * 머리 메뉴에 로그인 상태가 있어, 보관하면 로그아웃한 뒤 뒤로 가기에서 "○○ 님"이 그대로 보인다.
 * CSS·JS·그림은 로그인과 상관없으므로 계속 보관하게 둔다.
 */
@WebFilter("/*")
public class NoStoreFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!((HttpServletRequest) request).getServletPath().startsWith("/assets/")) {
            ((HttpServletResponse) response).setHeader("Cache-Control", "no-store");
        }
        chain.doFilter(request, response);
    }
}
