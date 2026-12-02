package com.boxoffice.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.boxoffice.dto.Share;

/**
 * 장르 비율 — 08 취향 리포트와 09 통계가 같이 쓴다 (P159). DB를 쓰지 않는 계산만 한다.
 * 관객은 SQL에서 이미 그 영화의 장르 수로 나눠 더해 온다 (BR-10). 장르 없는 영화는 빈 글자 키로 온다.
 */
public final class GenreShare {

    static final String UNKNOWN = "미상";
    static final String REST = "그 밖";
    /** 이 비율(%) 아래인 장르는 "그 밖" 한 줄로 합친다 (08 R6, 09 V5) */
    static final double SHOW_PERCENT = 3;

    private GenreShare() {
    }

    /** 장르 → 비율(0~1). 빈 글자 키는 미상. 합이 0이면 모두 0 */
    static Map<String, Double> fractions(Map<String, Double> audience) {
        double total = 0;
        for (double v : audience.values()) {
            total += v;
        }
        Map<String, Double> share = new HashMap<>();
        for (Map.Entry<String, Double> e : audience.entrySet()) {
            String name = e.getKey() == null || e.getKey().isEmpty() ? UNKNOWN : e.getKey();
            share.merge(name, total > 0 ? e.getValue() / total : 0, Double::sum);
        }
        return share;
    }

    /** show에 맞는 줄은 그대로, 나머지는 "그 밖 N개" 한 줄로 합쳐 맨 끝에 둔다. rows는 이미 정렬돼 있어야 한다 */
    static List<Share> foldRest(List<Share> rows, Predicate<Share> show) {
        List<Share> shown = new ArrayList<>();
        double count = 0;
        double mine = 0;
        double pub = 0;
        int rest = 0;
        for (Share row : rows) {
            if (show.test(row)) {
                shown.add(row);
            } else {
                rest++;
                count += row.getCount();
                mine += row.getMyPercent();
                pub += row.getPublicPercent();
            }
        }
        if (rest > 0) {
            shown.add(new Share(REST + " " + rest + "개", count, mine, pub));
        }
        return shown;
    }

    /** 합친 줄 수 — foldRest가 만든 "그 밖" 줄에서 */
    static int restCount(List<Share> rows) {
        if (rows.isEmpty()) {
            return 0;
        }
        String last = rows.get(rows.size() - 1).getName();
        return last.startsWith(REST + " ") ? Integer.parseInt(last.substring(REST.length() + 1, last.length() - 1)) : 0;
    }
}
