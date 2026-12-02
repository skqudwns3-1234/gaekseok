package com.boxoffice.api;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.json.JSONException;
import org.json.JSONObject;

import com.boxoffice.util.ApiConfig;

/**
 * KOBIS Open API를 부르고 JSON을 돌려준다 (01_collect, api-spec A1·A2).
 * 수업(DreamTour)의 HttpURLConnection + org.json 방식에 시간 제한·호출 간격·faultInfo 확인을 더했다.
 * 실패는 모두 KobisException으로만 나간다 (원래 예외 메시지에 인증키가 들어갈 수 있어 넘기지 않음).
 */
public class KobisClient {

    private static final String BASE_URL = "https://www.kobis.or.kr/kobisopenapi/webservice/rest";
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 10000;
    private static final int CALL_GAP_MS = 200;
    private static final String KEY_ERROR = "320010";
    private static final DateTimeFormatter COMPACT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final String baseUrl;
    private final String key;

    public KobisClient() {
        this(BASE_URL, ApiConfig.getKobisKey());
    }

    /** 확인용 — 다른 주소·키로 실패를 일으켜 볼 때 (src/test) */
    protected KobisClient(String baseUrl, String key) {
        this.baseUrl = baseUrl;
        this.key = key;
    }

    /** 그날 박스오피스 (A1) */
    public JSONObject getDailyBoxOffice(LocalDate day) throws KobisException {
        return call("/boxoffice/searchDailyBoxOfficeList.json", "targetDt", COMPACT.format(day));
    }

    /** 영화 상세 (A2) */
    public JSONObject getMovieInfo(String movieCd) throws KobisException {
        return call("/movie/searchMovieInfo.json", "movieCd", movieCd);
    }

    private JSONObject call(String path, String name, String value) throws KobisException {
        if (key == null) {
            String reason = ApiConfig.getSetupError();
            throw new KobisException(KobisException.Kind.CONFIG, reason == null ? "인증키가 없습니다" : reason);
        }
        return parse(fetch(path, name, value));
    }

    /** 주소를 만들어 부르고 본문을 돌려준다. 확인용 클래스가 저장한 샘플로 바꿔 끼울 수 있게 protected */
    protected String fetch(String path, String name, String value) throws KobisException {
        pause();
        try {
            String address = baseUrl + path
                    + "?key=" + URLEncoder.encode(key, StandardCharsets.UTF_8)
                    + "&" + name + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8);
            HttpURLConnection conn = (HttpURLConnection) new URI(address).toURL().openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            // 다른 서버로 돌려보내면 키가 그쪽으로 갈 수 있으므로 따라가지 않는다
            conn.setInstanceFollowRedirects(false);
            try {
                int status = conn.getResponseCode();
                if (status != HttpURLConnection.HTTP_OK) {
                    throw new KobisException(KobisException.Kind.NETWORK, "KOBIS 응답 상태 " + status);
                }
                try (InputStream in = conn.getInputStream()) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            } finally {
                conn.disconnect();
            }
        } catch (SocketTimeoutException e) {
            throw new KobisException(KobisException.Kind.NETWORK, "KOBIS 응답이 늦어 기다리다 멈춤");
        } catch (IOException | URISyntaxException | IllegalArgumentException e) {
            // e의 메시지에는 키가 든 주소가 들어 있을 수 있다 — 종류 이름만 쓴다
            throw new KobisException(KobisException.Kind.NETWORK,
                    "KOBIS에 연결하지 못함 " + e.getClass().getSimpleName());
        }
    }

    /** 오류도 HTTP 200으로 오므로 faultInfo부터 본다 (api-spec A0) */
    private JSONObject parse(String body) throws KobisException {
        JSONObject json;
        try {
            json = new JSONObject(body);
        } catch (JSONException e) {
            throw new KobisException(KobisException.Kind.DATA, "KOBIS 응답이 JSON이 아님");
        }
        JSONObject fault = json.optJSONObject("faultInfo");
        if (fault != null) {
            String code = fault.optString("errorCode", "");
            // 숫자가 아닌 값은 로그·화면에 옮기지 않는다
            String safeCode = code.matches("[0-9]{1,10}") ? code : "알 수 없음";
            if (KEY_ERROR.equals(code)) {
                throw new KobisException(KobisException.Kind.KEY, "API 키를 확인해 주세요 (오류 " + safeCode + ")");
            }
            throw new KobisException(KobisException.Kind.FAULT,
                    "KOBIS가 요청을 거절함 (오류 " + safeCode + ") — 하루 호출 제한이면 내일 이어서 받아 주세요");
        }
        return json;
    }

    /** 호출 사이 0.2초 (C5) */
    private void pause() throws KobisException {
        try {
            Thread.sleep(CALL_GAP_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new KobisException(KobisException.Kind.FAULT, "서버가 멈추는 중이라 수집을 그만둠");
        }
    }
}
