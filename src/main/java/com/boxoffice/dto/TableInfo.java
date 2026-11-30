package com.boxoffice.dto;

/**
 * DB 표 하나의 이름과 한글 설명 (0-5 연결 확인 화면).
 * information_schema.TABLES 한 줄을 담는다.
 */
public class TableInfo {

    private String name;     // TABLE_NAME
    private String comment;  // TABLE_COMMENT (001_init.sql에서 단 한글 설명)

    public TableInfo() {
    }

    public TableInfo(String name, String comment) {
        this.name = name;
        this.comment = comment;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
