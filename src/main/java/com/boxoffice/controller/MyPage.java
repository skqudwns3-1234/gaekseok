package com.boxoffice.controller;

import java.io.IOException;

import com.boxoffice.dto.LoginMember;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** 회원 화면 서블릿들이 같이 쓰는 것 (05_watch-wish) */
final class MyPage {

    private static final String FLASH = "myFlash";
    private static final String UNDO = "myUndo";  // 방금 찜에서 뺀 영화 코드 — [다시 담기] (05 X1)

    private MyPage() {
    }

    /** 로그인한 회원 번호 — LoginFilter가 확인한 값. 폼이나 주소의 회원 번호는 쓰지 않는다 (BR-14) */
    static int memberId(HttpServletRequest request) {
        return ((LoginMember) request.getAttribute(LoginMember.SESSION_KEY)).getMemberId();
    }

    /** 1 이상의 번호만. 아니면 0 — 0번 기록은 없으므로 404가 된다 (EX-15) */
    static int id(String value) {
        return value != null && value.matches("[0-9]{1,9}") ? Integer.parseInt(value) : 0;
    }

    /** 다음 화면에 한 번만 보일 안내 (Y8) */
    static void flash(HttpServletRequest request, String text) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        try {
            session.setAttribute(FLASH, text);
        } catch (IllegalStateException e) {
            // 저장하는 사이 다른 탭에서 로그아웃함 — 보여 줄 화면이 없다
        }
    }

    /** 안내 + 되돌릴 영화 (찜 목록에서 뺐을 때) */
    static void flash(HttpServletRequest request, String text, String undoCode) {
        flash(request, text);
        HttpSession session = request.getSession(false);
        if (session != null) {
            try {
                session.setAttribute(UNDO, undoCode);
            } catch (IllegalStateException e) {
                // 위와 같음
            }
        }
    }

    static void takeFlash(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            for (String name : new String[] {FLASH, UNDO}) {
                request.setAttribute(name, session.getAttribute(name));
                session.removeAttribute(name);
            }
        }
    }

    /** 관람 기록 목록에서 보던 쪽 — 고치거나 지운 뒤 그 쪽으로 돌아간다 (05 X2). 없거나 이상하면 1 */
    static int listPage(HttpServletRequest request) {
        return Math.max(1, id(request.getParameter("page")));
    }

    static String listUrl(HttpServletRequest request) {
        int page = listPage(request);
        return request.getContextPath() + "/my/watched" + (page > 1 ? "?page=" + page : "");
    }

    /** 화면이 돌아갈 곳을 알게 담아 둔다 */
    static void keepListPage(HttpServletRequest request) {
        request.setAttribute("listPage", listPage(request));
        request.setAttribute("listUrl", listUrl(request));
    }

    /** 로그인한 뒤 DB에서 회원이 지워졌으면 로그아웃시킨다 (C22) */
    static void logout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        response.sendRedirect(request.getContextPath() + "/login");
    }
}
