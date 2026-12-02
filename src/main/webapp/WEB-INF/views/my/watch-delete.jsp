<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  관람 기록 지우기 확인 (05_watch-wish, Y7). WatchDeleteServlet이 넘겨주는 값: record, dayText, yearText / dbError
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="기록 지우기" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <div class="gs-narrow">
    <h1 class="h4 fw-bold mb-3">${dbError ? '기록 지우기' : '이 기록을 지울까요?'}</h1>
    <c:choose>
      <c:when test="${dbError}"><p class="gs-form-error" role="alert" id="formError">지금은 처리할 수 없어요. 잠시 뒤 다시 시도해 주세요.</p></c:when>
      <c:otherwise>
      <form class="gs-form" id="deleteForm" method="post" action="${ctx}/my/watched/delete" data-lock-once>
        <input type="hidden" name="id" value="${record.recordId}"><input type="hidden" name="page" value="${listPage}">
        <p class="gs-form-movie mb-1"><span class="gs-ttl"><c:out value="${record.movieNm}" /></span> <span class="gs-year">(<c:out value="${yearText}" />)</span></p>
        <p class="gs-sub mb-1"><c:out value="${dayText}" /> · 평점 <c:out value="${record.rating}" /></p>
        <c:if test="${not empty record.review}"><p class="gs-review mb-2"><c:out value="${record.review}" /></p></c:if>
        <p class="gs-sub mb-3">지우면 되돌릴 수 없어요.</p>
        <div class="gs-form-btns"><button type="submit" class="gs-btn-primary">지우기</button><a class="gs-btn-line" href="${listUrl}">취소</a></div>
      </form>
      <script src="${ctx}/assets/js/form-lock.js?v=1201a"></script>
      </c:otherwise>
    </c:choose>
    </div>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
