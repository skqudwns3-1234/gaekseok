<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  전날과 달라진 순위 조각 (02_boxoffice, FR-17) — request의 box(BoxOfficePage)를 읽는다.
  받는 값(jsp:param): heading — 제목. 전날 자료가 있을 때(box.comparable)만 끼운다.
--%>
<section class="gs-section" aria-labelledby="changeTitle" id="rankChanges">
  <h2 class="gs-section-title" id="changeTitle"><c:out value="${param.heading}" /></h2>
  <dl class="gs-changes">
    <div>
      <dt>새로 진입</dt>
      <dd>
        <c:choose>
          <c:when test="${empty box.entered}"><span class="gs-sub">없음</span></c:when>
          <c:otherwise>
            <ul><c:forEach var="row" items="${box.entered}"><li><a class="gs-ttl stretched-link" href="${pageContext.request.contextPath}/movies/detail?code=${row.movieCd}"><c:out value="${row.movieNm}" /></a> <span class="gs-sub">${row.rank}위</span></li></c:forEach></ul>
          </c:otherwise>
        </c:choose>
      </dd>
    </div>
    <div>
      <dt>10위 밖으로</dt>
      <dd>
        <c:choose>
          <c:when test="${empty box.left}"><span class="gs-sub">없음</span></c:when>
          <c:otherwise>
            <ul><c:forEach var="row" items="${box.left}"><li><a class="gs-ttl stretched-link" href="${pageContext.request.contextPath}/movies/detail?code=${row.movieCd}"><c:out value="${row.movieNm}" /></a> <span class="gs-sub">전날 ${row.rank}위</span></li></c:forEach></ul>
          </c:otherwise>
        </c:choose>
      </dd>
    </div>
  </dl>
</section>
