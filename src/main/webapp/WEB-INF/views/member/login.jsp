<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  로그인 (04_member, FR-11). LoginServlet이 넘겨주는 값:
    hasBack — 로그인이 필요한 화면에서 왔음 / loginError — 맞지 않음 / loginId — 적었던 아이디 / dbError
  맨 위 안내(로그인되어 있지 않음 · 회원가입)는 사용자 요청(P133).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="로그인" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <div class="gs-narrow">
    <h1 class="h4 fw-bold mb-3">로그인</h1>
    <p class="gs-notice" id="loginNotice"><c:if test="${hasBack}">로그인이 필요한 화면이에요. 로그인하면 보려던 화면으로 이어져요.<br></c:if>지금은 로그인되어 있지 않아요. 아직 회원이 아니면 <a href="${ctx}/join${hasBack ? '?need=1' : ''}">회원가입</a>을 먼저 해 주세요.</p>
    <c:if test="${dbError}"><p class="gs-form-error" role="alert" id="formError">지금은 처리할 수 없어요. 잠시 뒤 다시 시도해 주세요.</p></c:if>
    <c:if test="${loginError}"><p class="gs-form-error" role="alert" id="formError">아이디 또는 비밀번호가 맞지 않아요.</p></c:if>
    <form class="gs-form" id="loginForm" data-lock-once method="post" action="${ctx}/login" novalidate>
      <div class="gs-form-row">
        <label for="loginId">아이디</label>
        <input type="text" id="loginId" name="loginId" class="form-control gs-field" autocomplete="username" autocapitalize="none" spellcheck="false" required maxlength="20" value="<c:out value='${loginId}' />"<c:if test="${loginError}"> aria-invalid="true" aria-describedby="formError"</c:if>>
      </div>
      <div class="gs-form-row">
        <label for="password">비밀번호</label>
        <input type="password" id="password" name="password" class="form-control gs-field" autocomplete="current-password" required maxlength="64"<c:if test="${loginError}"> aria-invalid="true" aria-describedby="formError"</c:if>>
      </div>
      <button type="submit" class="gs-btn-primary gs-btn-wide">로그인</button>
    </form>
    <script src="${ctx}/assets/js/form-lock.js?v=1201a"></script>
    </div>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
