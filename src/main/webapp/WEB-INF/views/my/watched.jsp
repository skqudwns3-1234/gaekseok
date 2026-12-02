<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  관람 기록 목록 (05_watch-wish, FR-12·18). WatchListServlet이 넘겨주는 값:
    watch(WatchPage) — DB를 읽었을 때만 / dbError / myFlash — 저장·수정·삭제 뒤 한 번만 보일 안내
  모바일에서는 표의 줄을 칸 나누기(grid)로 바꾸므로 role을 적어 표라는 뜻이 남게 한다.
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="관람 기록" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <div class="gs-my-head"><h1 class="h4 fw-bold">관람 기록</h1><c:if test="${not empty watch.rows}"><a class="gs-btn-primary" href="${ctx}/my/watched/edit">기록하기</a></c:if></div>
    <nav class="gs-tabs gs-my-tabs" aria-label="내 영화">
      <a href="${ctx}/my/watched" class="on" aria-current="page">관람 기록</a>
      <a href="${ctx}/my/wish">보고 싶은 영화</a>
      <a href="${ctx}/my/report">취향 리포트</a>
    </nav>
    <%-- requestScope — 이름만 적으면 세션에 남은 것까지 찾아, 못 읽었을 때도 보이고 지워지지 않는다 --%>
    <c:if test="${not empty requestScope.myFlash}"><p class="gs-notice" role="status" id="flash"><c:out value="${requestScope.myFlash}" /></p></c:if>
    <c:choose>
      <c:when test="${dbError}">
        <div class="gs-empty" id="emptyBox">
          <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
          <p class="mb-0">잠시 뒤 다시 시도해 주세요.</p>
        </div>
      </c:when>
      <c:when test="${empty watch.rows}">
        <div class="gs-empty" id="emptyBox">
          <p class="fw-bold mb-1">아직 기록이 없어요.</p>
          <p class="mb-0">본 영화의 관람일과 평점을 남겨 보세요. <a href="${ctx}/my/watched/edit">기록하기</a></p>
        </div>
      </c:when>
      <c:otherwise>
        <div class="gs-top-head"><h2 id="count">${watch.total}회 · ${watch.movies}편</h2><span class="gs-sub">관람일 최근순</span></div>
        <table class="gs-rank gs-watch" id="watchTable" role="table">
          <caption class="visually-hidden">내 관람 기록</caption>
          <thead role="rowgroup">
            <tr role="row"><th scope="col" role="columnheader">관람일</th><th scope="col" role="columnheader">영화</th><th scope="col" role="columnheader" class="r">평점</th><th scope="col" role="columnheader"><span class="visually-hidden">수정·삭제</span></th></tr>
          </thead>
          <tbody role="rowgroup">
            <c:forEach var="row" items="${watch.rows}">
              <tr role="row">
                <td role="cell" class="gs-date"><c:out value="${row.watchedText}" /><div class="gs-sub"><c:out value="${row.whenText}" /></div></td>
                <td role="cell"><a class="gs-ttl" href="${ctx}/movies/detail?code=${row.movieCd}"><c:out value="${row.movieNm}" /></a> <span class="gs-year">(<c:out value="${row.yearText}" />)</span><c:if test="${not empty row.review}"><p class="gs-review"><c:out value="${row.review}" /></p></c:if></td>
                <td role="cell" class="r"><b class="num"><c:out value="${row.rating}" /></b></td>
                <td role="cell" class="r"><div class="gs-acts"><a href="${ctx}/my/watched/edit?id=${row.recordId}<c:if test="${watch.page gt 1}">&amp;page=${watch.page}</c:if>">수정<span class="visually-hidden"> — <c:out value="${row.movieNm}" /> <c:out value="${row.watchedText}" /></span></a><a href="${ctx}/my/watched/delete?id=${row.recordId}<c:if test="${watch.page gt 1}">&amp;page=${watch.page}</c:if>">삭제<span class="visually-hidden"> — <c:out value="${row.movieNm}" /> <c:out value="${row.watchedText}" /></span></a></div></td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
        <p class="gs-legend">순위는 관람한 날의 박스오피스예요. 재개봉작은 그날 10위 안일 때만 며칠째인지 나와요.</p>
        <c:if test="${watch.lastPage gt 1}">
          <nav aria-label="쪽 번호" id="pages">
            <ul class="gs-pages">
              <c:if test="${watch.page gt 1}"><li><a href="${ctx}/my/watched?page=${watch.page - 1}" rel="prev">‹ 이전</a></li></c:if>
              <c:forEach var="p" items="${watch.pages}">
                <c:choose>
                  <c:when test="${p eq 0}"><li><span aria-hidden="true">…</span></li></c:when>
                  <c:when test="${p eq watch.page}"><li><span class="on" aria-current="page">${p}</span></li></c:when>
                  <c:otherwise><li><a href="${ctx}/my/watched?page=${p}">${p}</a></li></c:otherwise>
                </c:choose>
              </c:forEach>
              <c:if test="${watch.page lt watch.lastPage}"><li><a href="${ctx}/my/watched?page=${watch.page + 1}" rel="next">다음 ›</a></li></c:if>
            </ul>
          </nav>
        </c:if>
      </c:otherwise>
    </c:choose>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
