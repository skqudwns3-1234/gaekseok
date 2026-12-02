package com.boxoffice.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * KOBIS 인증키를 읽는 도구 (01_collect). DBUtil과 같은 방식 — api.properties(Git 제외)를 처음 쓰일 때 한 번 읽는다.
 * 문제가 있어도 예외를 던지지 않고 getSetupError()로 알린다. 키 값은 어떤 메시지에도 넣지 않는다.
 */
public class ApiConfig {

    private static final String CONFIG_FILE = "api.properties";
    private static final char BOM = 0xFEFF;

    private static String kobisKey;
    private static final String setupError;

    static {
        setupError = init();
    }

    private ApiConfig() {
    }

    private static String init() {
        Properties props = new Properties();
        try (InputStream in = ApiConfig.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                return "api.properties 파일이 없습니다";
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            if (!text.isEmpty() && text.charAt(0) == BOM) {
                text = text.substring(1);
            }
            props.load(new StringReader(text));
        } catch (IOException | IllegalArgumentException e) {
            // IllegalArgumentException은 값에 잘못된 유니코드 표기가 있을 때. 원래 메시지는 넘기지 않는다
            return "api.properties 파일을 읽을 수 없습니다";
        }
        String value = props.getProperty("kobis.key");
        if (value == null || value.isBlank()) {
            return "api.properties 의 kobis.key 가 없거나 비어 있습니다";
        }
        kobisKey = value.trim();
        return null;
    }

    /** 문제가 없으면 null */
    public static String getSetupError() {
        return setupError;
    }

    public static String getKobisKey() {
        return kobisKey;
    }
}
