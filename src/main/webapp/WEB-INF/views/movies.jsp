<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  영화 찾기 (03_movies, FR-06). MovieListServlet이 넘겨주는 값:
    list(MovieListPage) — DB를 읽었을 때만 / dbError — 못 읽었을 때만
  조건은 모두 주소에 남는다 (GET) — 새로고침·공유해도 같은 결과 (AC-06-2).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="영화 찾기" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp">
  <jsp:param name="menu" value="movies" />
</jsp:include>

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <h1 class="h4 fw-bold mb-3">영화 찾기</h1>

    <c:choose>
      <c:when test="${dbError}">
        <div class="gs-empty" id="emptyBox">
          <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
          <p class="mb-0">잠시 뒤 다시 시도해 주세요.</p>
        </div>
      </c:when>
      <c:otherwise>
        <c:set var="s" value="${list.search}" />
        <form class="gs-find" id="findForm" method="get" action="${ctx}/movies">
          <div class="gs-find-item wide">
            <label for="q">제목</label>
            <input type="search" id="q" name="q" class="form-control gs-field" maxlength="100" placeholder="한글·영어 제목, 띄어쓰기 없이도" value="<c:out value='${s.q}' />">
          </div>
          <div class="gs-find-item">
            <label for="genre">장르</label>
            <select id="genre" name="genre" class="form-select gs-field">
              <option value="">전체</option>
              <c:forEach var="v" items="${list.genres}"><option<c:if test="${v eq s.genre}"> selected</c:if>><c:out value="${v}" /></option></c:forEach>
            </select>
          </div>
          <div class="gs-find-item">
            <label for="nation">국가</label>
            <select id="nation" name="nation" class="form-select gs-field">
              <option value="">전체</option>
              <c:forEach var="v" items="${list.nations}"><option<c:if test="${v eq s.nation}"> selected</c:if>><c:out value="${v}" /></option></c:forEach>
            </select>
          </div>
          <div class="gs-find-item">
            <label for="year">개봉연도</label>
            <select id="year" name="year" class="form-select gs-field">
              <option value="">전체</option>
              <c:forEach var="v" items="${list.years}"><option<c:if test="${v eq s.year}"> selected</c:if>><c:out value="${v}" /></option></c:forEach>
              <option value="none"<c:if test="${s.year eq 'none'}"> selected</c:if>>미상</option>
            </select>
          </div>
          <div class="gs-find-item">
            <label for="sort">정렬</label>
            <select id="sort" name="sort" class="form-select gs-field">
              <option value="acc">누적 관객순</option>
              <option value="open"<c:if test="${s.sort eq 'open'}"> selected</c:if>>최근 개봉순</option>
              <option value="rank"<c:if test="${s.sort eq 'rank'}"> selected</c:if>>최고 순위순</option>
            </select>
          </div>
          <button type="submit" class="gs-btn-primary">찾기</button>
        </form>

        <div class="gs-top-head">
          <h2 id="count">${list.total}편</h2>
          <c:choose>
            <c:when test="${s.filtered}"><a class="gs-more" href="${ctx}/movies">조건 지우기</a></c:when>
            <c:otherwise><span class="gs-sub">저장된 자료에서 10위 안에 든 적 있는 영화</span></c:otherwise>
          </c:choose>
        </div>

        <c:choose>
          <c:when test="${empty list.rows}">
            <div class="gs-empty" id="emptyBox">
              <p class="fw-bold mb-1">찾는 영화가 없어요.</p>
              <p class="mb-0">10위 안에 든 적 없는 영화는 나오지 않아요. 글자를 줄이거나 조건을 바꿔 보세요.</p>
            </div>
          </c:when>
          <c:otherwise>
            <table class="gs-rank" id="movieTable">
              <caption class="visually-hidden">찾은 영화</caption>
              <thead>
                <tr>
                  <th scope="col">영화</th><th scope="col" class="lg">개봉일</th><th scope="col" class="r">누적 관객</th>
                  <th scope="col" class="r lg">최고 순위</th><th scope="col" class="r lg">10위 안</th>
                </tr>
              </thead>
              <tbody>
                <c:forEach var="row" items="${list.rows}">
                  <tr>
                    <td class="gs-cell-link">
                      <a class="gs-ttl stretched-link" href="${ctx}/movies/detail?code=${row.movieCd}"><c:out value="${row.movieNm}" /></a> <span class="gs-year">(<c:out value="${row.yearText}" />)</span>
                      <div class="gs-sub"><c:out value="${row.genreText}" /> · <c:out value="${row.nationText}" /></div>
                    </td>
                    <td class="lg gs-date"><c:out value="${row.openText}" /></td>
                    <td class="r"><span class="num"><c:out value="${row.audiAccText}" /></span><div class="gs-sub sm">최고 ${row.bestRank}위</div></td>
                    <td class="r lg">${row.bestRank}위</td>
                    <td class="r lg">${row.days}일</td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
            <p class="gs-legend">단위: 명 · 누적 관객은 10위 안에 있던 마지막 날까지의 값 (재개봉작은 첫 개봉 때 포함)</p>

            <c:if test="${list.lastPage gt 1}">
              <nav aria-label="쪽 번호" id="pages">
                <ul class="gs-pages">
                  <c:if test="${s.page gt 1}"><li><a href="${ctx}/movies?<c:out value='${s.query}' />page=${s.page - 1}" rel="prev">‹ 이전</a></li></c:if>
                  <c:forEach var="p" items="${list.pages}">
                    <c:choose>
                      <c:when test="${p eq 0}"><li><span aria-hidden="true">…</span></li></c:when>
                      <c:when test="${p eq s.page}"><li><span class="on" aria-current="page">${p}</span></li></c:when>
                      <c:otherwise><li><a href="${ctx}/movies?<c:out value='${s.query}' />page=${p}">${p}</a></li></c:otherwise>
                    </c:choose>
                  </c:forEach>
                  <c:if test="${s.page lt list.lastPage}"><li><a href="${ctx}/movies?<c:out value='${s.query}' />page=${s.page + 1}" rel="next">다음 ›</a></li></c:if>
                </ul>
              </nav>
            </c:if>
          </c:otherwise>
        </c:choose>
      </c:otherwise>
    </c:choose>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
