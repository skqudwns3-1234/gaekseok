package com.boxoffice.dto;

import java.util.ArrayList;
import java.util.List;

/** 홈의 "곧 내려갈 수 있는 찜한 영화" 카드 (07_ending-alert, AC-05-2). 종료 임박인 것만 담는다 */
public class EndingAlerts {

    /** 홈에 보이는 수 (Z8) */
    public static final int MAX = 3;

    private List<WishRow> items = new ArrayList<>();  // 급한 순, 많아야 MAX편
    private int total;  // 종료 임박 전체 수 — 제목 옆 숫자
    private String basisText = "";  // 12.01 박스오피스 기준
    private String staleText = "";  // 오래된 자료일 때만

    /** 홈에 다 못 보여 "모두 보기"가 필요한가 */
    public boolean isMore() {
        return total > items.size();
    }

    public List<WishRow> getItems() {
        return items;
    }

    public void setItems(List<WishRow> items) {
        this.items = items;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public String getBasisText() {
        return basisText;
    }

    public void setBasisText(String basisText) {
        this.basisText = basisText;
    }

    public String getStaleText() {
        return staleText;
    }

    public void setStaleText(String staleText) {
        this.staleText = staleText;
    }
}
