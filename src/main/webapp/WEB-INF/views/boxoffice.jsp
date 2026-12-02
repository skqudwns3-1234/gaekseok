<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  날짜별 박스오피스 (02_boxoffice, FR-04). BoxOfficeServlet이 넘겨주는 값:
    box(BoxOfficePage) — DB를 읽었을 때만 / dbError — 못 읽었을 때만
  box.rows가 비면 box.emptyTitle·emptyText를 보여 준다 (자료 없음·못 받음·받는 중).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="박스오피스" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp">
  <jsp:param name="menu" value="boxoffice" />
</jsp:include>

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <h1 class="h4 fw-bold mb-3">날짜별 박스오피스</h1>

    <c:choose>
      <c:when test="${dbError}">
        <div class="gs-empty" id="emptyBox">
          <p class="fw-bold mb-1">DB에 연결할 수 없어요.</p>
          <p class="mb-0">잠시 뒤 다시 시도해 주세요.</p>
        </div>
      </c:when>
      <c:otherwise>

        <c:if test="${not empty box.dateIso}">
          <form class="gs-datenav" id="dateForm" method="get" action="${ctx}/boxoffice">
            <c:choose>
              <c:when test="${not empty box.prevIso}"><a class="gs-step" href="${ctx}/boxoffice?date=${box.prevIso}" data-day="${box.prevIso}"><span class="visually-hidden">이전 날</span><span aria-hidden="true">‹</span> ${box.prevText}</a></c:when>
              <c:otherwise><span class="gs-step off">첫 날</span></c:otherwise>
            </c:choose>
            <div class="pick">
              <label for="date" class="visually-hidden">날짜</label>
              <input type="date" id="date" name="date" class="form-control gs-field" value="${box.dateIso}" min="${box.firstIso}" max="${box.lastIso}" required>
              <button type="submit" class="gs-btn-primary">보기</button>
            </div>
            <c:choose>
              <c:when test="${not empty box.nextIso}"><a class="gs-step" href="${ctx}/boxoffice?date=${box.nextIso}" data-day="${box.nextIso}"><span class="visually-hidden">다음 날</span>${box.nextText} <span aria-hidden="true">›</span></a></c:when>
              <c:otherwise><span class="gs-step off">마지막 날</span></c:otherwise>
            </c:choose>
          </form>
          <p class="gs-pending mb-3" id="loadPending" role="status" hidden><span class="spinner-border spinner-border-sm" aria-hidden="true"></span><span id="loadPendingText"></span></p>
        </c:if>

        <c:if test="${not empty box.notice}">
          <p class="gs-notice" id="notice"><c:out value="${box.notice}" /></p>
        </c:if>

        <c:choose>
          <c:when test="${empty box.rows}">
            <div class="gs-empty" id="emptyBox">
              <p class="fw-bold mb-1"><c:out value="${box.emptyTitle}" /></p>
              <p class="mb-0"><c:out value="${box.emptyText}" />
                <c:if test="${not empty box.latestIso}"><a href="${ctx}/boxoffice?date=${box.latestIso}">저장된 가장 최근 날(<c:out value="${box.latestText}" />) 보기</a></c:if>
              </p>
            </div>
          </c:when>
          <c:otherwise>
            <div class="gs-cols">
              <section aria-labelledby="topTitle">
                <div class="gs-top-head"><h2 id="topTitle"><c:out value="${box.dateText}" /></h2></div>
                <jsp:include page="/WEB-INF/views/common/rank-table.jsp" />
              </section>
              <c:if test="${box.comparable}">
                <jsp:include page="/WEB-INF/views/common/rank-changes.jsp">
                  <jsp:param name="heading" value="전날과 달라진 순위" />
                </jsp:include>
              </c:if>
            </div>
          </c:otherwise>
        </c:choose>
      </c:otherwise>
    </c:choose>
  </div>
</main>

<script>
  // 처음 여는 날짜는 KOBIS에서 받아 오느라 몇 초 걸린다. 0.3초 넘게 걸릴 때만 불러오는 중이라고 알린다 (I02와 같은 방식)
  (function () {
    var form = document.getElementById('dateForm');
    if (!form) {
      return;
    }
    var pending = document.getElementById('loadPending');
    var text = document.getElementById('loadPendingText');
    var timer = null;
    var unlock = null;
    var locked = false;

    // 이미 부르는 중이면 또 보내지 않는다 — 두 번째 요청은 "받는 중이에요"를 받아 그 화면이 보이게 된다 (S2).
    // 브라우저의 중지를 눌러 화면이 그대로 남을 수 있으므로 15초 뒤에는 풀어 준다
    function lock(event) {
      if (locked) {
        event.preventDefault();
        return false;
      }
      locked = true;
      unlock = setTimeout(end, 15000);
      return true;
    }

    function start(day) {
      clearTimeout(timer);
      timer = setTimeout(function () {
        // 지난 안내가 남아 있으면 이번 것도 안 되는 것처럼 보인다
        document.querySelectorAll('#notice, #emptyBox').forEach(function (el) {
          el.hidden = true;
        });
        text.textContent = day.replaceAll('-', '.') + ' 자료를 불러오고 있어요. 처음 여는 날짜는 몇 초 걸릴 수 있어요.';
        pending.hidden = false;
      }, 300);
    }

    function end() {
      clearTimeout(timer);
      clearTimeout(unlock);
      locked = false;
      pending.hidden = true;
      text.textContent = '';
      document.querySelectorAll('#notice, #emptyBox').forEach(function (el) {
        el.hidden = false;
      });
    }

    form.addEventListener('submit', function (event) {
      if (!lock(event)) {
        return;
      }
      start(form.elements['date'].value);
    });
    form.querySelectorAll('a[data-day]').forEach(function (link) {
      link.addEventListener('click', function (event) {
        // 새 탭·새 창으로 여는 것은 이 화면이 바뀌지 않으므로 알리지 않는다
        if (event.button === 0 && !event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey) {
          if (lock(event)) {
            start(link.dataset.day);
          }
        }
      });
    });
    // 끝나면 새 화면으로 바뀐다. 뒤로 가기로 옛 화면에 돌아왔을 때도 지운다
    window.addEventListener('pageshow', end);
  })();
</script>
<jsp:include page="/WEB-INF/views/common/footer.jsp" />
