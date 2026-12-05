package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

import com.boxoffice.dto.CollectResult;
import com.boxoffice.service.CollectService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

// 박스오피스 수집 화면 : /admin/collect (FR-01)
// 관리자(ADMIN) 확인은 LoginFilter가 먼저 처리
// GET은 현황·폼·기록 표시, POST는 기간 검사 → 수집 → redirect
// redirect하는 이유 : 새로고침해도 다시 수집하지 않도록 (PRG, EX-23)
@WebServlet("/admin/collect")
public class CollectServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int RECENT_LOGS = 10;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final String FLASH_RESULT = "collectResult";
    private static final String FLASH_ERROR = "collectError";

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성 (서블릿 하나를 여러 요청이 같이 사용)
    private final transient CollectService service = new CollectService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. redirect 전에 세션에 담아 둔 수집 결과 꺼내기
        moveFlash(request);
        // 2. 현황·폼·기록을 담아 collect.jsp로 포워딩
        show(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 1. 기간 파라미터 검사
        LocalDate from = readDate(request, "from", "fromError", "시작일");
        LocalDate to = readDate(request, "to", "toError", "종료일");
        if (from == null || to == null || !isValidPeriod(request, from, to)) {
            // 잘못된 입력 : 저장한 것이 없으므로 redirect하지 않고 입력값을 그대로 둔 채 다시 표시 (EX-05)
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            show(request, response);
            return;
        }

        // 2. 수집 실행 후 결과를 세션에 담기 : redirect 뒤의 화면에서 한 번 보여 주기 위함
        HttpSession session = request.getSession();
        try {
            CollectResult result = service.collect(from, to);
            if (result == null) {
                flash(session, FLASH_ERROR, "이미 수집 중이에요. 끝난 뒤 다시 시도해 주세요.");
            } else {
                flash(session, FLASH_RESULT, result);
            }
        } catch (SQLException e) {
            // DB 오류 : 이미 저장된 날짜는 그대로 남음
            log("[수집] DB 오류로 멈춤: " + e.getMessage(), e);
            flash(session, FLASH_ERROR, "DB 오류로 수집을 끝내지 못했어요. 저장된 날짜는 그대로 있어요.");
        }
        // 3. 수집 화면으로 redirect
        response.sendRedirect(request.getContextPath() + "/admin/collect");
    }

    // 수집 화면 표시 : 받을 수 있는 기간, 현황, 최근 기록을 담아 포워딩
    private void show(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        LocalDate last = CollectService.lastDay();
        request.setAttribute("firstDay", CollectService.FIRST_DAY.toString());
        request.setAttribute("firstDayText", DAY.format(CollectService.FIRST_DAY));
        request.setAttribute("lastDay", last.toString());
        request.setAttribute("lastDayText", DAY.format(last));
        request.setAttribute("maxDays", CollectService.MAX_DAYS);
        try {
            request.setAttribute("status", service.getStatus());
            request.setAttribute("logs", service.getRecentLogs(RECENT_LOGS));
        } catch (SQLException e) {
            log("[수집] 현황 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        request.getRequestDispatcher("/WEB-INF/views/admin/collect.jsp").forward(request, response);
    }

    // 결과를 세션에 담기 : 수집 중 다른 탭에서 로그아웃했으면 세션이 없음
    // 수집은 끝났고 기록은 DB에 있으므로 그냥 넘어감
    private static void flash(HttpSession session, String name, Object value) {
        try {
            session.setAttribute(name, value);
        } catch (IllegalStateException e) {
            // 세션이 이미 없어짐 : redirect하면 LoginFilter가 로그인 화면으로 보냄
        }
    }

    // redirect 전에 세션에 담아 둔 결과를 한 번만 꺼내 사용
    private void moveFlash(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        for (String name : new String[] {FLASH_RESULT, FLASH_ERROR}) {
            request.setAttribute(name, session.getAttribute(name));
            session.removeAttribute(name);
        }
    }

    // 날짜 파라미터 읽기 : 비었거나 날짜가 아니면 오류 문구를 담고 null
    private LocalDate readDate(HttpServletRequest request, String name, String errorName, String label) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            request.setAttribute(errorName, label + "을 골라 주세요.");
            return null;
        }
        try {
            return LocalDate.parse(value.strip());
        } catch (DateTimeParseException e) {
            request.setAttribute(errorName, label + "이 날짜가 아니에요.");
            return null;
        }
    }

    // 기간 검사 : 2025-01-01 ≤ 시작일 ≤ 종료일 ≤ 받을 수 있는 마지막 날, 최대 31일 (BR-02, BR-03)
    private boolean isValidPeriod(HttpServletRequest request, LocalDate from, LocalDate to) {
        LocalDate last = CollectService.lastDay();
        boolean inRange = true;
        if (from.isBefore(CollectService.FIRST_DAY)) {
            request.setAttribute("fromError", DAY.format(CollectService.FIRST_DAY) + "부터 받을 수 있어요.");
            inRange = false;
        }
        if (to.isAfter(last)) {
            request.setAttribute("toError", tooLateMessage(to, last));
            inRange = false;
        }
        if (!inRange) {
            return false;
        }
        if (from.isAfter(to)) {
            request.setAttribute("fromError", "시작일이 종료일보다 늦어요.");
            return false;
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > CollectService.MAX_DAYS) {
            request.setAttribute("toError", "한 번에 " + CollectService.MAX_DAYS + "일까지예요. 지금은 " + days + "일이에요.");
            return false;
        }
        return true;
    }

    // 종료일이 너무 늦을 때 문구 : 어제면 낮 12시 안내, 그 뒤면 집계 전 안내
    private String tooLateMessage(LocalDate to, LocalDate last) {
        boolean isYesterday = to.equals(LocalDate.now(CollectService.SEOUL).minusDays(1));
        return isYesterday
                ? "어제 자료는 낮 12시 뒤에 받을 수 있어요. 지금은 " + DAY.format(last) + "까지예요."
                : "아직 집계 전이에요. 지금은 " + DAY.format(last) + "까지 받을 수 있어요.";
    }
}
