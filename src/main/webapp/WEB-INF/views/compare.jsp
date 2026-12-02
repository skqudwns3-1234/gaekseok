<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  흥행 비교 (06_compare, FR-08, 시안 Compare3·CompareEmpty3). CompareServlet이 넘겨주는 값:
    cmp(ComparePage) — DB를 읽었을 때만 / dbError — 못 읽었을 때만
  고른 영화는 주소(codes)에만 있다. 차트는 assets/js/compare.js가 아래 전체 표(#allDays)를 읽어 그린다.
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="흥행 비교" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp">
  <jsp:param name="menu" value="compare" />
</jsp:include>

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <c:choose>
      <c:when test="${dbError}">
        <h1 class="h4 fw-bold mb-3">흥행 비교</h1>
        <div class="gs-empty" id="emptyBox">
          <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
          <p class="mb-0">잠시 뒤 다시 시도해 주세요.</p>
        </div>
      </c:when>
      <c:otherwise>
        <div class="gs-cmp-head">
          <div>
            <h1 class="h4 fw-bold mb-1">흥행 비교</h1>
            <p class="gs-sub mb-0">개봉한 날을 1일차로 맞춰 겹쳐 봐요. 2~3편.</p>
          </div>
          <c:choose>
            <c:when test="${cmp.full}">
              <div class="gs-add"><label for="cq">더하기</label><input type="text" id="cq" class="form-control gs-field" value="하나를 빼면 더할 수 있어요" disabled></div>
            </c:when>
            <c:otherwise>
              <form class="gs-add" id="addForm" method="get" action="${ctx}/compare">
                <c:if test="${not empty cmp.codes}"><input type="hidden" name="codes" value="${cmp.codes}"></c:if>
                <c:if test="${cmp.metric ne 'acc'}"><input type="hidden" name="metric" value="${cmp.metric}"></c:if>
                <label for="cq">더하기</label>
                <div class="gs-add-row">
                  <input type="search" id="cq" name="add" class="form-control gs-field" maxlength="100" placeholder="비교할 영화 제목" value="<c:out value='${cmp.q}' />">
                  <button type="submit" class="gs-btn-primary">찾기</button>
                </div>
              </form>
            </c:otherwise>
          </c:choose>
        </div>

        <c:forEach var="text" items="${cmp.notices}"><p class="gs-notice"><c:out value="${text}" /></p></c:forEach>

        <c:if test="${not empty cmp.q and not cmp.full}">
          <section class="gs-found" id="found" aria-labelledby="foundTitle">
            <h2 class="gs-section-title" id="foundTitle">찾은 영화 ${cmp.found}편<c:if test="${cmp.found gt cmp.results.size()}"> 중 ${cmp.results.size()}편</c:if></h2>
            <c:choose>
              <c:when test="${empty cmp.results}"><p class="gs-sub">찾는 영화가 없어요. 10위 안에 든 적 없는 영화는 나오지 않아요.</p></c:when>
              <c:otherwise>
                <ul class="gs-pick-list">
                  <c:forEach var="row" items="${cmp.results}">
                    <c:set var="picked" value="false" />
                    <c:forEach var="m" items="${cmp.movies}"><c:if test="${m.code eq row.movieCd}"><c:set var="picked" value="true" /></c:if></c:forEach>
                    <li>
                      <c:choose>
                        <c:when test="${picked}"><span class="gs-pick-row"><span class="gs-pick-name"><span class="gs-ttl"><c:out value="${row.movieNm}" /></span> <span class="gs-year">(<c:out value="${row.yearText}" />)</span></span><span class="gs-sub">담았어요</span></span></c:when>
                        <c:otherwise><a class="gs-pick-row" href="${ctx}/compare?codes=${cmp.codesPrefix}${row.movieCd}&amp;metric=${cmp.metric}"><span class="gs-pick-name"><span class="gs-ttl"><c:out value="${row.movieNm}" /></span> <span class="gs-year">(<c:out value="${row.yearText}" />)</span></span><span>담기 ›</span></a></c:otherwise>
                      </c:choose>
                    </li>
                  </c:forEach>
                </ul>
              </c:otherwise>
            </c:choose>
          </section>
        </c:if>

        <ul class="gs-picks" id="picks">
          <c:forEach var="m" items="${cmp.movies}" varStatus="st">
            <li>
              <span class="gs-line l${st.index}" aria-hidden="true"></span>
              <div class="gs-pick-body">
                <a class="gs-ttl stretched-link" href="${ctx}/movies/detail?code=${m.code}"><c:out value="${m.name}" /></a> <span class="gs-year">(<c:out value="${m.yearText}" />)</span>
                <div class="gs-sub"><c:out value="${m.openText}" /> · <c:out value="${m.basisText}" /></div>
                <div class="gs-pick-acc">누적 <b><c:out value="${m.audiAccText}" /></b>명</div>
                <c:forEach var="note" items="${m.notes}"><div class="gs-sub gs-pick-note"><c:out value="${note}" /></div></c:forEach>
              </div>
              <a class="gs-drop" href="${ctx}/compare?codes=${cmp.codesWithout[st.index]}&amp;metric=${cmp.metric}">빼기<span class="visually-hidden"> <c:out value="${m.name}" /></span></a>
            </li>
          </c:forEach>
          <c:forEach var="n" items="${cmp.slots}"><li class="none"><b>${n}</b><span>${n eq 3 ? '골라도 되고 안 골라도 돼요' : '아직 안 골랐어요'}</span></li></c:forEach>
        </ul>

        <c:choose>
          <c:when test="${not cmp.ready}">
            <h2 class="gs-section-title" id="needMore">${empty cmp.movies ? '비교할 영화를 2편 이상 골라 주세요' : '한 편 더 골라 주세요'}</h2>
            <p class="gs-sub">위에서 제목으로 찾거나, 영화 상세의 "비교에 담기"를 눌러요.<c:if test="${not empty cmp.examples}"> 먼저 예시로 볼 수도 있어요.</c:if></p>
            <c:if test="${not empty cmp.examples}">
              <ul class="gs-pick-list" id="examples">
                <c:forEach var="ex" items="${cmp.examples}">
                  <li><a class="gs-pick-row" href="${ctx}/compare?codes=${ex.codes}"><span class="gs-pick-name"><b><c:out value="${ex.title}" /></b> <span class="gs-sub"><c:out value="${ex.names}" /></span></span><span>담기 ›</span></a></li>
                </c:forEach>
              </ul>
            </c:if>
          </c:when>
          <c:otherwise>
            <nav class="gs-tabs" aria-label="세로축" id="metrics">
              <a href="${ctx}/compare?codes=${cmp.codes}"<c:if test="${cmp.metric eq 'acc'}"> class="on" aria-current="true"</c:if>>누적 관객</a>
              <a href="${ctx}/compare?codes=${cmp.codes}&amp;metric=cnt"<c:if test="${cmp.metric eq 'cnt'}"> class="on" aria-current="true"</c:if>>그날 관객</a>
              <a href="${ctx}/compare?codes=${cmp.codes}&amp;metric=rank"<c:if test="${cmp.metric eq 'rank'}"> class="on" aria-current="true"</c:if>>순위</a>
            </nav>
            <%-- 차트는 compare.js가 켠다. 스크립트나 차트가 안 되면 아래 표만 보인다 --%>
            <div id="chartBox" hidden>
              <div class="gs-chart"><canvas id="cmpChart" data-metric="${cmp.metric}" role="img" aria-label="개봉 N일차별 ${cmp.metricText} 비교 차트. 같은 값이 아래 표에 있어요."></canvas></div>
              <p class="gs-legend">빈 곳: <c:out value="${cmp.blankText}" /> / 60일차까지</p>
            </div>

            <div class="gs-cmp-cols">
              <section aria-labelledby="nthTitle">
                <h2 class="gs-section-title" id="nthTitle">개봉 N일차의 ${cmp.metricText}</h2>
                <table class="gs-rank gs-cmp" id="nthTable">
                  <thead><tr><td></td><c:forEach var="m" items="${cmp.movies}" varStatus="st"><th scope="col" class="r"><span class="gs-line sm l${st.index}" aria-hidden="true"></span><span class="gs-ttl"><c:out value="${m.name}" /></span></th></c:forEach></tr></thead>
                  <tbody>
                    <c:forEach var="row" items="${cmp.nthRows}"><tr><th scope="row"><c:out value="${row.label}" /></th><c:forEach var="cell" items="${row.cells}"><td class="r<c:if test='${cell.none}'> none</c:if>"><c:out value="${cell.text}" /></td></c:forEach></tr></c:forEach>
                  </tbody>
                </table>
              </section>
              <section aria-labelledby="mileTitle">
                <h2 class="gs-section-title" id="mileTitle">관객 돌파까지 걸린 날</h2>
                <c:choose>
                  <c:when test="${empty cmp.mileRows}"><p class="gs-sub">아직 100만을 넘은 영화가 없어요.</p></c:when>
                  <c:otherwise>
                    <table class="gs-rank gs-cmp" id="mileTable">
                      <thead><tr><td></td><c:forEach var="m" items="${cmp.movies}" varStatus="st"><th scope="col" class="r"><span class="gs-line sm l${st.index}" aria-hidden="true"></span><span class="gs-ttl"><c:out value="${m.name}" /></span></th></c:forEach></tr></thead>
                      <tbody>
                        <c:forEach var="row" items="${cmp.mileRows}"><tr><th scope="row"><c:out value="${row.label}" /></th><c:forEach var="cell" items="${row.cells}"><td class="r<c:if test='${cell.none}'> none</c:if>"><c:choose><c:when test="${cell.best}"><b><c:out value="${cell.text}" /></b></c:when><c:otherwise><c:out value="${cell.text}" /></c:otherwise></c:choose><c:if test="${not empty cell.sub}"><div class="gs-sub"><c:out value="${cell.sub}" /></div></c:if></td></c:forEach></tr></c:forEach>
                      </tbody>
                    </table>
                    <p class="gs-legend">굵은 글자는 가장 빠른 영화<c:forEach var="m" items="${cmp.movies}"><c:if test="${m.reissue}"><c:set var="anyReissue" value="true" /></c:if></c:forEach><c:if test="${anyReissue}"> (재개봉작은 빼고)</c:if></p>
                  </c:otherwise>
                </c:choose>
              </section>
            </div>

            <details class="gs-all" id="allBox">
              <summary>1일차부터 모두 보기</summary>
              <table class="gs-rank gs-cmp" id="allDays">
                <caption class="visually-hidden">개봉 N일차별 ${cmp.metricText}</caption>
                <thead><tr><td></td><c:forEach var="m" items="${cmp.movies}" varStatus="st"><th scope="col" class="r"><span class="gs-line sm l${st.index}" aria-hidden="true"></span><span class="gs-ttl"><c:out value="${m.name}" /></span></th></c:forEach></tr></thead>
                <tbody>
                  <c:forEach var="row" items="${cmp.allRows}"><tr><th scope="row"><c:out value="${row.label}" /></th><c:forEach var="cell" items="${row.cells}"><td class="r<c:if test='${cell.none}'> none</c:if>" data-v="${cell.data}"><c:out value="${cell.text}" /></td></c:forEach></tr></c:forEach>
                </tbody>
              </table>
            </details>
            <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.4/dist/chart.umd.min.js" defer></script>
            <script src="${ctx}/assets/js/compare.js?v=1201b" defer></script>
          </c:otherwise>
        </c:choose>
      </c:otherwise>
    </c:choose>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
