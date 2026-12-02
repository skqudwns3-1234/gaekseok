package com.boxoffice.dto;

/** 취향 리포트의 한 줄 — 장르·국가·감독 (08_report). 편수는 나눠 세므로 소수일 수 있다 (0.5편, 0.3편) */
public class Share {

    private final String name;
    private final double count;  // 내 편수
    private final double myPercent;  // 내 편수 / 본 영화 수 × 100
    private final double publicPercent;  // 대중 관객 비율 × 100 (장르만. 국가·감독은 0)

    public Share(String name, double count, double myPercent, double publicPercent) {
        this.name = name;
        this.count = count;
        this.myPercent = myPercent;
        this.publicPercent = publicPercent;
    }

    /** 4.7 · 1 · 0.3 — 소수 한 자리, 끝의 0은 뺀다 */
    public String getCountText() {
        String text = String.format("%.1f", count);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    public long getMyRounded() {
        return Math.round(myPercent);
    }

    public long getPublicRounded() {
        return Math.round(publicPercent);
    }

    /** 막대 폭(%) — 화면에서 style에 그대로 쓴다. 숫자로만 만들어 다른 글자가 들어가지 않는다 */
    public String getMyWidth() {
        return String.format("%.1f", Math.min(100, Math.max(0, myPercent)));
    }

    public String getPublicWidth() {
        return String.format("%.1f", Math.min(100, Math.max(0, publicPercent)));
    }

    public String getName() {
        return name;
    }

    public double getCount() {
        return count;
    }

    public double getMyPercent() {
        return myPercent;
    }

    public double getPublicPercent() {
        return publicPercent;
    }
}
