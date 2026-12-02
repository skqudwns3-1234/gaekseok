<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  공통 오류 화면 (0-6, R1). web.xml의 error-page가 403·404·400·405·500과 잡지 않은 예외를 여기로 보낸다.
  Tomcat이 request에 담아 주는 값 중 상태 코드만 쓴다. 예외 이름·메시지·주소는 화면에 내지 않는다
  (원인은 서버 로그에서 본다 — EX-22, 체크리스트 2.9).
--%>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}" />
<c:if test="${empty code}"><c:set var="code" value="500" /></c:if>

<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="오류" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-5">
    <p class="text-secondary mb-2" id="errorCode">오류 <c:out value="${code}" /></p>
    <c:choose>
      <c:when test="${code == 404}">
        <h1 class="h4 fw-bold mb-2">찾는 페이지가 없어요.</h1>
        <p class="mb-4">주소를 다시 확인하거나 홈에서 다시 찾아 주세요.</p>
      </c:when>
      <c:when test="${code == 403}">
        <h1 class="h4 fw-bold mb-2">권한이 없어요.</h1>
        <p class="mb-4">이 화면을 볼 수 있는 사람만 들어올 수 있어요. 권한을 막 받았다면 로그아웃했다가 다시 로그인해 주세요.</p>
      </c:when>
      <c:otherwise>
        <h1 class="h4 fw-bold mb-2">문제가 생겼어요.</h1>
        <p class="mb-4">잠시 뒤 다시 시도해 주세요.</p>
      </c:otherwise>
    </c:choose>
    <a class="gs-btn-primary" href="${pageContext.request.contextPath}/">홈으로</a>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
