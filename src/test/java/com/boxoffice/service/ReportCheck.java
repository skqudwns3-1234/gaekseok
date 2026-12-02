package com.boxoffice.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.boxoffice.dto.ReportPage;
import com.boxoffice.dto.Share;

/**
 * 취향 리포트 계산 확인 (08_report, BR-10·11). Eclipse에서 Run As → Java Application.
 * DB를 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다. 영화 코드와 장르는 시험용으로 지어낸 값이다.
 */
public class ReportCheck {

    private static final LocalDate D1 = LocalDate.of(2026, 3, 1);
    private static final LocalDate D2 = LocalDate.of(2026, 9, 30);
    private static int failures = 0;

    public static void main(String[] args) {
        period();
        notEnough();
        counts();
        match();
        directors();
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    private static Map<String, BigDecimal> ratings(String... values) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i++) {
            map.put("m" + i, new BigDecimal(values[i]));
        }
        return map;
    }

    private static Map<String, List<String>> of(Object... pairs) {
        Map<String, List<String>> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], List.of(((String) pairs[i + 1]).split(",")));
        }
        return map;
    }

    private static ReportPage page(Map<String, BigDecimal> r, Map<String, List<String>> g, Map<String, List<String>> n, Map<String, List<String>> d, Map<String, Double> pub) {
        return ReportRule.build(9, D1, D2, r, g, n, d, pub, ReportRule.publicPeriod(D1, D2, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1)));
    }

    private static Share row(ReportPage p, String name) {
        for (Share s : p.getGenres()) {
            if (s.getName().equals(name)) {
                return s;
            }
        }
        return null;
    }

    private static void period() {
        LocalDate s1 = LocalDate.of(2026, 1, 1);
        LocalDate s2 = LocalDate.of(2026, 12, 1);
        Object[] in = ReportRule.publicPeriod(D1, D2, s1, s2);
        check("R1 안에 있으면 그대로", in[0].equals(D1) && in[1].equals(D2) && !(Boolean) in[2]);
        Object[] part = ReportRule.publicPeriod(LocalDate.of(2016, 12, 10), D2, s1, s2);
        check("E6 일부만 겹치면 겹치는 부분", part[0].equals(s1) && part[1].equals(D2) && !(Boolean) part[2]);
        Object[] out = ReportRule.publicPeriod(LocalDate.of(2016, 12, 10), LocalDate.of(2017, 1, 5), s1, s2);
        check("E6 안 겹치면 수집 전체", out[0].equals(s1) && out[1].equals(s2) && (Boolean) out[2]);
        Object[] day = ReportRule.publicPeriod(D1, D1, s1, s2);
        check("E6 하루", day[0].equals(D1) && day[1].equals(D1));
        check("자료 없음", ReportRule.publicPeriod(D1, D2, null, null) == null);
    }

    private static void notEnough() {
        ReportPage four = ReportRule.build(4, D1, D2, ratings("4", "4", "4", "4"), null, null, null, null, null);
        check("E1 4편은 빈 상태", !four.isEnough() && four.getMovieCount() == 4 && four.getGenres().isEmpty());
        ReportPage zero = ReportRule.build(0, null, null, new LinkedHashMap<>(), null, null, null, null, null);
        check("E1 0편", !zero.isEnough() && zero.getRangeText().isEmpty());
        check("E1 정확히 5편", page(ratings("4", "4", "4", "4", "4"), of(), of(), of(), new HashMap<>()).isEnough());
    }

    private static void counts() {
        Map<String, List<String>> g = of("m0", "드라마,뮤지컬,멜로", "m1", "드라마", "m2", "액션,드라마", "m3", "애니메이션", "m4", "A,B,C,D,E");
        Map<String, Double> pub = new HashMap<>();
        pub.put("드라마", 50.0);
        pub.put("액션", 30.0);
        pub.put("", 20.0);
        ReportPage p = page(ratings("4.5", "3.0", "4.2", "5.0", "3.3", "2.0"), g, of("m0", "미국,한국", "m1", "한국"), of(), pub);
        Share drama = row(p, "드라마");
        check("E3 장르 나눠 셈 (1/3 + 1 + 1/2)", Math.abs(drama.getCount() - 11.0 / 6) < 1e-9 && drama.getCountText().equals("1.8"));
        check("E3 장르 없는 영화는 미상 1편", row(p, ReportRule.UNKNOWN) != null && row(p, ReportRule.UNKNOWN).getCount() == 1.0);
        check("E3 대중 미상 = 빈 글자 키", row(p, ReportRule.UNKNOWN).getPublicRounded() == 20);
        check("E3 장르 5개는 0.2편", row(p, "A") != null && row(p, "A").getCountText().equals("0.2"));
        check("가장 많이 본 장르", p.getTopGenre().getName().equals("드라마"));
        Map<String, List<String>> fewGenres = of("m0", "드라마");
        ReportPage unknownTop = page(ratings("4", "4", "4", "4", "4"), fewGenres, of(), of(), new HashMap<>());
        check("T2 미상이 더 많아도 가장 많이 본 장르는 미상이 아님", row(unknownTop, ReportRule.UNKNOWN).getCountText().equals("4") && unknownTop.getTopGenre().getName().equals("드라마"));
        ReportPage allUnknown = page(ratings("4", "4", "4", "4", "4"), of(), of(), of(), new HashMap<>());
        check("T2 모두 미상이면 미상", allUnknown.getTopGenre().getName().equals(ReportRule.UNKNOWN));
        check("E2·AC-15-4 평균은 넘겨받은 마지막 평점으로", p.getAverage().toString().equals("3.7"));
        double sum = 0;
        for (Share s : p.getGenres()) {
            sum += s.getCount();
        }
        check("RQ7 장르 합계 = 본 편수", Math.abs(sum - 6) < 1e-9);
        check("E4 국가 나눠 셈, 없으면 미상", p.getNations().get(0).getName().equals(ReportRule.UNKNOWN) && p.getNations().get(0).getCountText().equals("4")
                && p.getNations().stream().anyMatch(s -> s.getName().equals("한국") && s.getCountText().equals("1.5")));
        String[] many = new String[34];
        java.util.Arrays.fill(many, "4");
        Map<String, List<String>> g34 = of("m0", "A,B,C,D,E");
        for (int i = 1; i < 34; i++) {
            g34.put("m" + i, List.of("드라마"));
        }
        ReportPage big = page(ratings(many), g34, of(), of(), pub);
        Share last = big.getGenres().get(big.getGenres().size() - 1);
        check("R6 3% 미만은 그 밖 한 줄로", big.getRestGenres() == 5 && last.getName().equals("그 밖 5개") && last.getCountText().equals("1") && row(big, "A") == null);
        check("R6 대중 3% 이상이면 내 0편도 줄", row(big, "액션") != null && row(big, "액션").getCountText().equals("0"));
        check("Share 0 끝 지움", new Share("x", 1.0, 0, 0).getCountText().equals("1") && new Share("x", 0.25, 0, 0).getCountText().equals("0.3"));
        check("막대 폭은 숫자만, 0~100", new Share("x", 1, 140, -5).getMyWidth().equals("100.0") && new Share("x", 1, 140, -5).getPublicWidth().equals("0.0"));
    }

    private static void match() {
        Map<String, List<String>> g = of("m0", "드라마", "m1", "드라마", "m2", "드라마", "m3", "드라마", "m4", "드라마");
        Map<String, Double> same = new HashMap<>();
        same.put("드라마", 10.0);
        ReportPage full = page(ratings("4", "4", "4", "4", "4"), g, of(), of(), same);
        check("E7 100%", full.getMatch() == 100 && full.getMatchText().equals("대중과 많이 겹쳐요"));
        Map<String, Double> other = new HashMap<>();
        other.put("액션", 10.0);
        ReportPage none = page(ratings("4", "4", "4", "4", "4"), g, of(), of(), other);
        check("E7 0%", none.getMatch() == 0 && none.getMatchText().equals("대중과 다른 편이에요"));
        ReportPage empty = page(ratings("4", "4", "4", "4", "4"), g, of(), of(), new HashMap<>());
        check("E7 대중 0 — 나누기 오류 없이 0%", empty.getMatch() == 0);
        Map<String, Double> half = new HashMap<>();
        half.put("드라마", 55.0);
        half.put("액션", 45.0);
        check("BR-11 min 합 55%", page(ratings("4", "4", "4", "4", "4"), g, of(), of(), half).getMatch() == 55);
        Map<String, Double> b40 = new HashMap<>();
        b40.put("드라마", 40.0);
        b40.put("액션", 60.0);
        check("R5 40% 경계", page(ratings("4", "4", "4", "4", "4"), g, of(), of(), b40).getMatchText().equals("대중과 꽤 비슷해요"));
        Map<String, Double> b70 = new HashMap<>();
        b70.put("드라마", 70.0);
        b70.put("액션", 30.0);
        check("R5 70% 경계", page(ratings("4", "4", "4", "4", "4"), g, of(), of(), b70).getMatchText().equals("대중과 많이 겹쳐요"));
    }

    private static void directors() {
        Map<String, List<String>> d = of("m0", "가,나", "m1", "가", "m2", "다", "m3", "나");
        ReportPage p = page(ratings("4", "4", "4", "4", "4"), of(), of(), d, new HashMap<>());
        check("E5 공동 감독 각자 1편, 2편 이상만", p.getDirectors().size() == 2 && p.getDirectors().get(0).getName().equals("가") && p.getDirectors().get(0).getCountText().equals("2"));
        check("E5 1편씩 · 감독 없는 영화", p.getOneDirectors() == 1 && p.getNoDirector() == 1);
        check("E5 2편 이상 0명", page(ratings("4", "4", "4", "4", "4"), of(), of(), of("m0", "가"), new HashMap<>()).getDirectors().isEmpty());
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
