<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  홈 (02_boxoffice, FR-05, 시안 Home3·HomeMobile3). HomeServlet이 넘겨주는 값:
    box(BoxOfficePage) — DB를 읽었을 때만 / dbError — 못 읽었을 때만
    alerts(EndingAlerts) — 로그인했고 종료 임박인 찜이 있을 때만 (07, 없으면 카드를 숨김 AC-05-2)
    noWish — 로그인했는데 찜이 0편일 때만 (07 Q2, 기능을 알리는 한 줄)
  휴대폰에서는 카드가 TOP 10보다 먼저 온다 (CSS .gs-alert order, 3차 시안 순서)
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="홈" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp">
  <jsp:param name="menu" value="boxoffice" />
</jsp:include>

<main class="flex-grow-1">
  <c:choose>
    <c:when test="${dbError or empty box.rows}">
      <div class="container gs-container py-4">
        <h1 class="h4 fw-bold mb-3">오늘의 박스오피스</h1>
        <div class="gs-empty" id="emptyBox">
          <c:choose>
            <c:when test="${dbError}">
              <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
              <p class="mb-0">잠시 뒤 다시 시도해 주세요.</p>
            </c:when>
            <c:otherwise>
              <p class="fw-bold mb-1"><c:out value="${box.emptyTitle}" /></p>
              <p class="mb-0"><c:out value="${box.emptyText}" /></p>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
    </c:when>
    <c:otherwise>
      <section class="gs-hero" aria-labelledby="heroTitle">
        <div class="container gs-container">
          <div class="gs-hero-head">
            <h1 id="heroTitle">오늘의 박스오피스</h1>
            <p><c:out value="${box.dateText}" /> 기준 · 영화진흥위원회 집계 <a href="${ctx}/boxoffice">날짜 바꾸기</a></p>
          </div>
          <div class="gs-hero-main">
            <div class="gs-hero-movie">
              <p class="gs-hero-rank"><c:if test="${box.top.tied}">공동 </c:if>${box.top.rank}위</p>
              <p class="gs-hero-title" id="heroMovie"><a class="stretched-link" href="${ctx}/movies/detail?code=${box.top.movieCd}"><c:out value="${box.top.movieNm}" /></a></p>
              <%-- 상세를 아직 못 받았거나 감독이 없는 영화는 그 부분만 빠진다 (EX-08) --%>
              <p class="gs-hero-sub"><c:if test="${not empty box.topDirectorText}"><c:out value="${box.topDirectorText}" /> 감독<span class="bar" aria-hidden="true">|</span></c:if><c:if test="${not empty box.topGenreText}"><c:out value="${box.topGenreText}" /><span class="bar" aria-hidden="true">|</span></c:if><c:out value="${box.top.heroDayText}" /></p>
            </div>
            <dl class="gs-hero-nums">
              <div><dt>그날 관객</dt><dd><b><c:out value="${box.top.audiCntText}" /></b>명</dd></div>
              <div class="acc"><dt>누적 관객</dt><dd><b><c:out value="${box.top.audiAccText}" /></b>명</dd></div>
              <div><dt>스크린</dt><dd><b><c:out value="${box.top.scrnCntText}" /></b>개</dd></div>
            </dl>
          </div>
        </div>
      </section>

      <div class="container gs-container py-4">
        <c:if test="${not empty box.notice}">
          <p class="gs-notice" id="notice"><c:out value="${box.notice}" /></p>
        </c:if>
        <div class="gs-cols">
          <section aria-labelledby="topTitle">
            <div class="gs-top-head">
              <h2 id="topTitle"><a href="${ctx}/boxoffice">박스오피스 TOP 10 <span aria-hidden="true">›</span></a></h2>
              <a class="gs-more" href="${ctx}/boxoffice">날짜별로 보기</a>
            </div>
            <jsp:include page="/WEB-INF/views/common/rank-table.jsp" />
          </section>
          <div class="gs-home-side">
            <%-- 로그인 안 했을 때 (AC-05-3, HomeGuest3 자리) --%>
            <c:if test="${empty sessionScope.loginMember}">
              <section class="gs-guest" aria-labelledby="guestTitle" id="guest">
                <h2 class="gs-section-title" id="guestTitle">곧 내려갈 수 있는 찜한 영화</h2>
                <p>로그인하면 보고 싶은 영화가 곧 내려갈 때 여기서 알려 드려요.</p>
                <p class="gs-guest-btns"><a class="gs-btn-primary" href="${ctx}/login">로그인</a><a class="gs-btn-line" href="${ctx}/join">회원가입</a></p>
              </section>
            </c:if>
            <c:if test="${noWish}">
              <section class="gs-guest" aria-labelledby="noWishTitle" id="noWish">
                <h2 class="gs-section-title" id="noWishTitle">곧 내려갈 수 있는 찜한 영화</h2>
                <p>보고 싶은 영화를 담아 두면 곧 내려갈 것 같을 때 여기서 알려 드려요.</p>
                <p class="gs-guest-btns"><a class="gs-btn-line" href="${ctx}/movies">영화 찾기</a></p>
              </section>
            </c:if>
            <c:if test="${not empty alerts}">
              <section class="gs-alert" aria-labelledby="alertTitle" id="alert">
                <h2 class="gs-section-title" id="alertTitle">곧 내려갈 수 있는 찜한 영화 <b>${alerts.total}편</b></h2>
                <ul>
                  <c:forEach var="a" items="${alerts.items}"><li><a class="gs-ttl stretched-link" href="${ctx}/movies/detail?code=${a.movieCd}"><c:out value="${a.movieNm}" /></a> <span class="gs-year">(<c:out value="${a.yearText}" />)</span><div class="gs-sub"><span class="gs-flag">종료 임박</span> <c:out value="${a.reason}" /></div></li></c:forEach>
                </ul>
                <p class="gs-alert-foot"><span><c:out value="${alerts.basisText}" /><c:if test="${not empty alerts.staleText}"> · <c:out value="${alerts.staleText}" /></c:if></span><a class="gs-more" href="${ctx}/my/wish"><c:choose><c:when test="${alerts.more}">${alerts.total}편 모두 보기 ›</c:when><c:otherwise>보고 싶은 영화 모두 보기 ›</c:otherwise></c:choose></a></p>
              </section>
            </c:if>
            <c:if test="${box.comparable}">
              <jsp:include page="/WEB-INF/views/common/rank-changes.jsp">
                <jsp:param name="heading" value="전날과 달라진 순위" />
              </jsp:include>
            </c:if>
            <c:if test="${not empty box.news}">
              <section class="gs-news" aria-labelledby="newsTitle" id="news">
                <h2 class="gs-section-title" id="newsTitle">최근 관객 돌파</h2>
                <ul>
                  <c:forEach var="n" items="${box.news}"><li><a class="gs-ttl stretched-link" href="${ctx}/movies/detail?code=${n.movieCd}"><c:out value="${n.movieNm}" /></a> <b><c:out value="${n.milestone.levelText}" /></b><div class="gs-sub"><c:out value="${n.milestone.dateText}" /> · <c:out value="${n.dayText}" /></div></li></c:forEach>
                </ul>
              </section>
            </c:if>
          </div>
        </div>
      </div>
    </c:otherwise>
  </c:choose>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
