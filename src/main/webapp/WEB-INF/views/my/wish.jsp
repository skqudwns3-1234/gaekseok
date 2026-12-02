<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  보고 싶은 영화 (05_watch-wish, FR-13). WishServlet이 넘겨주는 값:
    wishes(WishRow 목록, 종료 임박 단계·이유 포함 — 07) · wishBasis · wishStale — DB를 읽었을 때만 / dbError / myFlash
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="보고 싶은 영화" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <div class="gs-my-head"><h1 class="h4 fw-bold">보고 싶은 영화</h1></div>
    <nav class="gs-tabs gs-my-tabs" aria-label="내 영화">
      <a href="${ctx}/my/watched">관람 기록</a>
      <a href="${ctx}/my/wish" class="on" aria-current="page">보고 싶은 영화</a>
      <a href="${ctx}/my/report">취향 리포트</a>
    </nav>
    <%-- requestScope — 이름만 적으면 세션에 남은 것까지 찾아, 못 읽었을 때도 보이고 지워지지 않는다 --%>
    <c:if test="${not empty requestScope.myFlash}"><div class="gs-notice gs-undo" role="status" id="flash"><p><c:out value="${requestScope.myFlash}" /></p><c:if test="${not empty requestScope.myUndo}"><form method="post" action="${ctx}/my/wish" data-lock-once><input type="hidden" name="action" value="add"><input type="hidden" name="code" value="<c:out value='${requestScope.myUndo}' />"><input type="hidden" name="from" value="list"><button type="submit">다시 담기</button></form></c:if></div></c:if>
    <c:choose>
      <c:when test="${dbError}">
        <div class="gs-empty" id="emptyBox">
          <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
          <p class="mb-0">잠시 뒤 다시 시도해 주세요.</p>
        </div>
      </c:when>
      <c:when test="${empty wishes}">
        <div class="gs-empty" id="emptyBox">
          <p class="fw-bold mb-1">아직 담은 영화가 없어요.</p>
          <p class="mb-0">영화 상세에서 [보고 싶어요]를 누르면 여기에 모여요. <a href="${ctx}/movies">영화 찾기</a></p>
        </div>
      </c:when>
      <c:otherwise>
        <div class="gs-top-head"><h2 id="count">${wishes.size()}편</h2><span class="gs-sub">경고 먼저, 그 안은 최근에 담은 순 · <c:out value="${wishBasis}" /><c:if test="${not empty wishStale}"> · <c:out value="${wishStale}" /></c:if></span></div>
        <table class="gs-rank gs-wish" id="wishTable" role="table">
          <caption class="visually-hidden">보고 싶은 영화</caption>
          <thead role="rowgroup">
            <tr role="row"><th scope="col" role="columnheader">영화</th><th scope="col" role="columnheader" class="lg">개봉일</th><th scope="col" role="columnheader" class="r lg">누적 관객</th><th scope="col" role="columnheader"><span class="visually-hidden">기록하기·빼기</span></th></tr>
          </thead>
          <tbody role="rowgroup">
            <c:forEach var="row" items="${wishes}">
              <tr role="row">
                <td role="cell"><a class="gs-ttl" href="${ctx}/movies/detail?code=${row.movieCd}"><c:out value="${row.movieNm}" /></a> <span class="gs-year">(<c:out value="${row.yearText}" />)</span><div class="gs-sub"><c:choose><c:when test="${row.level eq 'SOON'}"><span class="gs-flag">종료 임박</span> </c:when><c:when test="${row.level eq 'GONE'}"><span class="gs-flag line">내려갔을 수 있어요</span> </c:when></c:choose><c:out value="${row.reason}" /></div></td>
                <td role="cell" class="lg gs-date"><c:out value="${row.openText}" /></td>
                <td role="cell" class="r lg"><c:out value="${row.audiAccText}" /></td>
                <td role="cell" class="r"><div class="gs-acts"><a href="${ctx}/my/watched/edit?code=${row.movieCd}">기록하기<span class="visually-hidden"> — <c:out value="${row.movieNm}" /></span></a><form method="post" action="${ctx}/my/wish" data-lock-once><input type="hidden" name="action" value="remove"><input type="hidden" name="code" value="${row.movieCd}"><input type="hidden" name="from" value="list"><button type="submit">빼기<span class="visually-hidden"> — <c:out value="${row.movieNm}" /></span></button></form></div></td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
        <p class="gs-legend">단위: 명 · 누적 관객은 10위 안에 있던 마지막 날까지의 값</p>
        <p class="gs-legend" id="flagLegend"><span class="gs-flag">종료 임박</span> 스크린이 7일 전 같은 요일보다 절반 넘게 줄었거나 10위 밖으로 나간 지 14일 안 · <span class="gs-flag line">내려갔을 수 있어요</span> 10위 밖 15일 넘음</p>
      </c:otherwise>
    </c:choose>
    <script src="${ctx}/assets/js/form-lock.js?v=1201a"></script>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
