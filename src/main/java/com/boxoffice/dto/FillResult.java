package com.boxoffice.dto;

/** 없는 날짜를 받아 보려 한 결과 (02_boxoffice, FR-02). 화면 문구는 BoxOfficeService가 정한다 */
public enum FillResult {

    /** 이미 저장돼 있어 부르지 않음 */
    ALREADY,
    /** 방금 받아 저장함 */
    SAVED,
    /** 다른 수집이 도는 중이라 부르지 않음 (BR-17) */
    BUSY,
    /** 조금 전에 실패해서 잠시 쉬는 중이라 부르지 않음 (E3) */
    WAITING,
    /** 불렀지만 받지 못함 */
    FAILED,
    /** 받을 수 있는 날짜가 아님 (BR-02·03) */
    OUT_OF_RANGE;

    /** 지금 그 날짜가 DB에 있는가 */
    public boolean isStored() {
        return this == ALREADY || this == SAVED;
    }
}
