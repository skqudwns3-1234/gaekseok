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

// 보고 싶은 영화 화면 : /my/wish (FR-13)
// GET은 목록, POST는 담기(add)·빼기(remove)
@WebServlet("/my/wish")
public class WishServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient WishService service = new WishService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 1. 내 찜 목록 조회
            List<WishRow> wishes = service.list(MyPage.memberId(request));
            // 2. 목록과 기준일 안내를 request 객체에 저장
            request.setAttribute("wishes", wishes);
            if (!wishes.isEmpty()) {
                request.setAttribute("wishBasis", EndingRule.basisText(wishes.get(0).getBasis()));
                request.setAttribute("wishStale", EndingRule.staleText(wishes.get(0).getBasis(), WatchService.today()));
            }
            // 3. 세션에 담아 둔 안내를 꺼내고 wish.jsp로 포워딩
            MyPage.takeFlash(request);
            show(request, response);
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. action이 add·remove가 아니면 400
        String action = request.getParameter("action");
        String code = request.getParameter("code");
        if (!"add".equals(action) && !"remove".equals(action)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            // 2. 담기 또는 빼기
            int memberId = MyPage.memberId(request);
            Result result = "add".equals(action) ? service.add(memberId, code) : service.remove(memberId, code);
            // 3. 결과에 따라 이동 : 목록에서 했으면 목록으로, 상세에서 했으면 상세로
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

    // DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구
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
