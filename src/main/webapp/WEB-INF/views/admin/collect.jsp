<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%--
  박스오피스 수집 (01_collect, 샘플 A). CollectServlet이 넘겨주는 값:
    status(CollectStatus) · logs(CollectLog 목록) — DB를 읽었을 때만 / dbError — 못 읽었을 때만
    collectResult(CollectResult) · collectError(문장) — 방금 수집했을 때 한 번만
    fromError · toError — 입력 오류 문장, 이때 입력값은 param에서 다시 보여 줌
    firstDay·lastDay(yyyy-MM-dd) · firstDayText·lastDayText(yyyy.MM.dd) · maxDays
--%>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="박스오피스 수집" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <h1 class="h4 fw-bold mb-4">박스오피스 수집</h1>

    <section class="gs-section">
      <h2 class="gs-section-title">지금 저장된 것</h2>
      <c:choose>
        <c:when test="${dbError}">
          <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
          <p class="text-secondary mb-0">잠시 뒤 다시 시도해 주세요.</p>
        </c:when>
        <c:otherwise>
          <dl class="gs-numbers" id="collectStatus">
            <div><dt>저장한 날</dt><dd><b><fmt:formatNumber value="${status.days}" /></b>일</dd></div>
            <div>
              <dt>기간</dt>
              <dd>
                <c:choose>
                  <c:when test="${empty status.firstText}">아직 없음</c:when>
                  <c:otherwise><b><c:out value="${status.firstText}" /></b> ~ <b><c:out value="${status.lastText}" /></b></c:otherwise>
                </c:choose>
              </dd>
            </div>
            <div><dt>영화</dt><dd><b><fmt:formatNumber value="${status.movies}" /></b>편</dd></div>
            <div><dt>상세를 아직 못 받음</dt><dd><b><fmt:formatNumber value="${status.noDetailMovies}" /></b>편</dd></div>
          </dl>
        </c:otherwise>
      </c:choose>
    </section>

    <section class="gs-section">
      <h2 class="gs-section-title">기간 수집</h2>
      <form method="post" action="${pageContext.request.contextPath}/admin/collect" id="collectForm">
        <div class="row g-3 align-items-start">
          <div class="col-12 col-sm-6 col-md-3">
            <label for="from" class="form-label mb-1">시작일</label>
            <input type="date" id="from" name="from" class="form-control gs-field" required min="${firstDay}" max="${lastDay}"
                   value="<c:out value='${param.from}' />"<c:if test="${not empty fromError}"> aria-invalid="true" aria-describedby="fromError"</c:if>>
            <c:if test="${not empty fromError}"><p class="gs-field-error" id="fromError"><c:out value="${fromError}" /></p></c:if>
          </div>
          <div class="col-12 col-sm-6 col-md-3">
            <label for="to" class="form-label mb-1">종료일</label>
            <input type="date" id="to" name="to" class="form-control gs-field" required min="${firstDay}" max="${lastDay}"
                   value="<c:out value='${param.to}' />"<c:if test="${not empty toError}"> aria-invalid="true" aria-describedby="toError"</c:if>>
            <c:if test="${not empty toError}"><p class="gs-field-error" id="toError"><c:out value="${toError}" /></p></c:if>
          </div>
          <div class="col-12 col-md-auto gs-form-button">
            <button type="submit" class="gs-btn-primary" id="collectButton">수집하기</button>
          </div>
        </div>
        <p class="gs-pending" id="collectPending" role="status" hidden><span class="spinner-border spinner-border-sm" aria-hidden="true"></span><span id="collectPendingText"></span></p>
        <p class="gs-help mt-2 mb-0">한 번에 ${maxDays}일까지, <c:out value="${firstDayText}" />부터 <c:out value="${lastDayText}" />까지 받을 수 있어요. 이미 받은 날은 건너뛰어요. 전날 자료는 KOBIS가 오전까지 고치므로 낮 12시 뒤에 받아요. 끝날 때까지 몇 분 걸릴 수 있어요.</p>
      </form>
    </section>

    <c:if test="${not empty collectError}">
      <section class="gs-section" id="collectError">
        <h2 class="gs-section-title">수집하지 못했어요</h2>
        <p class="mb-0"><c:out value="${collectError}" /></p>
      </section>
    </c:if>

    <c:if test="${not empty collectResult}">
      <section class="gs-section" id="collectResult">
        <h2 class="gs-section-title">방금 수집한 결과</h2>
        <p class="fw-bold mb-1">저장 ${collectResult.savedDays}일 · 건너뜀 ${collectResult.skippedDays}일 · 실패 ${collectResult.failedDays}일 · 새 영화 ${collectResult.newMovies}편</p>
        <c:if test="${not empty collectResult.stopReason}">
          <p class="mb-1">도중에 멈췄어요: <c:out value="${collectResult.stopReason}" /> — 시도하지 않은 날 ${collectResult.notTriedDays}일</p>
        </c:if>
        <c:if test="${collectResult.failedDetails > 0}">
          <p class="mb-1">상세를 받지 못한 영화 ${collectResult.failedDetails}편 — 다음 수집 때 다시 시도해요.</p>
        </c:if>
        <c:if test="${collectResult.detailsStopped}">
          <p class="mb-1">영화 상세를 받다가 연결이 이어서 끊겨, 남은 영화의 상세는 이번에 시도하지 않았어요 — 다음 수집 때 다시 시도해요.</p>
        </c:if>
        <c:if test="${collectResult.failedDays > 0}">
          <p class="mb-1">실패한 날 — 같은 기간을 다시 수집하면 이 날만 받아요.</p>
          <ul class="mb-0">
            <c:forEach var="failure" items="${collectResult.failures}"><li><c:out value="${failure}" /></li></c:forEach>
          </ul>
        </c:if>
      </section>
    </c:if>

    <c:if test="${not dbError}">
      <section class="gs-section">
        <h2 class="gs-section-title">수집 기록</h2>
        <c:choose>
          <c:when test="${empty logs}">
            <p class="text-secondary mb-0">아직 수집한 적이 없어요.</p>
          </c:when>
          <c:otherwise>
            <div class="table-responsive">
              <table class="table table-sm align-middle mb-0" id="collectLogs">
                <thead>
                  <tr>
                    <th scope="col">시각</th><th scope="col">기간</th><th scope="col">방식</th>
                    <th scope="col" class="gs-num">저장</th><th scope="col" class="gs-num">건너뜀</th>
                    <th scope="col" class="gs-num">실패</th><th scope="col" class="gs-num">새 영화</th>
                  </tr>
                </thead>
                <tbody>
                  <c:forEach var="log" items="${logs}">
                    <tr>
                      <td class="text-nowrap"><c:out value="${log.startedText}" /></td>
                      <td class="text-nowrap"><c:out value="${log.periodText}" /></td>
                      <td class="text-nowrap"><c:out value="${log.triggerText}" /></td>
                      <td class="gs-num">${log.savedDays}</td><td class="gs-num">${log.skippedDays}</td>
                      <td class="gs-num">${log.failedDays}</td><td class="gs-num">${log.newMovies}</td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
          </c:otherwise>
        </c:choose>
      </section>
    </c:if>
  </div>
</main>

<script>
  // 요청 중 안내 (I02). 같은 요청이 두 번 도는 것은 서버가 막고(BR-17), 여기서는 지금 무엇을 하는 중인지만 보여 준다
  (function () {
    var form = document.getElementById('collectForm');
    var button = document.getElementById('collectButton');
    var pending = document.getElementById('collectPending');

    // 지난 요청의 안내와 결과를 지운다 — 남아 있으면 이번 요청도 틀린 것처럼 보인다
    function clearLast() {
      document.querySelectorAll('.gs-field-error, #collectError, #collectResult').forEach(function (el) {
        el.remove();
      });
      form.querySelectorAll('[aria-invalid]').forEach(function (el) {
        el.removeAttribute('aria-invalid');
        el.removeAttribute('aria-describedby');
      });
    }

    function endPending() {
      pending.hidden = true;
      document.getElementById('collectPendingText').textContent = '';
      button.disabled = false;
      button.textContent = '수집하기';
    }

    form.addEventListener('submit', function () {
      clearLast();
      var from = form.elements['from'].value.replaceAll('-', '.');
      var to = form.elements['to'].value.replaceAll('-', '.');
      button.disabled = true;
      button.textContent = '수집하는 중…';
      pending.hidden = false;
      document.getElementById('collectPendingText').textContent =
        (from === to ? from : from + ' ~ ' + to) + ' 수집을 요청했어요. 끝나면 결과가 나옵니다.';
    });

    // 끝나면 서버가 보낸 새 화면으로 바뀌므로 문장이 남지 않는다. 뒤로 가기로 옛 화면에 돌아왔을 때도 지운다
    window.addEventListener('pageshow', endPending);
  })();
</script>
<jsp:include page="/WEB-INF/views/common/footer.jsp" />
