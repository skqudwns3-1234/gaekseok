<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  통계 (09_stats, FR-16). StatsServlet이 넘겨주는 값: stats(StatsPage) — DB를 읽었을 때만 / dbError
  막대는 08 리포트와 같은 CSS 폭(%)과 숫자. 폭 값은 DTO가 숫자로만 만든다.
  관객은 박스오피스 10위 안 관객의 합이다 — 극장 전체 관객이 아님을 화면에 적는다 (V4).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="통계" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp">
  <jsp:param name="menu" value="stats" />
</jsp:include>

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <c:choose>
      <c:when test="${dbError or stats.noData}">
        <h1 class="h4 fw-bold mb-3">통계</h1>
        <div class="gs-empty" id="emptyBox">
          <c:choose>
            <c:when test="${dbError}"><p class="fw-bold mb-1">DB에 연결할 수 없어요.</p><p class="mb-0">잠시 뒤 다시 시도해 주세요.</p></c:when>
            <c:otherwise><p class="fw-bold mb-1">아직 저장된 박스오피스가 없어요.</p><p class="mb-0">박스오피스를 받으면 여기에 월별 관객과 장르, 롱런 영화가 보여요.</p></c:otherwise>
          </c:choose>
        </div>
      </c:when>
      <c:otherwise>
        <div class="gs-stats-head">
          <div>
            <h1 class="h4 fw-bold mb-1">통계</h1>
            <p class="gs-sub mb-0" id="basis">박스오피스 10위 안 관객의 합이에요 — 극장 전체 관객이 아니에요. 저장된 자료 <c:out value="${stats.storedText}" /></p>
          </div>
          <form class="gs-find gs-stats-find" id="periodForm" method="get" action="${ctx}/stats">
            <div class="gs-find-item">
              <label for="month">기간</label>
              <select id="month" name="month" class="form-select gs-field">
                <option value="">전체 기간</option>
                <c:forEach var="m" items="${stats.months}"><c:if test="${not m.missing}"><option value="${m.value}"<c:if test="${m.value eq stats.monthValue}"> selected</c:if>>${m.month.year}년 ${m.month.monthValue}월</option></c:if></c:forEach>
              </select>
            </div>
            <button type="submit" class="gs-btn-primary">보기</button>
          </form>
        </div>
        <c:if test="${not empty stats.notice}"><p class="gs-notice" role="status" id="notice"><c:out value="${stats.notice}" /></p></c:if>

        <div class="gs-cols">
          <section aria-labelledby="monthTitle">
            <div class="gs-top-head"><h2 id="monthTitle">월별 관객</h2><span class="gs-sub">단위: 명</span></div>
            <table class="gs-rank gs-month" id="monthTable">
              <caption class="visually-hidden">월별 박스오피스 10위 안 관객 합</caption>
              <thead><tr><th scope="col">월</th><th scope="col"><span class="visually-hidden">막대</span></th><th scope="col" class="r">관객</th><th scope="col" class="r">자료</th></tr></thead>
              <tbody>
                <c:forEach var="m" items="${stats.months}">
                  <tr<c:if test="${m.value eq stats.monthValue}"> class="on"</c:if>>
                    <th scope="row">${m.label}</th>
                    <td class="gs-bars" aria-hidden="true"><span class="gs-bar me" style="width:${m.widthText}%"></span></td>
                    <td class="r"><c:choose><c:when test="${m.missing}"><span class="gs-sub">—</span></c:when><c:otherwise><b>${m.audienceText}</b>명</c:otherwise></c:choose></td>
                    <td class="r gs-sub">${m.daysText}</td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </section>
          <section class="gs-side-list" aria-labelledby="genreTitle" id="genres">
            <h2 class="gs-section-title" id="genreTitle">장르 점유율 · <c:out value="${stats.periodText}" /></h2>
            <ul>
              <c:forEach var="g" items="${stats.genres}"><li><span><c:out value="${g.name}" /></span><span class="gs-bars one" aria-hidden="true"><span class="gs-bar me" style="width:${g.publicWidth}%"></span></span><b>${g.publicRounded}%</b></li></c:forEach>
            </ul>
            <p class="gs-sub">장르가 여러 개인 영화는 관객을 장르 수로 나눠 더했어요</p>
          </section>
        </div>

        <section class="mt-4" aria-labelledby="longTitle">
          <div class="gs-top-head"><h2 id="longTitle">롱런 TOP 10 · <c:out value="${stats.periodText}" /></h2><span class="gs-sub">10위 안에 있던 날 수</span></div>
          <table class="gs-rank" id="longTable">
            <caption class="visually-hidden">10위 안에 오래 있던 영화</caption>
            <thead><tr><th scope="col" class="rk">순위</th><th scope="col">영화</th><th scope="col" class="r">10위 안</th><th scope="col" class="r lg">누적 관객</th></tr></thead>
            <tbody>
              <c:forEach var="r" items="${stats.longRuns}" varStatus="st">
                <tr>
                  <td class="rk"><b>${st.count}</b></td>
                  <td class="gs-cell-link"><a class="gs-ttl stretched-link" href="${ctx}/movies/detail?code=${r.movieCd}"><c:out value="${r.movieNm}" /></a> <span class="gs-year">(<c:out value="${r.yearText}" />)</span><c:if test="${r.reissue}"> <span class="gs-tag">재개봉</span></c:if>
                    <div class="gs-sub"><c:out value="${r.rangeText}" /><c:if test="${r.before}"> · ${stats.firstShort} 전부터 10위 안</c:if></div></td>
                  <td class="r"><b>${r.days}일</b></td>
                  <td class="r lg">${r.audiAccText}</td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
          <p class="gs-legend">같은 일수면 누적 관객이 많은 순 · 누적 관객은 10위 안에 있던 마지막 날까지의 값<c:if test="${stats.anyReissue}">(재개봉작은 첫 개봉 때 포함)</c:if><c:if test="${stats.anyBefore}"> · "${stats.firstShort} 전부터"는 저장을 시작한 날 이미 10위 안이라 그 앞의 일수를 몰라요</c:if></p>
        </section>
      </c:otherwise>
    </c:choose>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
