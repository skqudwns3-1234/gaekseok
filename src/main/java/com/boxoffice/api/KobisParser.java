package com.boxoffice.api;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;

import com.boxoffice.dto.DailyBoxOffice;
import com.boxoffice.dto.Movie;

/**
 * KOBIS JSON → DTO (01_collect, api-spec C1). 값은 모두 문자열로 오므로 공백 제거·숫자·날짜 변환을 여기 한곳에서 한다.
 * 꼭 있어야 하는 값이 없거나 모양이 다르면 그 날짜 전체를 실패로 본다 (EX-07, BR-05).
 */
public class KobisParser {

    private static final int ROWS_PER_DAY = 10;
    // STRICT가 아니면 20260230을 2026-02-28로 조용히 바꿔 버린다 (R3). STRICT에서는 연도를 uuuu로 적는다
    private static final DateTimeFormatter COMPACT =
            DateTimeFormatter.ofPattern("uuuuMMdd").withResolverStyle(ResolverStyle.STRICT);

    private KobisParser() {
    }

    public static List<DailyBoxOffice> parseDaily(JSONObject json, LocalDate day) throws KobisException {
        JSONObject result = object(json, "boxOfficeResult");
        JSONArray list = result.optJSONArray("dailyBoxOfficeList");
        if (list == null) {
            throw bad("박스오피스 목록이 없음");
        }
        if (list.isEmpty()) {
            throw bad("아직 집계 전이거나 자료가 없음");
        }
        if (list.length() != ROWS_PER_DAY) {
            throw bad("10줄이 아니라 " + list.length() + "줄");
        }
        // 다른 날짜의 응답을 그날 것으로 저장하지 않게
        String expected = COMPACT.format(day) + "~" + COMPACT.format(day);
        if (!expected.equals(text(result, "showRange"))) {
            throw bad("요청한 날짜의 응답이 아님");
        }

        List<DailyBoxOffice> rows = new ArrayList<>();
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject o = list.optJSONObject(i);
            if (o == null) {
                throw bad((i + 1) + "번째 줄을 읽을 수 없음");
            }
            DailyBoxOffice row = new DailyBoxOffice();
            row.setTargetDt(day);
            row.setRank(number(o, "rank", 1, ROWS_PER_DAY));
            row.setMovieCd(movieCd(o));
            row.setMovieNm(required(o, "movieNm"));
            row.setOpenDt(date(o, "openDt"));
            row.setRankInten(number(o, "rankInten", Short.MIN_VALUE, Short.MAX_VALUE));
            String oldNew = required(o, "rankOldAndNew");
            if (!oldNew.equals("NEW") && !oldNew.equals("OLD")) {
                throw bad("rankOldAndNew 값이 NEW/OLD가 아님");
            }
            row.setRankOldAndNew(oldNew);
            row.setAudiCnt(number(o, "audiCnt", 0, Integer.MAX_VALUE));
            row.setAudiAcc(number(o, "audiAcc", 0, Integer.MAX_VALUE));
            row.setScrnCnt(number(o, "scrnCnt", 0, Integer.MAX_VALUE));
            row.setShowCnt(number(o, "showCnt", 0, Integer.MAX_VALUE));
            row.setAudiInten(intOrNull(o, "audiInten"));
            row.setAudiChange(decimalOrNull(o, "audiChange"));
            row.setSalesAmt(longOrNull(o, "salesAmt"));
            row.setSalesShare(decimalOrNull(o, "salesShare"));
            row.setSalesAcc(longOrNull(o, "salesAcc"));
            // 같은 순위는 막지 않는다 — 관객 수가 같으면 실제로 공동 순위가 온다 (E08, 2026-06-24 공동 2위)
            if (!codes.add(row.getMovieCd())) {
                throw bad("같은 영화가 두 번 나옴");
            }
            rows.add(row);
        }
        return rows;
    }

    public static Movie parseMovie(JSONObject json, String movieCd) throws KobisException {
        JSONObject o = object(object(json, "movieInfoResult"), "movieInfo");
        // 없는 영화 코드는 faultInfo 없이 값이 모두 null로 온다 (EX-26, K24)
        if (!movieCd.equals(text(o, "movieCd"))) {
            throw bad("영화 상세가 비어 있거나 다른 영화임");
        }
        Movie m = new Movie();
        m.setMovieCd(movieCd);
        m.setMovieNm(required(o, "movieNm"));
        m.setMovieNmEn(text(o, "movieNmEn"));
        m.setOpenDt(detailDate(o, "openDt"));
        m.setPrdtYear(intOrNull(o, "prdtYear"));
        m.setShowTm(intOrNull(o, "showTm"));
        m.setTypeNm(text(o, "typeNm"));
        m.setPrdtStatNm(text(o, "prdtStatNm"));
        m.setGenres(names(o, "genres", "genreNm"));
        m.setNations(names(o, "nations", "nationNm"));
        m.setDirectors(names(o, "directors", "peopleNm"));
        // 재개봉 때 다시 심의받아 여러 개가 온다 — 마지막 것 (D14)
        JSONArray audits = o.optJSONArray("audits");
        if (audits != null && !audits.isEmpty()) {
            JSONObject last = audits.optJSONObject(audits.length() - 1);
            m.setWatchGradeNm(last == null ? null : text(last, "watchGradeNm"));
        }
        m.setDetailLoaded(true);
        return m;
    }

    // ---------- 값 하나씩 ----------

    private static JSONObject object(JSONObject o, String name) throws KobisException {
        JSONObject child = o.optJSONObject(name);
        if (child == null) {
            throw bad(name + " 이 없음");
        }
        return child;
    }

    /** 앞뒤 공백을 지우고, 없거나 null이거나 비면 null (EX-28) */
    private static String text(JSONObject o, String name) {
        Object value = o.opt(name);
        if (value == null || JSONObject.NULL.equals(value)) {
            return null;
        }
        String s = value.toString().strip();
        return s.isEmpty() ? null : s;
    }

    private static String required(JSONObject o, String name) throws KobisException {
        String s = text(o, name);
        if (s == null) {
            throw bad(name + " 값이 없음");
        }
        return s;
    }

    private static String movieCd(JSONObject o) throws KobisException {
        String cd = required(o, "movieCd");
        if (!cd.matches("[0-9]{8}")) {
            throw bad("movieCd가 숫자 8자리가 아님");
        }
        return cd;
    }

    private static int number(JSONObject o, String name, int min, int max) throws KobisException {
        required(o, name);
        long v = longOrNull(o, name);
        if (v < min || v > max) {
            throw bad(name + " 값이 범위를 벗어남");
        }
        return (int) v;
    }

    private static Long longOrNull(JSONObject o, String name) throws KobisException {
        String s = text(o, name);
        if (s == null) {
            return null;
        }
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            throw bad(name + " 값이 숫자가 아님");
        }
    }

    private static Integer intOrNull(JSONObject o, String name) throws KobisException {
        Long v = longOrNull(o, name);
        if (v == null) {
            return null;
        }
        if (v < Integer.MIN_VALUE || v > Integer.MAX_VALUE) {
            throw bad(name + " 값이 범위를 벗어남");
        }
        return v.intValue();
    }

    private static BigDecimal decimalOrNull(JSONObject o, String name) throws KobisException {
        String s = text(o, name);
        if (s == null) {
            return null;
        }
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw bad(name + " 값이 숫자가 아님");
        }
    }

    /** 2026-11-18(박스오피스)과 20261118(상세) 두 형식. 비면 null */
    private static LocalDate date(JSONObject o, String name) throws KobisException {
        String s = text(o, name);
        if (s == null) {
            return null;
        }
        try {
            return s.contains("-") ? LocalDate.parse(s) : LocalDate.parse(s, COMPACT);
        } catch (DateTimeException e) {
            throw bad(name + " 날짜 모양이 다름");
        }
    }

    /** 상세의 개봉일은 박스오피스에 개봉일이 없을 때만 쓴다 (D11) — 모양이 이상하면 이것만 비우고 나머지 상세는 살린다 */
    private static LocalDate detailDate(JSONObject o, String name) {
        try {
            return date(o, name);
        } catch (KobisException e) {
            return null;
        }
    }

    /** 배열에서 이름만, 겹치는 값은 거르고 순서는 지킨다 */
    private static List<String> names(JSONObject o, String array, String field) {
        Set<String> names = new LinkedHashSet<>();
        JSONArray list = o.optJSONArray(array);
        if (list != null) {
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.optJSONObject(i);
                String name = item == null ? null : text(item, field);
                if (name != null) {
                    names.add(name);
                }
            }
        }
        return new ArrayList<>(names);
    }

    private static KobisException bad(String message) {
        return new KobisException(KobisException.Kind.DATA, message);
    }
}
