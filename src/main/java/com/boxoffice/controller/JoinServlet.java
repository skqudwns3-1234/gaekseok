package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.dto.JoinForm;
import com.boxoffice.dto.LoginMember;
import com.boxoffice.service.MemberService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 회원가입 화면 : /join (FR-10)
// 가입하면 바로 로그인한 상태로 홈 또는 보려던 화면으로 이동
@WebServlet("/join")
public class JoinServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient MemberService service = new MemberService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. 이미 로그인했으면 홈으로
        if (LoginServlet.isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        // 2. 빈 가입 폼을 담아 join.jsp로 포워딩
        show(request, response, new JoinForm());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. 이미 로그인했으면 홈으로
        if (LoginServlet.isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        // 2. 입력값 검사
        String password = request.getParameter("password");
        JoinForm form = MemberService.check(request.getParameter("loginId"), password,
                request.getParameter("password2"), request.getParameter("nickname"));
        LoginMember member = null;
        // 3. 검사를 통과하면 회원 저장 : 아이디가 이미 있으면 member는 null
        if (form.isValid()) {
            try {
                member = service.join(form, password);
            } catch (SQLException e) {
                log("[회원가입] 저장 실패: " + e.getMessage(), e);
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                request.setAttribute("dbError", true);
                show(request, response, form);
                return;
            }
            if (member == null) {
                form.setLoginIdError("이미 있는 아이디예요. 다른 아이디를 적어 주세요.");
            }
        }
        // 4. 저장하지 못했으면 입력값을 둔 채 가입 화면 다시 표시
        if (member == null) {
            // 저장한 것이 없으므로 redirect하지 않음 (EX-16)
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            show(request, response, form);
            return;
        }
        // 5. 로그인 처리 후 홈 또는 보려던 화면으로 redirect
        LoginServlet.finish(request, response, member);
    }

    // 가입 화면 표시 : 폼과 돌아갈 곳이 있는지를 담아 포워딩
    private void show(HttpServletRequest request, HttpServletResponse response, JoinForm form)
            throws ServletException, IOException {
        request.setAttribute("form", form);
        request.setAttribute("hasBack", LoginServlet.hasBack(request));
        request.getRequestDispatcher("/WEB-INF/views/member/join.jsp").forward(request, response);
    }
}
