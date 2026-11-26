<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- 임시 확인용 (0-2 → 0-4). 공통 조각 미리보기 + 한글 POST·GET 확인. 0-5에서 실제 화면(Servlet → WEB-INF/views)으로 바꾼다 --%>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="레이아웃 확인" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp">
  <jsp:param name="menu" value="boxoffice" />
</jsp:include>

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <h1 class="h4 fw-bold mb-1">객석 — 레이아웃·인코딩 확인 (임시)</h1>
    <p class="small text-secondary mb-4">서버: <c:out value="${pageContext.servletContext.serverInfo}" /> · 주소 앞부분: <c:out value="${pageContext.request.contextPath}" /></p>

    <section class="border-top border-2 border-dark pt-3">
      <h2 class="h5 fw-bold">한글 폼 보내기</h2>
      <form method="post" action="${pageContext.request.contextPath}/index.jsp" class="d-flex flex-wrap gap-2 mb-2">
        <label for="wordPost" class="visually-hidden">POST로 보낼 글자</label>
        <input id="wordPost" name="word" class="form-control" style="max-width: 360px" value="객석 🎬 한글 확인">
        <button class="btn btn-dark" type="submit">POST로 보내기</button>
      </form>
      <form method="get" action="${pageContext.request.contextPath}/index.jsp" class="d-flex flex-wrap gap-2">
        <label for="wordGet" class="visually-hidden">GET으로 보낼 글자</label>
        <input id="wordGet" name="word" class="form-control" style="max-width: 360px" value="객석 🎬 한글 확인">
        <button class="btn btn-outline-dark" type="submit">GET으로 보내기</button>
      </form>

      <c:if test="${not empty param.word}">
        <dl class="row mt-4 mb-0">
          <dt class="col-sm-2 fw-normal text-secondary">요청 방식</dt>
          <dd class="col-sm-10" id="resultMethod"><c:out value="${pageContext.request.method}" /></dd>
          <dt class="col-sm-2 fw-normal text-secondary">요청 인코딩</dt>
          <dd class="col-sm-10" id="resultEncoding"><c:out value="${empty pageContext.request.characterEncoding ? '(정해지지 않음)' : pageContext.request.characterEncoding}" /></dd>
          <dt class="col-sm-2 fw-normal text-secondary">받은 글자</dt>
          <dd class="col-sm-10 fs-5" id="resultWord"><c:out value="${param.word}" /></dd>
        </dl>
      </c:if>
    </section>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
