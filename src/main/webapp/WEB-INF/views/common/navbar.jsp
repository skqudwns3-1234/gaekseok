<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  공통 두 줄 머리 (0-4, 시안 Home3·HomeMobile3).
  1줄: 글자 로고 · 검색창 · 내 메뉴 / 2줄: 주 메뉴 4개.
  사용:
    <jsp:include page="/WEB-INF/views/common/navbar.jsp">
      <jsp:param name="menu" value="boxoffice" />   (boxoffice · movies · compare · stats 중 하나, 없으면 강조 없음)
    </jsp:include>
  로그인 여부는 세션 속성 loginMember(LoginMember)로 판단한다 (P082, 04_member). 메뉴를 숨기는 것은 편의일 뿐, 막는 것은 LoginFilter다.
  주소는 spec/00_overview 임시 주소 — api-spec B절에서 확정.
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<header class="gs-header">
  <div class="container gs-container gs-top d-flex flex-wrap align-items-center">
    <a class="gs-logo" href="${ctx}/">객석</a>

    <%-- 모바일에서만 보이는 버튼: 검색창·내 메뉴를 펼친다 --%>
    <div class="d-flex d-lg-none ms-auto">
      <button type="button" class="gs-icon-btn" data-bs-toggle="collapse" data-bs-target="#gsSearch"
              aria-controls="gsSearch" aria-expanded="false" aria-label="영화 검색 열기">
        <i class="bi bi-search" aria-hidden="true"></i>
      </button>
      <button type="button" class="gs-icon-btn" data-bs-toggle="collapse" data-bs-target="#gsMy"
              aria-controls="gsMy" aria-expanded="false" aria-label="내 메뉴 열기">
        <i class="bi bi-list" aria-hidden="true"></i>
      </button>
    </div>

    <%-- 검색창: 큰 화면에서는 늘 보이고(d-lg-flex), 작은 화면에서는 버튼으로 펼친다(collapse) --%>
    <form id="gsSearch" class="collapse d-lg-flex gs-search" role="search" action="${ctx}/movies" method="get">
      <label for="gsQ" class="visually-hidden">영화 제목 검색</label>
      <div class="input-group gs-search-box">
        <input id="gsQ" class="form-control" type="search" name="q" placeholder="영화 제목으로 찾기"
               value="<c:out value='${param.q}' />">
        <button class="btn gs-search-btn" type="submit" aria-label="검색">
          <i class="bi bi-search" aria-hidden="true"></i>
        </button>
      </div>
    </form>

    <nav id="gsMy" class="collapse d-lg-flex gs-util" aria-label="내 메뉴">
      <c:choose>
        <c:when test="${not empty sessionScope.loginMember}">
          <span class="gs-util-name"><c:out value="${sessionScope.loginMember.nickname}" /> 님</span>
          <c:if test="${sessionScope.loginMember.admin}"><a class="gs-util-link" href="${ctx}/admin/collect">수집</a></c:if>
          <div class="dropdown">
            <button type="button" class="gs-util-link dropdown-toggle" data-bs-toggle="dropdown" aria-expanded="false">내 영화</button>
            <ul class="dropdown-menu dropdown-menu-end">
              <li><a class="dropdown-item" href="${ctx}/my/watched">관람 기록</a></li>
              <li><a class="dropdown-item" href="${ctx}/my/wish">보고 싶은 영화</a></li>
              <li><a class="dropdown-item" href="${ctx}/my/report">취향 리포트</a></li>
            </ul>
          </div>
          <form class="gs-logout" method="post" action="${ctx}/logout"><button type="submit" class="gs-util-link">로그아웃</button></form>
        </c:when>
        <c:otherwise>
          <a class="gs-util-link" href="${ctx}/login">로그인</a>
          <a class="gs-util-link" href="${ctx}/join">회원가입</a>
        </c:otherwise>
      </c:choose>
    </nav>
  </div>

  <nav class="gs-gnb" aria-label="주 메뉴">
    <div class="container gs-container">
      <ul class="nav justify-content-center flex-nowrap">
        <li class="nav-item"><a class="nav-link${param.menu eq 'boxoffice' ? ' active' : ''}" href="${ctx}/boxoffice"<c:if test="${param.menu eq 'boxoffice'}"> aria-current="page"</c:if>>박스오피스</a></li>
        <li class="nav-item"><a class="nav-link${param.menu eq 'movies' ? ' active' : ''}" href="${ctx}/movies"<c:if test="${param.menu eq 'movies'}"> aria-current="page"</c:if>>영화 찾기</a></li>
        <li class="nav-item"><a class="nav-link${param.menu eq 'compare' ? ' active' : ''}" href="${ctx}/compare"<c:if test="${param.menu eq 'compare'}"> aria-current="page"</c:if>>흥행 비교</a></li>
        <li class="nav-item"><a class="nav-link${param.menu eq 'stats' ? ' active' : ''}" href="${ctx}/stats"<c:if test="${param.menu eq 'stats'}"> aria-current="page"</c:if>>통계</a></li>
      </ul>
    </div>
  </nav>
</header>
