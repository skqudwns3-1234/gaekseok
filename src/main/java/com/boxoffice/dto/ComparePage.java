package com.boxoffice.dto;

import java.util.ArrayList;
import java.util.List;

/** 흥행 비교 화면 하나 (06_compare, FR-08). CompareService가 채운다. 고른 영화는 주소(codes)에만 있다 (H1) */
public class ComparePage {

    public static final int MAX = 3;

    private String metric = "acc";  // acc 누적 · cnt 그날 · rank 순위
    private final List<CompareMovie> movies = new ArrayList<>();
    private final List<String> notices = new ArrayList<>();

    private String q = "";
    private int found;
    private List<MovieRow> results = new ArrayList<>();

    private final List<CompareRow> nthRows = new ArrayList<>();  // 1·3·7·14·30일차
    private final List<CompareRow> allRows = new ArrayList<>();  // 1일차부터 — 차트가 읽는 표
    private final List<CompareRow> mileRows = new ArrayList<>();
    private boolean anyMissing;  // 저장되지 않은 날이 있음
    private final List<Example> examples = new ArrayList<>();

    /** 고르기 전에 보여 주는 묶음 (H11) */
    public static class Example {

        private final String title;
        private final String names;
        private final String codes;

        public Example(String title, String names, String codes) {
            this.title = title;
            this.names = names;
            this.codes = codes;
        }

        public String getTitle() {
            return title;
        }

        public String getNames() {
            return names;
        }

        public String getCodes() {
            return codes;
        }
    }

    public boolean isFull() {
        return movies.size() >= MAX;
    }

    /** 비교할 수 있는가 (2편 이상) */
    public boolean isReady() {
        return movies.size() >= 2;
    }

    /** 빈 칸의 번호 — 고른 뒤 남은 자리 */
    public List<Integer> getSlots() {
        List<Integer> slots = new ArrayList<>();
        for (int i = movies.size() + 1; i <= MAX; i++) {
            slots.add(i);
        }
        return slots;
    }

    public String getCodes() {
        List<String> codes = new ArrayList<>();
        for (CompareMovie m : movies) {
            codes.add(m.getCode());
        }
        return String.join(",", codes);
    }

    /** 빼기 링크용 — 영화마다 그 영화를 뺀 나머지 */
    public List<String> getCodesWithout() {
        List<String> list = new ArrayList<>();
        for (CompareMovie out : movies) {
            List<String> codes = new ArrayList<>();
            for (CompareMovie m : movies) {
                if (m != out) {
                    codes.add(m.getCode());
                }
            }
            list.add(String.join(",", codes));
        }
        return list;
    }

    /** 담기 링크용 — 지금 고른 것 뒤에 붙일 때 쓰는 앞부분 ("A,B,") */
    public String getCodesPrefix() {
        return movies.isEmpty() ? "" : getCodes() + ",";
    }

    /** 차트의 빈 곳이 뜻하는 것 (V3) — 있는 경우만 적는다 */
    public String getBlankText() {
        boolean notYet = false;
        for (CompareMovie m : movies) {
            notYet = notYet || m.getNowNth() < allRows.size();
        }
        return "10위 밖이던 날" + (anyMissing ? " · 저장되지 않은 날" : "") + (notYet ? " · 아직 안 온 날" : "");
    }

    public String getMetricText() {
        return "cnt".equals(metric) ? "그날 관객" : "rank".equals(metric) ? "순위" : "누적 관객";
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public List<CompareMovie> getMovies() {
        return movies;
    }

    public List<String> getNotices() {
        return notices;
    }

    public String getQ() {
        return q;
    }

    public void setQ(String q) {
        this.q = q;
    }

    public int getFound() {
        return found;
    }

    public void setFound(int found) {
        this.found = found;
    }

    public List<MovieRow> getResults() {
        return results;
    }

    public void setResults(List<MovieRow> results) {
        this.results = results;
    }

    public List<CompareRow> getNthRows() {
        return nthRows;
    }

    public List<CompareRow> getAllRows() {
        return allRows;
    }

    public List<CompareRow> getMileRows() {
        return mileRows;
    }

    public boolean isAnyMissing() {
        return anyMissing;
    }

    public void setAnyMissing(boolean anyMissing) {
        this.anyMissing = anyMissing;
    }

    public List<Example> getExamples() {
        return examples;
    }
}
