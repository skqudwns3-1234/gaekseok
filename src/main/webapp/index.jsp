<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- 임시 실행 확인용 (0-2). 0-5에서 실제 화면(Servlet → WEB-INF/views)으로 바꾼다 --%>
<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="UTF-8">
<title>객석 — 실행 확인</title>
</head>
<body>
    <h1><c:out value="객석 — Tomcat 실행 확인" /></h1>
    <p>서버: <c:out value="${pageContext.servletContext.serverInfo}" /></p>
    <p>주소 앞부분: <c:out value="${pageContext.request.contextPath}" /></p>
</body>
</html>
