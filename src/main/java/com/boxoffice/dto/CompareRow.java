package com.boxoffice.dto;

import java.util.ArrayList;
import java.util.List;

/** 비교 표 한 줄 (06_compare) — "7일차" 또는 "100만" 한 줄에 영화마다 칸 하나 */
public class CompareRow {

    private final String label;
    private final List<Cell> cells = new ArrayList<>();

    public CompareRow(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public List<Cell> getCells() {
        return cells;
    }

    /** 칸 하나. 값이 없으면 value가 null이고 text가 그 이유(아직·10위 밖·자료 없음)다 */
    public static class Cell {

        private final Integer value;
        private final String text;
        private final String sub;  // 작은 글자. 없으면 null
        private boolean best;

        public Cell(Integer value, String text, String sub) {
            this.value = value;
            this.text = text;
            this.sub = sub;
        }

        /** 차트가 읽는 값. 없으면 빈 글자 */
        public String getData() {
            return value == null ? "" : value.toString();
        }

        /** EL에서 empty는 예약어라 ${cell.empty}로 쓸 수 없어 none으로 둔다 */
        public boolean isNone() {
            return value == null;
        }

        public Integer getValue() {
            return value;
        }

        public String getText() {
            return text;
        }

        public String getSub() {
            return sub;
        }

        public boolean isBest() {
            return best;
        }

        public void setBest(boolean best) {
            this.best = best;
        }
    }
}
