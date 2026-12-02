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

/** 회원가입 (04_member, FR-10) — 가입하면 바로 로그인한 상태로 홈 또는 보려던 화면으로 간다 (L10) */
@WebServlet("/join")
public class JoinServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient MemberService service = new MemberService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (LoginServlet.isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        show(request, response, new JoinForm());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (LoginServlet.isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        String password = request.getParameter("password");
        JoinForm form = MemberService.check(request.getParameter("loginId"), password,
                request.getParameter("password2"), request.getParameter("nickname"));
        LoginMember member = null;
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
        if (member == null) {
            // 저장한 것이 없으므로 redirect하지 않고 입력값을 둔 채 다시 보여 준다 (EX-16)
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            show(request, response, form);
            return;
        }
        LoginServlet.finish(request, response, member);
    }

    private void show(HttpServletRequest request, HttpServletResponse response, JoinForm form)
            throws ServletException, IOException {
        request.setAttribute("form", form);
        request.setAttribute("hasBack", LoginServlet.hasBack(request));
        request.getRequestDispatcher("/WEB-INF/views/member/join.jsp").forward(request, response);
    }
}
