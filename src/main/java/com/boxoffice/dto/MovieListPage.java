package com.boxoffice.dto;

import java.util.ArrayList;
import java.util.List;

/** 영화 찾기 화면 하나 (03_movies). MovieService가 채운다 */
public class MovieListPage {

    public static final int PAGE_SIZE = 20;

    private final MovieSearch search;
    private int total;
    private List<MovieRow> rows = new ArrayList<>();
    private List<String> genres = new ArrayList<>();
    private List<String> nations = new ArrayList<>();
    private List<String> years = new ArrayList<>();

    public MovieListPage(MovieSearch search) {
        this.search = search;
    }

    public int getLastPage() {
        return Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    /** 화면에 놓을 쪽 번호 — 첫 쪽, 지금 쪽 앞뒤 2쪽, 마지막 쪽. 건너뛴 곳은 0(…) */
    public List<Integer> getPages() {
        return pages(search.getPage(), getLastPage());
    }

    /** 관람 기록 목록(WatchPage)도 같이 쓴다 */
    static List<Integer> pages(int now, int last) {
        List<Integer> pages = new ArrayList<>();
        int before = 0;
        for (int p = 1; p <= last; p++) {
            if (p == 1 || p == last || Math.abs(p - now) <= 2) {
                if (p - before > 1) {
                    pages.add(0);
                }
                pages.add(p);
                before = p;
            }
        }
        return pages;
    }

    public MovieSearch getSearch() {
        return search;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public List<MovieRow> getRows() {
        return rows;
    }

    public void setRows(List<MovieRow> rows) {
        this.rows = rows;
    }

    public List<String> getGenres() {
        return genres;
    }

    public void setGenres(List<String> genres) {
        this.genres = genres;
    }

    public List<String> getNations() {
        return nations;
    }

    public void setNations(List<String> nations) {
        this.nations = nations;
    }

    public List<String> getYears() {
        return years;
    }

    public void setYears(List<String> years) {
        this.years = years;
    }
}
