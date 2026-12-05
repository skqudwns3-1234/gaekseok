package com.boxoffice.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletResponse;

// 모든 요청·응답을 UTF-8로 맞추는 필터
// 요청이 Servlet·JSP에 닿기 전에 먼저 지나감 : 서블릿마다 setCharacterEncoding을 적지 않아도 됨
// 서버(Tomcat) 설정이 달라도 폼으로 보낸 한글이 깨지지 않음
// 응답 형식(contentType)은 건드리지 않음 : 바꾸면 CSS·JS 파일도 HTML로 보내져 깨짐
@WebFilter("/*")
public class EncodingFilter implements Filter {

    private static final String ENCODING = "UTF-8";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // 한글 데이터 처리 : 값을 처음 꺼내기(getParameter) 전에 정해야 효과가 있어 맨 앞 필터에서 처리
        request.setCharacterEncoding(ENCODING);
        response.setCharacterEncoding(ENCODING);

        // 깨진 주소 글자(?q=%zz) 미리 확인 : 값을 처음 꺼내는 곳에서 예외가 나고, JSP 안에서 나면 500이 됨
        // 그래서 여기서 먼저 꺼내 보고, 깨졌으면 보낸 쪽 잘못(400)으로 끝냄
        try {
            request.getParameterMap();
        } catch (IllegalStateException e) {
            ((HttpServletResponse) response).sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        // 다음 단계(다른 필터 → Servlet·JSP)로 넘기기 : 빠뜨리면 모든 화면이 빈 화면이 됨
        chain.doFilter(request, response);
    }
}
