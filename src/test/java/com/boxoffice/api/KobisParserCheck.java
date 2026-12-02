package com.boxoffice.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import org.json.JSONArray;
import org.json.JSONObject;

import com.boxoffice.dto.DailyBoxOffice;
import com.boxoffice.dto.Movie;

/**
 * KOBIS 파싱·호출 실패 확인 (01_collect). Eclipse에서 Run As → Java Application.
 * 저장해 둔 샘플 응답(src/test/resources/kobis)을 조금씩 망가뜨려 본다. DB는 쓰지 않는다.
 * 호출 실패는 가짜 키로만 일으키고, 메시지에 그 키가 나오지 않는지 본다 (X1).
 */
public class KobisParserCheck {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 22);
    private static final String FAKE_KEY = "FAKEKEY0000000000000000000000000";
    private static int failures = 0;

    public static void main(String[] args) throws Exception {
        String daily = read("/kobis/daily_20261122.json");
        String movie = read("/kobis/movie_20247221.json");

        List<DailyBoxOffice> rows = KobisParser.parseDaily(new JSONObject(daily), DAY);
        check("정상 10줄", rows.size() == 10 && rows.get(0).getRank() == 1 && rows.get(0).getMovieCd().equals("20247221"));
        check("매출은 long", rows.get(0).getSalesAcc() > Integer.MAX_VALUE);
        check("개봉일 2026-11-18 형식", LocalDate.of(2026, 11, 18).equals(rows.get(0).getOpenDt()));

        dailyFails("X6 빈 목록", daily, list -> list.clear());
        dailyFails("X6 9줄", daily, list -> list.remove(9));
        dailyFails("X7 필드 누락", daily, list -> list.getJSONObject(4).remove("audiCnt"));
        dailyFails("X7 빈 값", daily, list -> list.getJSONObject(4).put("scrnCnt", " "));
        dailyFails("X7 숫자 아님", daily, list -> list.getJSONObject(9).put("audiAcc", "많음"));
        dailyFails("X7 음수", daily, list -> list.getJSONObject(9).put("audiCnt", "-1"));
        dailyFails("X7 7자리 코드", daily, list -> list.getJSONObject(0).put("movieCd", "2024722"));
        dailyFails("X7 순위 11", daily, list -> list.getJSONObject(9).put("rank", "11"));
        dailyFails("Y7 같은 영화 두 번", daily, list -> list.getJSONObject(9).put("movieCd", list.getJSONObject(0).getString("movieCd")));
        JSONObject tied = new JSONObject(daily);
        list(tied).getJSONObject(2).put("rank", "2");
        List<DailyBoxOffice> tiedRows = KobisParser.parseDaily(tied, DAY);
        check("E08 공동 2위는 저장할 수 있음", tiedRows.get(1).getRank() == 2 && tiedRows.get(2).getRank() == 2);
        dailyFails("X7 NEW/OLD 아님", daily, list -> list.getJSONObject(0).put("rankOldAndNew", "new"));
        dailyFails("X7 없는 날짜", daily, list -> list.getJSONObject(0).put("openDt", "2026-02-30"));
        throwsData("X7 다른 날짜의 응답", () -> KobisParser.parseDaily(new JSONObject(daily), DAY.plusDays(1)));
        throwsData("X7 루트 없음", () -> KobisParser.parseDaily(new JSONObject("{}"), DAY));

        JSONObject spaces = new JSONObject(daily);
        JSONObject first = list(spaces).getJSONObject(0);
        first.put("movieNm", "석류의 빛깔 ").put("openDt", " ").put("salesAmt", JSONObject.NULL);
        DailyBoxOffice row = KobisParser.parseDaily(spaces, DAY).get(0);
        check("X8 공백 제거·빈 개봉일 NULL", row.getMovieNm().equals("석류의 빛깔") && row.getOpenDt() == null && row.getSalesAmt() == null);

        Movie m = KobisParser.parseMovie(new JSONObject(movie), "20247221");
        check("상세 개봉일 20261118 형식", LocalDate.of(2026, 11, 18).equals(m.getOpenDt()));
        check("상세 장르·국가", m.getGenres().size() >= 1 && m.getNations().size() >= 1);
        JSONObject dup = new JSONObject(movie);
        JSONObject info = dup.getJSONObject("movieInfoResult").getJSONObject("movieInfo");
        info.put("genres", new JSONArray("[{\"genreNm\":\"드라마\"},{\"genreNm\":\"코미디 \"},{\"genreNm\":\"드라마\"}]"));
        info.put("directors", new JSONArray());
        Movie d = KobisParser.parseMovie(dup, "20247221");
        check("겹친 장르 거르기·순서·감독 0명", d.getGenres().equals(List.of("드라마", "코미디")) && d.getDirectors().isEmpty());
        for (String wrong : new String[] {"20260230", "20251301", "20260000", "abc"}) {
            JSONObject badDate = new JSONObject(movie);
            badDate.getJSONObject("movieInfoResult").getJSONObject("movieInfo").put("openDt", wrong);
            Movie b = KobisParser.parseMovie(badDate, "20247221");
            check("R3 상세 개봉일 " + wrong + " → 비우고 나머지는 살림", b.getOpenDt() == null && !b.getGenres().isEmpty());
        }
        dailyFails("R3 박스오피스 개봉일 20260230", daily, list -> list.getJSONObject(0).put("openDt", "20260230"));
        JSONObject nulls = new JSONObject(movie);
        JSONObject nullInfo = nulls.getJSONObject("movieInfoResult").getJSONObject("movieInfo");
        for (String name : nullInfo.keySet().toArray(new String[0])) {
            nullInfo.put(name, JSONObject.NULL);
        }
        throwsData("X9 상세 값이 모두 null", () -> KobisParser.parseMovie(nulls, "20247221"));

        // 호출 실패 (가짜 키)
        String real = "https://www.kobis.or.kr/kobisopenapi/webservice/rest";
        callFails("X2 키 오류", new Client(real, FAKE_KEY), KobisException.Kind.KEY);
        callFails("X1 없는 주소(404)", new Client(real + "/nope", FAKE_KEY), KobisException.Kind.NETWORK);
        callFails("X3 없는 서버", new Client("https://no-such-host.invalid", FAKE_KEY), KobisException.Kind.NETWORK);
        callFails("X3 응답 없는 서버", new Client("https://10.255.255.1", FAKE_KEY), KobisException.Kind.NETWORK);
        callFails("X1 주소 모양이 잘못됨", new Client("https://bad host", FAKE_KEY), KobisException.Kind.NETWORK);
        callFails("X18 키 없음", new Client(real, null), KobisException.Kind.CONFIG);
        callFails("X5 모르는 faultInfo", new Body("{\"faultInfo\":{\"message\":\"x\",\"errorCode\":\"329999\"}}"), KobisException.Kind.FAULT);
        callFails("JSON 아님", new Body("<html>점검 중</html>"), KobisException.Kind.DATA);

        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    /** 주소·키를 바꿔 부르는 클라이언트 */
    private static class Client extends KobisClient {
        Client(String baseUrl, String key) {
            super(baseUrl, key);
        }
    }

    /** 정해진 본문을 돌려주는 클라이언트 */
    private static class Body extends KobisClient {
        private final String body;

        Body(String body) {
            super("https://example.invalid", FAKE_KEY);
            this.body = body;
        }

        @Override
        protected String fetch(String path, String name, String value) {
            return body;
        }
    }

    private interface Action {
        void run() throws Exception;
    }

    private static void dailyFails(String name, String json, Consumer<JSONArray> breakIt) {
        JSONObject o = new JSONObject(json);
        breakIt.accept(list(o));
        throwsData(name, () -> KobisParser.parseDaily(o, DAY));
    }

    private static JSONArray list(JSONObject o) {
        return o.getJSONObject("boxOfficeResult").getJSONArray("dailyBoxOfficeList");
    }

    private static void throwsData(String name, Action action) {
        try {
            action.run();
            check(name + " — 예외가 나야 함", false);
        } catch (KobisException e) {
            check(name + " → " + e.getMessage(), e.getKind() == KobisException.Kind.DATA);
        } catch (Exception e) {
            check(name + " — 다른 예외 " + e.getClass().getSimpleName(), false);
        }
    }

    private static void callFails(String name, KobisClient client, KobisException.Kind kind) {
        long start = System.nanoTime();
        try {
            client.getDailyBoxOffice(DAY);
            check(name + " — 예외가 나야 함", false);
        } catch (KobisException e) {
            java.io.StringWriter trace = new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(trace));
            boolean noKey = !trace.toString().contains(FAKE_KEY) && e.getCause() == null;
            check(name + " → " + e.getMessage() + " (" + (System.nanoTime() - start) / 1_000_000 + "ms)", noKey && e.getKind() == kind);
        }
    }

    private static String read(String path) throws IOException {
        try (InputStream in = KobisParserCheck.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("샘플 응답이 없음: src/test/resources" + path
                        + " (KOBIS 응답 원본은 Git에 올리지 않으므로 다른 PC에서는 한 번 받아 저장해야 함)");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
