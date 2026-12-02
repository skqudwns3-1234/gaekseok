package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.Movie;
import com.boxoffice.dto.MovieRow;
import com.boxoffice.dto.MovieSearch;
import com.boxoffice.dto.WatchForm;
import com.boxoffice.dto.WatchRecord;
import com.boxoffice.service.WatchService;
import com.boxoffice.service.WatchService.Saved;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 관람 기록 쓰기·고치기 (05_watch-wish, FR-12). 주소에 따라 하는 일이 다르다.
 * id가 있으면 내 기록 고치기, code가 있으면 그 영화로 새로 쓰기, 둘 다 없으면 영화 고르기(find로 찾기 — q면 머리 검색칸에도 보인다)
 */
@WebServlet("/my/watched/edit")
public class WatchEditServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient WatchService service = new WatchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            if (isPicking(request)) {
                pick(request);
                show(request, response);
                return;
            }
            WatchRecord record = target(request);
            if (record == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // EX-15
                return;
            }
            WatchForm form = new WatchForm();
            if (record.getRecordId() > 0) {
                form.setDay(record.getWatchedOn().toString());
                form.setRating(record.getRating().toString());
                form.setReview(record.getReview() == null ? "" : record.getReview());
            } else {
                form.setDay(WatchService.today().toString());
            }
            request.setAttribute("form", form);
            show(request, response);
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (isPicking(request)) {
            response.sendRedirect(request.getContextPath() + "/my/watched/edit");
            return;
        }
        try {
            WatchRecord record = target(request);
            if (record == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // EX-15
                return;
            }
            // 고칠 때는 원래 관람일을 그대로 받아 준다 — 그 뒤 개봉일이 생겨 범위를 벗어났어도 (X7)
            WatchForm form = WatchService.check(request.getParameter("day"), request.getParameter("rating"),
                    request.getParameter("review"), record.getOpenDt(), record.getWatchedOn());
            request.setAttribute("form", form);
            Saved saved = form.isValid() ? save(request, record, form) : null;
            if (saved == Saved.OK || saved == Saved.OK_UNWISHED) {
                MyPage.flash(request, (record.getRecordId() > 0 ? "고쳤어요." : "저장했어요.")
                        + (saved == Saved.OK_UNWISHED ? " 보고 싶은 영화에서 뺐어요." : ""));
                response.sendRedirect(MyPage.listUrl(request));
            } else if (saved == Saved.NO_MEMBER) {
                MyPage.logout(request, response);
            } else if (saved == Saved.NOT_FOUND) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // 그사이 다른 탭에서 지움 (C15)
            } else {
                if (saved == Saved.SAME_DAY) {
                    form.setDayError("그날 이 영화의 기록이 이미 있어요. 다른 날을 고르거나 그 기록을 고쳐 주세요.");
                }
                // 저장한 것이 없으므로 redirect하지 않고 적은 값을 둔 채 다시 보여 준다 (EX-18)
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                show(request, response);
            }
        } catch (SQLException e) {
            dbError(request, response, e);
        }
    }

    private static boolean isPicking(HttpServletRequest request) {
        String code = request.getParameter("code");
        return request.getParameter("id") == null && (code == null || code.isBlank());
    }

    private Saved save(HttpServletRequest request, WatchRecord record, WatchForm form) throws SQLException {
        int memberId = MyPage.memberId(request);
        return record.getRecordId() > 0 ? service.update(memberId, record.getRecordId(), form)
                : service.add(memberId, record.getMovieCd(), form);
    }

    /** 고칠 기록, 또는 새로 쓸 영화를 담은 빈 기록(번호 0). 없거나 남의 것이면 null. 화면에 쓸 값도 담아 둔다 */
    private WatchRecord target(HttpServletRequest request) throws SQLException {
        WatchRecord record = null;
        if (request.getParameter("id") != null) {
            record = service.find(MyPage.memberId(request), MyPage.id(request.getParameter("id")));
        } else {
            Movie movie = service.findMovie(request.getParameter("code"));
            if (movie != null) {
                record = new WatchRecord();
                record.setMovieCd(movie.getMovieCd());
                record.setMovieNm(movie.getMovieNm());
                record.setOpenDt(movie.getOpenDt());
            }
        }
        if (record != null) {
            LocalDate open = record.getOpenDt();
            request.setAttribute("record", record);
            request.setAttribute("yearText", open == null ? "미상" : String.valueOf(open.getYear()));
            request.setAttribute("openText", open == null ? "개봉일 미상"
                    : dot(open) + " 개봉 · " + dot(WatchService.earliest(open)) + "부터 적을 수 있어요");
            request.setAttribute("minDay", WatchService.earliest(open).toString());
            request.setAttribute("maxDay", WatchService.today().toString());
        }
        return record;
    }

    private void pick(HttpServletRequest request) throws SQLException {
        MovieSearch search = MovieSearch.of(request.getParameter("find"), null, null, null, null, null);
        List<MovieRow> rows = new ArrayList<>();
        request.setAttribute("q", search.getQ());
        request.setAttribute("found", service.search(search, rows));
        request.setAttribute("rows", rows);
    }

    private static String dot(LocalDate day) {
        return day.toString().replace('-', '.');
    }

    private void dbError(HttpServletRequest request, HttpServletResponse response, SQLException e)
            throws ServletException, IOException {
        log("[관람 기록] 쓰기 실패: " + e.getMessage(), e);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        request.setAttribute("dbError", true);
        if ("POST".equals(request.getMethod()) && request.getAttribute("record") == null) {
            keepInput(request);
        }
        show(request, response);
    }

    /** 영화도 못 읽었을 때 적은 값만이라도 남긴다 — 그대로 다시 저장해 볼 수 있게 (C28) */
    private static void keepInput(HttpServletRequest request) {
        WatchRecord record = new WatchRecord();
        record.setRecordId(MyPage.id(request.getParameter("id")));
        String code = request.getParameter("code");
        record.setMovieCd(WatchService.isCode(code) ? code : "");
        WatchForm form = new WatchForm();
        form.setDay(text(request, "day"));
        form.setRating(text(request, "rating"));
        form.setReview(text(request, "review"));
        request.setAttribute("record", record);
        request.setAttribute("form", form);
        request.setAttribute("openText", "영화 정보를 읽지 못했어요");
        request.setAttribute("maxDay", WatchService.today().toString());
    }

    private static String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value;
    }

    private void show(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        MyPage.keepListPage(request);
        request.getRequestDispatcher("/WEB-INF/views/my/watch-edit.jsp").forward(request, response);
    }
}
