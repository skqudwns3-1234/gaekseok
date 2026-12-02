package com.boxoffice.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.boxoffice.dto.ReportPage;
import com.boxoffice.dto.Share;

/**
 * 취향 리포트 계산 (08_report, BR-10·11, RQ7·12·13). DB를 쓰지 않는 계산만 한다.
 * 장르·국가는 영화 1편을 그 수로 나눠 세어 합계가 본 편수와 같다. 감독은 각자 1편.
 */
public final class ReportRule {

    static final String UNKNOWN = GenreShare.UNKNOWN;
    static final String REST = GenreShare.REST;

    private ReportRule() {
    }

    /** 대중을 볼 기간 — 내 기간 중 수집한 기간과 겹치는 부분. 겹치지 않으면 수집 전체 (R1, RQ8). [시작, 끝, 전체였나] */
    static Object[] publicPeriod(LocalDate first, LocalDate last, LocalDate storedFirst, LocalDate storedLast) {
        if (storedFirst == null) {
            return null;
        }
        LocalDate from = first.isAfter(storedFirst) ? first : storedFirst;
        LocalDate to = last.isBefore(storedLast) ? last : storedLast;
        if (from.isAfter(to)) {
            return new Object[] {storedFirst, storedLast, true};
        }
        return new Object[] {from, to, false};
    }

    /**
     * @param ratings  영화 코드 → 마지막 평점
     * @param genres   영화 코드 → 장르 (없는 영화는 키가 없음)
     * @param audience 장르 → 대중 관객 (장르 없는 영화는 빈 글자 키)
     */
    static ReportPage build(int records, LocalDate first, LocalDate last, Map<String, BigDecimal> ratings, Map<String, List<String>> genres,
            Map<String, List<String>> nations, Map<String, List<String>> directors, Map<String, Double> audience, Object[] period) {
        ReportPage page = new ReportPage();
        page.setRecordCount(records);
        page.setFirstDay(first);
        page.setLastDay(last);
        page.setMovieCount(ratings.size());
        if (!page.isEnough()) {
            return page;
        }
        int movies = ratings.size();
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal rating : ratings.values()) {
            sum = sum.add(rating);
        }
        page.setAverage(sum.divide(BigDecimal.valueOf(movies), 1, RoundingMode.HALF_UP));

        Map<String, Double> myGenres = split(ratings.keySet(), genres);
        Map<String, Double> publicShare = GenreShare.fractions(audience);
        Set<String> all = new HashSet<>(myGenres.keySet());
        all.addAll(publicShare.keySet());
        double match = 0;
        List<Share> rows = new ArrayList<>();
        for (String name : all) {
            double mine = myGenres.getOrDefault(name, 0.0) / movies;
            double pub = publicShare.getOrDefault(name, 0.0);
            match += Math.min(mine, pub);
            rows.add(new Share(name, myGenres.getOrDefault(name, 0.0), mine * 100, pub * 100));
        }
        page.setMatch((int) Math.round(match * 100));
        rows.sort(Comparator.comparingDouble(Share::getCount).reversed()
                .thenComparing(Comparator.comparingDouble(Share::getPublicPercent).reversed()).thenComparing(Share::getName));
        page.setTopGenre(topGenre(rows));
        // 나 또는 대중이 3% 이상인 장르만 줄로, 나머지는 "그 밖" (R6)
        page.setGenres(GenreShare.foldRest(rows,
                row -> row.getMyPercent() >= GenreShare.SHOW_PERCENT || row.getPublicPercent() >= GenreShare.SHOW_PERCENT));
        page.setRestGenres(GenreShare.restCount(page.getGenres()));

        Map<String, Double> myNations = split(ratings.keySet(), nations);
        List<Share> nationRows = new ArrayList<>();
        for (Map.Entry<String, Double> e : myNations.entrySet()) {
            nationRows.add(new Share(e.getKey(), e.getValue(), e.getValue() / movies * 100, 0));
        }
        nationRows.sort(Comparator.comparingDouble(Share::getCount).reversed().thenComparing(Share::getName));
        page.setNations(nationRows);

        countDirectors(ratings.keySet(), directors, page, movies);
        if (period != null) {
            page.setPublicFrom((LocalDate) period[0]);
            page.setPublicTo((LocalDate) period[1]);
            page.setWholePeriod((Boolean) period[2]);
        }
        return page;
    }

    /** 가장 많이 본 장르 — "미상"은 빼고 고른다. 모두 미상이면 미상 (08 T2) */
    static Share topGenre(List<Share> rows) {
        for (Share row : rows) {
            if (!UNKNOWN.equals(row.getName()) && row.getCount() > 0) {
                return row;
            }
        }
        return rows.get(0);
    }

    /** 영화 1편을 값의 수로 나눠 더한다. 값이 없는 영화는 미상 1편 (RQ7·12) */
    static Map<String, Double> split(Set<String> movies, Map<String, List<String>> values) {
        Map<String, Double> counts = new HashMap<>();
        for (String movie : movies) {
            List<String> list = values.getOrDefault(movie, Collections.emptyList());
            if (list.isEmpty()) {
                counts.merge(UNKNOWN, 1.0, Double::sum);
            }
            for (String value : list) {
                counts.merge(value, 1.0 / list.size(), Double::sum);
            }
        }
        return counts;
    }

    private static void countDirectors(Set<String> movies, Map<String, List<String>> directors, ReportPage page, int total) {
        Map<String, Integer> counts = new HashMap<>();
        int none = 0;
        for (String movie : movies) {
            List<String> list = directors.getOrDefault(movie, Collections.emptyList());
            if (list.isEmpty()) {
                none++;
            }
            for (String name : list) {
                counts.merge(name, 1, Integer::sum);
            }
        }
        List<Share> many = new ArrayList<>();
        int one = 0;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (e.getValue() >= 2) {
                many.add(new Share(e.getKey(), e.getValue(), e.getValue() * 100.0 / total, 0));
            } else {
                one++;
            }
        }
        many.sort(Comparator.comparingDouble(Share::getCount).reversed().thenComparing(Share::getName));
        page.setDirectors(many);
        page.setOneDirectors(one);
        page.setNoDirector(none);
    }
}
