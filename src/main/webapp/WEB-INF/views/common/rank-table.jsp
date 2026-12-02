<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  순위표 조각 (02_boxoffice) — 홈과 날짜별이 같이 쓴다. request의 box(BoxOfficePage)를 읽는다.
  좁은 화면에서는 누적·스크린 칸(.lg)을 숨기고 같은 값을 작은 글자(.sm)로 보여 준다.
  제목을 누르면 영화 상세로 간다 (03). 비교 담기는 06에서 넣는다.
--%>
<table class="gs-rank" id="rankTable">
  <caption class="visually-hidden"><c:out value="${box.dateText}" /> 박스오피스 순위</caption>
  <thead>
    <tr>
      <th scope="col" class="rk">순위</th><th scope="col">영화</th>
      <th scope="col" class="r">그날 관객</th><th scope="col" class="r lg">누적 관객</th><th scope="col" class="r lg">스크린</th>
    </tr>
  </thead>
  <tbody>
    <c:forEach var="row" items="${box.rows}">
      <tr>
        <td class="rk">
          <b>${row.rank}</b>
          <c:if test="${row.tied}"><span class="gs-tie">공동</span></c:if>
          <span class="gs-chg ${row.changeKind}"><span aria-hidden="true"><c:out value="${row.changeText}" /></span><span class="visually-hidden"><c:out value="${row.changeLabel}" /></span></span>
        </td>
        <td class="gs-cell-link">
          <a class="gs-ttl stretched-link" href="${pageContext.request.contextPath}/movies/detail?code=${row.movieCd}"><c:out value="${row.movieNm}" /></a>
          <c:if test="${row.comeback}"><span class="gs-tag purple">역주행</span></c:if>
          <c:if test="${row.reissue}"><span class="gs-tag">재개봉</span></c:if>
          <div class="gs-sub"><c:out value="${row.openText}" /> · <c:out value="${row.dayText}" /></div>
          <div class="gs-sub sm">스크린 <c:out value="${row.scrnCntText}" /></div>
        </td>
        <td class="r"><span class="num"><c:out value="${row.audiCntText}" /></span><div class="gs-sub sm">누적 <c:out value="${row.audiAccText}" /></div></td>
        <td class="r lg"><c:out value="${row.audiAccText}" /></td>
        <td class="r lg"><c:out value="${row.scrnCntText}" /></td>
      </tr>
    </c:forEach>
  </tbody>
</table>
<p class="gs-legend">단위: 명, 개 · <span class="gs-chg up inline">▲</span> 오름 · <span class="gs-chg down inline">▼</span> 내림 · <span class="gs-chg new inline">NEW</span> 전날 순위에 없던 영화<c:if test="${box.anyComeback}"> · <span class="gs-tag purple">역주행</span> 개봉 15일차~1년, 관객이 늘고 2계단 이상 올라 5위 안</c:if><c:if test="${box.anyReissue}"> · <span class="gs-tag">재개봉</span> 이번 재개봉에서 처음 10위에 든 날부터 셈</c:if></p>
