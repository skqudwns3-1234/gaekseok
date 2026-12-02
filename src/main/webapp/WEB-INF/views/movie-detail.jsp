<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  영화 상세 + 흥행 추이 (03_movies, FR-07, 시안 MovieDetail3). MovieDetailServlet이 넘겨주는 값:
    detail(MovieDetailPage) — DB를 읽었을 때만 / my(MyMovie) — 로그인했을 때만 (05) / dbError — 못 읽었을 때만
  차트는 assets/js/trend.js가 아래 표(#trend)를 읽어 그린다 — 값을 두 번 만들지 않고, 차트가 안 떠도 표는 보인다 (F7).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="${dbError ? '영화 상세' : detail.movie.movieNm}" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp">
  <jsp:param name="menu" value="movies" />
</jsp:include>

<main class="flex-grow-1">
  <c:choose>
    <c:when test="${dbError}">
      <div class="container gs-container py-4">
        <h1 class="h4 fw-bold mb-3">영화 상세</h1>
        <div class="gs-empty" id="emptyBox">
          <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
          <p class="mb-0">잠시 뒤 다시 시도해 주세요.</p>
        </div>
      </div>
    </c:when>
    <c:otherwise>
      <section class="gs-hero gs-detail" aria-labelledby="movieTitle">
        <div class="container gs-container">
          <nav aria-label="위치">
            <ol class="gs-crumb">
              <li><a href="${ctx}/">홈</a></li>
              <li><a href="${ctx}/movies">영화 찾기</a></li>
              <li class="now" aria-current="page"><c:out value="${detail.movie.movieNm}" /></li>
            </ol>
          </nav>
          <p class="gs-state" id="state"><span class="gs-tag inv"><c:out value="${detail.stateText}" /></span><c:if test="${detail.reissue}"><span class="gs-tag inv"><c:out value="${empty detail.heroDayText ? '재개봉' : detail.heroDayText}" /></span></c:if><c:if test="${not empty detail.genreText}"><span><c:out value="${detail.genreText}" /></span></c:if></p>
          <h1 class="gs-hero-title" id="movieTitle"><c:out value="${detail.movie.movieNm}" /></h1>
          <c:if test="${not empty detail.movie.movieNmEn}"><p class="gs-en"><c:out value="${detail.movie.movieNmEn}" /></p></c:if>
          <p class="gs-hero-sub" id="infos"><c:forEach var="info" items="${detail.infos}" varStatus="st"><c:if test="${not st.first}"><span class="bar" aria-hidden="true">|</span></c:if><span class="gs-info"><c:out value="${info}" /></span></c:forEach></p>
          <c:if test="${not detail.movie.detailLoaded}"><p class="gs-hero-sub" id="noDetail">상세 정보를 아직 받지 못했어요.</p></c:if>
          <div class="gs-detail-act" id="actions">
            <c:choose>
              <c:when test="${myError}"></c:when>
              <c:when test="${not empty my}">
                <form method="post" action="${ctx}/my/wish" data-lock-once><input type="hidden" name="code" value="${detail.movie.movieCd}"><input type="hidden" name="action" value="${my.wished ? 'remove' : 'add'}"><button type="submit" class="gs-btn-ghost${my.wished ? ' on' : ''}" id="wishButton" aria-pressed="${my.wished}"><c:if test="${my.wished}"><span aria-hidden="true">✓ </span></c:if>보고 싶어요</button></form>
              </c:when>
              <c:otherwise><a class="gs-btn-ghost" id="wishButton" href="${ctx}/my/movie?code=${detail.movie.movieCd}">보고 싶어요<span class="visually-hidden"> — 로그인 필요</span></a></c:otherwise>
            </c:choose>
            <c:if test="${not myError}"><a class="gs-btn-ghost" id="toWatch" href="${ctx}/my/watched/edit?code=${detail.movie.movieCd}">관람 기록 쓰기<c:if test="${empty my}"><span class="visually-hidden"> — 로그인 필요</span></c:if></a></c:if>
            <a class="gs-btn-light" id="toCompare" href="${ctx}/compare?codes=${detail.movie.movieCd}">비교에 담기</a>
          </div>
          <c:if test="${my.count gt 0}"><p class="gs-mine" id="mine"><a href="${ctx}/my/watched">내 기록 ${my.count}회</a> · <c:out value="${my.lastText}" /></p></c:if>
          <p class="gs-basis"><c:out value="${detail.basisText}" /></p>
          <dl class="gs-hero-nums four" id="numbers">
            <div><dt>누적 관객</dt><dd><b><c:out value="${detail.audiAccText}" /></b>명</dd></div>
            <div><dt>최고 순위</dt><dd><b>${detail.bestRank}</b>위</dd></div>
            <div><dt>10위 안</dt><dd><b>${detail.days}</b>일</dd></div>
            <div><dt>최대 스크린</dt><dd><b><c:out value="${detail.maxScreensText}" /></b>개</dd></div>
          </dl>
        </div>
      </section>

      <div class="container gs-container py-4">
        <div class="gs-cols">
        <section aria-labelledby="trendTitle">
        <h2 class="gs-section-title" id="trendTitle">흥행 추이</h2>
        <%-- 탭과 차트는 trend.js가 켠다. 스크립트나 차트가 안 되면 표만 보인다 (M20) --%>
        <div class="gs-tabs" role="tablist" aria-labelledby="trendTitle" id="trendTabs" hidden>
          <button type="button" role="tab" id="tabChart" aria-controls="panelChart" aria-selected="true">차트</button>
          <button type="button" role="tab" id="tabTable" aria-controls="panelTable" aria-selected="false" tabindex="-1">표</button>
        </div>
        <div role="tabpanel" id="panelChart" aria-labelledby="tabChart" hidden>
          <div class="gs-chart"><canvas id="trendChart" role="img" aria-label="날짜별 관객과 누적 관객 차트. 같은 값이 표 탭에 있어요."></canvas></div>
          <p class="gs-legend"><span class="gs-key" aria-hidden="true"></span> 그날 관객 · <span class="gs-key line" aria-hidden="true"></span> 누적 관객 · 빈 곳은 ${detail.anyUnknown ? '10위 밖이거나 저장되지 않은 날' : '10위 밖이던 날'}</p>
        </div>
        <div role="tabpanel" id="panelTable" aria-labelledby="tabTable">
          <table class="gs-rank gs-trend" id="trend">
            <caption class="visually-hidden"><c:out value="${detail.movie.movieNm}" /> 날짜별 흥행</caption>
            <thead>
              <tr>
                <th scope="col">날짜</th><th scope="col" class="lg">개봉 후</th><th scope="col" class="r">순위</th>
                <th scope="col" class="r">그날 관객</th><th scope="col" class="r">누적 관객</th><th scope="col" class="r lg">스크린</th>
              </tr>
            </thead>
            <tbody>
              <c:forEach var="row" items="${detail.trend}">
                <c:choose>
                  <c:when test="${row.gap}"><tr class="gap" data-gap="${row.gapDays}"><td colspan="6"><c:out value="${row.gapText}" /></td></tr></c:when>
                  <c:otherwise>
                    <tr data-day="${row.iso}" data-cnt="${row.audiCnt}" data-acc="${row.audiAcc}">
                      <td class="gs-date"><c:out value="${row.dateText}" /><div class="gs-sub sm"><c:out value="${row.dayText}" /></div></td>
                      <td class="lg"><c:out value="${row.dayText}" /></td>
                      <td class="r">${row.rank}위</td>
                      <td class="r"><c:out value="${row.audiCntText}" /></td>
                      <td class="r"><c:out value="${row.audiAccText}" /></td>
                      <td class="r lg"><c:out value="${row.scrnCntText}" /></td>
                    </tr>
                  </c:otherwise>
                </c:choose>
              </c:forEach>
            </tbody>
          </table>
        </div>
        </section>
        <section class="gs-mile" aria-labelledby="mileTitle">
          <h2 class="gs-section-title" id="mileTitle">관객 돌파 기록</h2>
          <ol id="milestones">
            <c:forEach var="m" items="${detail.milestones}">
              <li<c:if test="${m.passed}"> class="done"</c:if>><b><c:out value="${m.levelText}" /></b><span><c:choose><c:when test="${m.done}"><c:out value="${m.dateText}" /> <strong><c:if test="${detail.reissue}">재개봉 </c:if><c:out value="${m.dayText}" /></strong></c:when><c:otherwise><c:out value="${m.stateText}" /></c:otherwise></c:choose></span></li>
            </c:forEach>
          </ol>
          <a class="gs-more" href="${ctx}/compare?codes=${detail.movie.movieCd}">다른 영화와 돌파 속도 비교 ›</a>
        </section>
        </div>
      </div>
      <%-- defer: 화면을 먼저 그리고, 적힌 순서대로 실행한다. 차트를 못 받아도 trend.js는 돈다 --%>
      <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.4/dist/chart.umd.min.js" defer></script>
      <script src="${ctx}/assets/js/form-lock.js?v=1201a" defer></script>
      <script src="${ctx}/assets/js/trend.js?v=1201a" defer></script>
    </c:otherwise>
  </c:choose>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
