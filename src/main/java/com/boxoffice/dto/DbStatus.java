package com.boxoffice.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DB 연결 상태 (0-5 연결 확인 화면).
 * DAO가 채우고, Servlet이 request에 담아 JSP로 넘긴다. JSP는 getter 이름으로 읽는다 (${status.databaseName}).
 */
public class DbStatus {

    private String databaseName;  // DATABASE()
    private String version;       // VERSION()
    private String dbTime;        // NOW()를 SQL에서 'yyyy-MM-dd HH:mm:ss' 문자열로 (EL에 'T'가 붙지 않게)
    private List<TableInfo> tables = new ArrayList<>();

    public String getDatabaseName() {
        return databaseName;
    }

    public void setDatabaseName(String databaseName) {
        this.databaseName = databaseName;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getDbTime() {
        return dbTime;
    }

    public void setDbTime(String dbTime) {
        this.dbTime = dbTime;
    }

    public List<TableInfo> getTables() {
        return tables;
    }

    public void setTables(List<TableInfo> tables) {
        this.tables = tables;
    }

    /** 표 수 — JSP에서 ${status.tableCount}로 읽는다 */
    public int getTableCount() {
        return tables.size();
    }
}
