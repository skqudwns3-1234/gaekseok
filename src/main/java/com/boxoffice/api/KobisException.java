package com.boxoffice.api;

/**
 * KOBIS 호출 실패 (01_collect). 실패의 종류와 우리가 정한 문구만 담는다.
 *
 * 원래 예외를 원인(cause)으로 넘기지 않는다 — HttpURLConnection이 404 때 던지는 FileNotFoundException의 메시지에는
 * 인증키가 든 주소 전체가 들어 있어서, 로그에 남기는 순간 키가 새어 나간다 (X1, 2026-11-30 실측).
 */
public class KobisException extends Exception {

    private static final long serialVersionUID = 1L;

    /** CONFIG 키 파일 문제 · KEY 키 오류 · FAULT 그 밖의 faultInfo(호출 제한 포함) · NETWORK 연결·시간·HTTP 상태 · DATA 응답 내용 */
    public enum Kind { CONFIG, KEY, FAULT, NETWORK, DATA }

    private final Kind kind;

    public KobisException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }

    /** 다음 날짜를 불러도 똑같이 실패할 문제인가 — 그러면 수집을 바로 멈춘다 (EX-01·03) */
    public boolean isFatal() {
        return kind == Kind.CONFIG || kind == Kind.KEY || kind == Kind.FAULT;
    }
}
