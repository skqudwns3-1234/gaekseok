package com.boxoffice.dto;

import java.util.ArrayList;
import java.util.List;

/** 관람 기록 목록 화면 하나 (05_watch-wish) */
public class WatchPage {

    public static final int PAGE_SIZE = 20;

    private int total;  // 기록 수 (N차 관람은 따로 셈)
    private int movies;  // 서로 다른 영화 수
    private int page = 1;
    private List<WatchRow> rows = new ArrayList<>();

    public int getLastPage() {
        return Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    /** 화면에 놓을 쪽 번호 — 영화 찾기와 같은 규칙 */
    public List<Integer> getPages() {
        return MovieListPage.pages(page, getLastPage());
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getMovies() {
        return movies;
    }

    public void setMovies(int movies) {
        this.movies = movies;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public List<WatchRow> getRows() {
        return rows;
    }

    public void setRows(List<WatchRow> rows) {
        this.rows = rows;
    }
}
