package com.boxoffice.dto;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

/**
 * 영화 찾기 조건 (03_movies, FR-06). 주소에서 온 글자를 다듬어 담는다.
 * 장르·국가·연도가 실제로 있는 값인지는 MovieService가 저장된 목록과 비교해 정한다.
 */
public class MovieSearch {

    public static final String YEAR_NONE = "none";  // 개봉연도 "미상"
    private static final int MAX_Q = 100;

    private String q = "";
    private String genre = "";
    private String nation = "";
    private String year = "";
    private String sort = "acc";  // acc 누적 관객 · open 개봉일 · rank 최고 순위
    private int page = 1;

    public static MovieSearch of(String q, String genre, String nation, String year, String sort, String page) {
        MovieSearch s = new MovieSearch();
        // 자모로 나뉜 한글(NFD, 주로 macOS에서 복사한 글)을 합친다 (T7)
        s.q = cut(Normalizer.normalize(trim(q), Normalizer.Form.NFC));
        s.genre = trim(genre);
        s.nation = trim(nation);
        s.year = trim(year);
        if ("open".equals(sort) || "rank".equals(sort)) {
            s.sort = sort;
        }
        s.page = toPage(page);
        return s;
    }

    private static String trim(String value) {
        return value == null ? "" : value.strip();
    }

    /** 이모지는 글자 두 개로 이루어져 있어 가운데에서 자르면 깨진 글자가 된다 */
    private static String cut(String value) {
        if (value.codePointCount(0, value.length()) <= MAX_Q) {
            return value;
        }
        return value.substring(0, value.offsetByCodePoints(0, MAX_Q));
    }

    /** 글자·0·음수는 1쪽. 너무 큰 수는 마지막 쪽으로 가도록 아주 큰 값으로 둔다 (EX-21) */
    private static int toPage(String value) {
        String v = trim(value);
        if (!v.matches("[0-9]+")) {
            return 1;
        }
        v = v.replaceFirst("^0+", "");
        if (v.isEmpty()) {
            return 1;
        }
        return v.length() > 9 ? Integer.MAX_VALUE : Integer.parseInt(v);
    }

    /**
     * 띄어쓰기와 제목에 흔한 기호(: , . · ~ -)를 무시하고 찾으려고 뺀 검색어 (F2, T1). 전각 공백(p{Z})도 뺀다.
     * %·_·!는 빼지 않는다 — 글자 그대로 찾아야 한다 (EX-27). MovieDao.compact와 같은 기호여야 한다
     */
    public String getCompactQ() {
        return q.replaceAll("[\\s\\p{Z}:,.·~-]+", "");
    }

    /** LIKE에 넣을 값 — %와 _를 글자 그대로 찾게 앞에 !를 붙인다. SQL에는 ESCAPE '!'를 적는다 (EX-27) */
    public String getLikeValue() {
        return "%" + getCompactQ().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    /** 쪽 번호를 뺀 나머지 조건을 주소 모양으로. 조건이 없으면 빈 글자 */
    public String getQuery() {
        StringBuilder sb = new StringBuilder();
        add(sb, "q", q);
        add(sb, "genre", genre);
        add(sb, "nation", nation);
        add(sb, "year", year);
        add(sb, "sort", "acc".equals(sort) ? "" : sort);
        return sb.toString();
    }

    private static void add(StringBuilder sb, String name, String value) {
        if (!value.isEmpty()) {
            sb.append(name).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8)).append('&');
        }
    }

    public boolean isFiltered() {
        return !q.isEmpty() || !genre.isEmpty() || !nation.isEmpty() || !year.isEmpty();
    }

    public String getQ() {
        return q;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public String getNation() {
        return nation;
    }

    public void setNation(String nation) {
        this.nation = nation;
    }

    public String getYear() {
        return year;
    }

    public void setYear(String year) {
        this.year = year;
    }

    public String getSort() {
        return sort;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }
}
