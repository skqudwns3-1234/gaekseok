package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.boxoffice.dto.WishRow;
import com.boxoffice.service.EndingRule;
import com.boxoffice.service.WatchService;
import com.boxoffice.service.WishService;
import com.boxoffice.service.WishService.Result;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 보고 싶은 영화 (05_watch-wish, FR-13). GET은 목록, POST는 담기(add)·빼기(remove) */
@WebServlet("/my/wish")
public class WishServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient WishService service = new WishService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            List<WishRow> wishes = service.list(MyPage.memberId(request));
            request.setAttribute("wishes", wishes);
            if (!wishes.isEmpty()) {
                request.setAttribute("wishBasis", EndingRule.basisText(wishes.get(0).getBasis()));
                request.setAttribute("wishStale", EndingRule.staleText(wishes.get(0).getBasis(), WatchService.today()));
            }
            MyPage.takeFlash(request);
            show(request, response);
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String code = request.getParameter("code");
        if (!"add".equals(action) && !"remove".equals(action)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            int memberId = MyPage.memberId(request);
            Result result = "add".equals(action) ? service.add(memberId, code) : service.remove(memberId, code);
            if (result == Result.NO_MOVIE) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else if (result == Result.NO_MEMBER) {
                MyPage.logout(request, response);
            } else if ("list".equals(request.getParameter("from"))) {
                if ("add".equals(action)) {
                    MyPage.flash(request, "다시 담았어요.");
                } else {
                    MyPage.flash(request, "보고 싶은 영화에서 뺐어요: " + service.title(code), code);
                }
                response.sendRedirect(request.getContextPath() + "/my/wish");
            } else {
                response.sendRedirect(request.getContextPath() + "/movies/detail?code=" + code);  // 숫자 8자리로 확인된 값
            }
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    private void dbError(HttpServletRequest request, HttpServletResponse response, SQLException e)
            throws ServletException, IOException {
        log("[보고 싶은 영화] 실패: " + e.getMessage(), e);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        request.setAttribute("dbError", true);
        show(request, response);
    }

    private void show(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/my/wish.jsp").forward(request, response);
    }
}
