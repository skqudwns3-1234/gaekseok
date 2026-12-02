<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  회원가입 (04_member, FR-10). JoinServlet이 넘겨주는 값: form(JoinForm — 입력값과 칸별 안내) / hasBack / dbError
  비밀번호 칸은 늘 비워 둔다 (EX-16). 같은 규칙을 서버(MemberService)가 다시 검사한다.
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="회원가입" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <div class="gs-narrow">
    <h1 class="h4 fw-bold mb-3">회원가입</h1>
    <c:if test="${dbError}"><p class="gs-form-error" role="alert" id="formError">지금은 처리할 수 없어요. 잠시 뒤 다시 시도해 주세요.</p></c:if>
    <form class="gs-form" id="joinForm" data-lock-once method="post" action="${ctx}/join" novalidate>
      <div class="gs-form-row">
        <label for="loginId">아이디</label>
        <input type="text" id="loginId" name="loginId" class="form-control gs-field<c:if test="${not empty form.loginIdError}"> is-bad</c:if>" autocomplete="username" required maxlength="20" autocapitalize="none" spellcheck="false" value="<c:out value='${form.loginId}' />"<c:choose><c:when test="${not empty form.loginIdError}"> aria-invalid="true" aria-describedby="loginIdError"</c:when><c:otherwise> aria-describedby="loginIdHelp"</c:otherwise></c:choose>>
        <c:if test="${empty form.loginIdError}"><p class="gs-help" id="loginIdHelp">영문 소문자와 숫자 4~20자</p></c:if><c:if test="${not empty form.loginIdError}"><p class="gs-field-error" id="loginIdError"><c:out value="${form.loginIdError}" /></p></c:if>
      </div>
      <div class="gs-form-row">
        <label for="password">비밀번호</label>
        <input type="password" id="password" name="password" class="form-control gs-field<c:if test="${not empty form.passwordError}"> is-bad</c:if>" autocomplete="new-password" required maxlength="64"<c:choose><c:when test="${not empty form.passwordError}"> aria-invalid="true" aria-describedby="passwordError"</c:when><c:otherwise> aria-describedby="passwordHelp"</c:otherwise></c:choose>>
        <c:if test="${empty form.passwordError}"><p class="gs-help" id="passwordHelp">영문·숫자·특수문자 8~64자 (공백 없이)</p></c:if><c:if test="${not empty form.passwordError}"><p class="gs-field-error" id="passwordError"><c:out value="${form.passwordError}" /></p></c:if>
      </div>
      <div class="gs-form-row">
        <label for="password2">비밀번호 확인</label>
        <input type="password" id="password2" name="password2" class="form-control gs-field<c:if test="${not empty form.password2Error}"> is-bad</c:if>" autocomplete="new-password" required maxlength="64"<c:choose><c:when test="${not empty form.password2Error}"> aria-invalid="true" aria-describedby="password2Error"</c:when></c:choose>>
        <c:if test="${not empty form.password2Error}"><p class="gs-field-error" id="password2Error"><c:out value="${form.password2Error}" /></p></c:if>
      </div>
      <div class="gs-form-row">
        <label for="nickname">닉네임</label>
        <input type="text" id="nickname" name="nickname" class="form-control gs-field<c:if test="${not empty form.nicknameError}"> is-bad</c:if>" autocomplete="nickname" required value="<c:out value='${form.nickname}' />"<c:choose><c:when test="${not empty form.nicknameError}"> aria-invalid="true" aria-describedby="nicknameError"</c:when><c:otherwise> aria-describedby="nicknameHelp"</c:otherwise></c:choose>>
        <c:if test="${empty form.nicknameError}"><p class="gs-help" id="nicknameHelp">화면에 보이는 이름 2~10자</p></c:if><c:if test="${not empty form.nicknameError}"><p class="gs-field-error" id="nicknameError"><c:out value="${form.nicknameError}" /></p></c:if>
      </div>
      <button type="submit" class="gs-btn-primary gs-btn-wide">가입하기</button>
    </form>
    <p class="gs-form-foot">이미 회원이면 <a href="${ctx}/login${hasBack ? '?need=1' : ''}">로그인</a></p>
    <script src="${ctx}/assets/js/form-lock.js?v=1201a"></script>
    </div>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
