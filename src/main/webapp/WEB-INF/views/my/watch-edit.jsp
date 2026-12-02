<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  관람 기록 쓰기·고치기 (05_watch-wish, FR-12). WatchEditServlet이 넘겨주는 값:
    영화를 골랐을 때 — record(WatchRecord, 번호 0이면 새로 쓰기), form(WatchForm), yearText, openText, minDay, maxDay
    아직일 때 — q(찾은 글자), found(찾은 수, 안 찾았으면 -1), rows(MovieRow 10편까지) / dbError
--%>
<c:set var="heading" value="${not empty record and record.recordId gt 0 ? '관람 기록 고치기' : '관람 기록 쓰기'}" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="${heading}" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <div class="gs-narrow">
    <h1 class="h4 fw-bold mb-3">${heading}</h1>
    <c:if test="${dbError}"><p class="gs-form-error" role="alert" id="formError">지금은 처리할 수 없어요. 잠시 뒤 다시 시도해 주세요.</p></c:if>
    <c:choose>
      <c:when test="${not empty record and not empty form}">
      <form class="gs-form" id="watchForm" method="post" action="${ctx}/my/watched/edit" data-lock-once novalidate>
        <c:choose>
          <c:when test="${record.recordId gt 0}"><input type="hidden" name="id" value="${record.recordId}"><input type="hidden" name="page" value="${listPage}"></c:when>
          <c:otherwise><input type="hidden" name="code" value="${record.movieCd}"></c:otherwise>
        </c:choose>
        <div class="gs-form-row">
          <span class="gs-form-label">영화</span>
          <p class="gs-form-movie"><c:if test="${not empty record.movieNm}"><span class="gs-ttl"><c:out value="${record.movieNm}" /></span> <span class="gs-year">(<c:out value="${yearText}" />)</span></c:if><c:if test="${record.recordId eq 0 and not dbError}"> <a class="gs-form-change" href="${ctx}/my/watched/edit">다른 영화</a></c:if><span class="gs-sub d-block"><c:out value="${openText}" /></span></p>
        </div>
        <div class="gs-form-row">
          <label for="day">관람일</label>
          <input type="date" id="day" name="day" class="form-control gs-field<c:if test="${not empty form.dayError}"> is-bad</c:if>" required min="${minDay}" max="${maxDay}" value="<c:out value='${form.day}' />"<c:choose><c:when test="${not empty form.dayError}"> aria-invalid="true" aria-describedby="dayError"</c:when></c:choose>>
          <c:if test="${not empty form.dayError}"><p class="gs-field-error" id="dayError"><c:out value="${form.dayError}" /></p></c:if>
        </div>
        <div class="gs-form-row">
          <label for="rating">평점</label>
          <input type="text" id="rating" name="rating" class="form-control gs-field<c:if test="${not empty form.ratingError}"> is-bad</c:if>" inputmode="decimal" autocomplete="off" required maxlength="10" value="<c:out value='${form.rating}' />"<c:choose><c:when test="${not empty form.ratingError}"> aria-invalid="true" aria-describedby="ratingError"</c:when><c:otherwise> aria-describedby="ratingHelp"</c:otherwise></c:choose>>
          <c:if test="${empty form.ratingError}"><p class="gs-help" id="ratingHelp">1.0~5.0, 소수 첫째 자리까지 (예: 4.5)</p></c:if><c:if test="${not empty form.ratingError}"><p class="gs-field-error" id="ratingError"><c:out value="${form.ratingError}" /></p></c:if>
        </div>
        <div class="gs-form-row">
          <label for="review">한줄평</label>
          <textarea id="review" name="review" class="form-control gs-field<c:if test="${not empty form.reviewError}"> is-bad</c:if>" rows="3"<c:choose><c:when test="${not empty form.reviewError}"> aria-invalid="true" aria-describedby="reviewError"</c:when><c:otherwise> aria-describedby="reviewHelp"</c:otherwise></c:choose>><c:out value="${form.review}" /></textarea>
          <c:if test="${empty form.reviewError}"><p class="gs-help" id="reviewHelp">쓰지 않아도 돼요. 100자까지</p></c:if><c:if test="${not empty form.reviewError}"><p class="gs-field-error" id="reviewError"><c:out value="${form.reviewError}" /></p></c:if>
        </div>
        <div class="gs-form-btns"><button type="submit" class="gs-btn-primary">저장</button><a class="gs-btn-line" href="${listUrl}">취소</a></div>
      </form>
      <script src="${ctx}/assets/js/form-lock.js?v=1201a"></script>
      </c:when>
      <c:when test="${not dbError}">
      <form class="gs-form" id="pickForm" method="get" action="${ctx}/my/watched/edit">
        <div class="gs-form-row">
          <label for="fq">어떤 영화를 보셨나요?</label>
          <div class="gs-add-row">
            <input type="search" id="fq" name="find" class="form-control gs-field" maxlength="100" placeholder="영화 제목" value="<c:out value='${q}' />" aria-describedby="fqHelp">
            <button type="submit" class="gs-btn-primary">찾기</button>
          </div>
          <p class="gs-help" id="fqHelp">10위 안에 든 적 있는 영화만 기록할 수 있어요.</p>
        </div>
      </form>
      <c:if test="${found ge 0}">
        <section id="found" aria-labelledby="foundTitle">
          <h2 class="gs-section-title" id="foundTitle">찾은 영화 ${found}편<c:if test="${found gt rows.size()}"> 중 ${rows.size()}편</c:if></h2>
          <c:choose>
            <c:when test="${empty rows}"><p class="gs-sub">찾는 영화가 없어요. 글자를 줄여 보세요.</p></c:when>
            <c:otherwise>
              <ul class="gs-pick-list">
                <c:forEach var="row" items="${rows}"><li><a class="gs-pick-row" href="${ctx}/my/watched/edit?code=${row.movieCd}"><span class="gs-pick-name"><span class="gs-ttl"><c:out value="${row.movieNm}" /></span> <span class="gs-year">(<c:out value="${row.yearText}" />)</span></span><span>고르기 ›</span></a></li></c:forEach>
              </ul>
            </c:otherwise>
          </c:choose>
        </section>
      </c:if>
      <p class="gs-form-foot"><a href="${ctx}/my/watched">관람 기록으로</a></p>
      </c:when>
    </c:choose>
    </div>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
