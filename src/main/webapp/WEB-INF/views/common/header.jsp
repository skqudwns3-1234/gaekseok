<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  공통 머리 (0-4): <!DOCTYPE>부터 <body>를 여는 곳까지. footer.jsp가 </body></html>로 닫는다.
  사용:
    <jsp:include page="/WEB-INF/views/common/header.jsp">
      <jsp:param name="title" value="화면 이름" />
    </jsp:include>
  본문은 <main class="flex-grow-1">로 감싸면 내용이 짧아도 푸터가 화면 아래에 붙는다.
--%>
<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title><c:choose><c:when test="${not empty param.title}"><c:out value="${param.title}" /> — 객석</c:when><c:otherwise>객석</c:otherwise></c:choose></title>
<link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/favicon.svg">
<link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css">
<link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
<link rel="stylesheet" href="https://cdn.jsdelivr.net/gh/orioncactus/pretendard@v1.3.9/dist/web/static/pretendard-dynamic-subset.min.css">
<%-- CSS를 고치면 v 값을 바꾼다 — 안 바꾸면 브라우저가 저장해 둔 옛 파일을 쓴다 (01_collect에서 겪음) --%>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/gaekseok.css?v=1202e">
</head>
<body class="d-flex flex-column min-vh-100">
