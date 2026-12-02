<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  내 취향 리포트 (08_report, FR-15, 시안 3차 P056). ReportServlet이 넘겨주는 값:
    report(ReportPage) — DB를 읽었을 때만 / dbError
  막대는 CSS 폭(%)으로만 그린다 — 스크립트가 필요 없고, 옆에 숫자가 같이 있어 색을 못 봐도 읽힌다 (R4).
  막대 폭 값은 Share가 숫자로만 만든다(getMyWidth) — style에 다른 글자가 들어가지 않는다.
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="취향 리포트" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <c:choose>
    <c:when test="${not dbError and report.enough}">
      <section class="gs-hero gs-detail gs-report" aria-labelledby="reportTitle">
        <div class="container gs-container">
          <nav aria-label="위치">
            <ol class="gs-crumb">
              <li><a href="${ctx}/">홈</a></li>
              <li><a href="${ctx}/my/watched">내 영화</a></li>
              <li class="now" aria-current="page">취향 리포트</li>
            </ol>
          </nav>
          <div class="gs-report-head">
            <div>
              <h1 class="gs-hero-title" id="reportTitle">내 취향 리포트</h1>
              <p class="gs-hero-sub" id="range">관람 기록 ${report.recordCount}회 · <c:out value="${report.rangeText}" /></p>
            </div>
            <a class="gs-btn-light" href="${ctx}/my/watched">관람 기록 보기</a>
          </div>
          <dl class="gs-hero-nums four" id="numbers">
            <div><dt>본 영화</dt><dd><b>${report.movieCount}</b>편</dd><dd class="gs-note">N차 관람은 1편</dd></div>
            <div><dt>평균 평점</dt><dd><b><c:out value="${report.average}" /></b> / 5.0</dd><dd class="gs-note">영화마다 마지막 평점</dd></div>
            <div><dt>가장 많이 본 장르</dt><dd><b class="gs-word"><c:out value="${report.topGenre.name}" /></b> <c:out value="${report.topGenre.countText}" />편</dd></div>
            <div><dt>대중과 겹치는 정도</dt><dd><b class="gs-match">${report.match}</b>%</dd><dd class="gs-note"><c:out value="${report.matchText}" /></dd></div>
          </dl>
        </div>
      </section>
      <div class="container gs-container py-4">
    <nav class="gs-tabs gs-my-tabs" aria-label="내 영화">
      <a href="${ctx}/my/watched">관람 기록</a>
      <a href="${ctx}/my/wish">보고 싶은 영화</a>
      <a href="${ctx}/my/report" class="on" aria-current="page">취향 리포트</a>
    </nav>
        <div class="gs-cols">
          <section aria-labelledby="genreTitle">
            <div class="gs-top-head">
              <h2 id="genreTitle">장르 — 나 vs 대중</h2>
              <span class="gs-legend-inline" aria-hidden="true"><span class="gs-key me"></span>나 <span class="gs-key pub"></span>대중</span>
            </div>
            <table class="gs-rank gs-genre" id="genreTable">
              <caption class="visually-hidden">장르별 내가 본 편수와 비율, 대중 관객 비율</caption>
              <thead>
                <tr><th scope="col">장르</th><th scope="col"><span class="visually-hidden">막대</span></th><th scope="col" class="r">나</th><th scope="col" class="r">대중</th></tr>
              </thead>
              <tbody>
                <c:forEach var="g" items="${report.genres}">
                  <tr>
                    <th scope="row"><c:out value="${g.name}" /></th>
                    <td class="gs-bars" aria-hidden="true"><span class="gs-bar me" style="width:${g.myWidth}%"></span><span class="gs-bar pub" style="width:${g.publicWidth}%"></span></td>
                    <td class="r"><b><c:out value="${g.countText}" />편</b> <span class="gs-sub">${g.myRounded}%</span></td>
                    <td class="r gs-sub">${g.publicRounded}%</td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
            <p class="gs-legend" id="genreNote">장르가 여러 개인 영화는 1편을 장르 수로 나눠 셉니다 (장르 3개면 0.3편씩). <c:out value="${report.publicText}" />.<br>겹치는 정도 = 장르마다 나와 대중 중 작은 비율을 모두 더한 값 (0~100%)</p>
          </section>
          <div>
            <section class="gs-side-list" aria-labelledby="dirTitle" id="directors">
              <h2 class="gs-section-title" id="dirTitle">자주 본 감독</h2>
              <c:choose>
                <c:when test="${empty report.directors}"><p class="gs-sub">2편 이상 본 감독이 아직 없어요.</p></c:when>
                <c:otherwise>
                  <ol>
                    <c:forEach var="d" items="${report.directors}"><li><span><c:out value="${d.name}" /></span><b><c:out value="${d.countText}" />편</b></li></c:forEach>
                  </ol>
                </c:otherwise>
              </c:choose>
              <p class="gs-sub">2편 이상 본 감독만<c:if test="${report.oneDirectors gt 0}"> · 나머지 ${report.oneDirectors}명은 1편씩</c:if><c:if test="${report.noDirector gt 0}"> · 감독 정보 없는 영화 ${report.noDirector}편 빠짐</c:if></p>
            </section>
            <section class="gs-side-list" aria-labelledby="nationTitle" id="nations">
              <h2 class="gs-section-title" id="nationTitle">국가</h2>
              <ul>
                <c:forEach var="n" items="${report.nations}"><li><span><c:out value="${n.name}" /></span><span class="gs-bars one" aria-hidden="true"><span class="gs-bar me" style="width:${n.myWidth}%"></span></span><b><c:out value="${n.countText}" />편</b><span class="gs-sub">${n.myRounded}%</span></li></c:forEach>
              </ul>
              <p class="gs-sub">나라가 여럿인 영화는 나눠 셉니다</p>
            </section>
          </div>
        </div>
      </div>
    </c:when>
    <c:otherwise>
      <div class="container gs-container py-4">
        <div class="gs-my-head"><h1 class="h4 fw-bold">내 취향 리포트</h1></div>
    <nav class="gs-tabs gs-my-tabs" aria-label="내 영화">
      <a href="${ctx}/my/watched">관람 기록</a>
      <a href="${ctx}/my/wish">보고 싶은 영화</a>
      <a href="${ctx}/my/report" class="on" aria-current="page">취향 리포트</a>
    </nav>
        <div class="gs-empty" id="emptyBox">
          <c:choose>
            <c:when test="${dbError}">
              <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
              <p class="mb-0">잠시 뒤 다시 시도해 주세요.</p>
            </c:when>
            <c:otherwise>
              <p class="fw-bold mb-1">서로 다른 영화 5편 이상 기록하면 만들어져요.</p>
              <p class="mb-0">지금 ${report.movieCount}편이에요 (같은 영화를 여러 번 본 것은 1편). <a href="${ctx}/my/watched/edit">기록하기</a></p>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
    </c:otherwise>
  </c:choose>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
