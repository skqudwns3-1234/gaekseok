<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  첫 화면 (0-5 임시: DB 연결 확인). HomeServlet이 넘겨주는 값:
    status  — DbStatus (databaseName·version·dbTime·tables·tableCount), 성공했을 때만
    dbError — true, DB를 읽지 못했을 때만
  2단계(홈)에서 박스오피스 화면으로 바꾼다.
--%>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="홈" />
</jsp:include>
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="flex-grow-1">
  <div class="container gs-container py-4">
    <h1 class="h4 fw-bold mb-4">객석</h1>

    <section class="border-top border-2 border-dark pt-3">
      <h2 class="h5 fw-bold mb-3">DB 연결 확인 <span class="fs-6 fw-normal text-secondary">(0단계 임시 화면)</span></h2>

      <c:choose>
        <c:when test="${dbError}">
          <p class="fw-bold mb-1">DB에 연결할 수 없습니다.</p>
          <p class="text-secondary mb-0">잠시 뒤 다시 시도해 주세요.</p>
        </c:when>
        <c:otherwise>
          <dl class="row mb-4">
            <dt class="col-4 col-sm-2 fw-normal text-secondary">DB 이름</dt>
            <dd class="col-8 col-sm-10" id="dbName"><c:out value="${status.databaseName}" /></dd>
            <dt class="col-4 col-sm-2 fw-normal text-secondary">MySQL 버전</dt>
            <dd class="col-8 col-sm-10" id="dbVersion"><c:out value="${status.version}" /></dd>
            <dt class="col-4 col-sm-2 fw-normal text-secondary">DB 시각</dt>
            <dd class="col-8 col-sm-10" id="dbTime"><c:out value="${status.dbTime}" /></dd>
            <dt class="col-4 col-sm-2 fw-normal text-secondary">표 수</dt>
            <dd class="col-8 col-sm-10" id="tableCount"><c:out value="${status.tableCount}" />개</dd>
          </dl>

          <c:choose>
            <c:when test="${status.tableCount == 0}">
              <p class="text-secondary mb-0">표가 없습니다.</p>
            </c:when>
            <c:otherwise>
              <div class="table-responsive">
                <table class="table table-sm align-middle mb-0" id="tableList">
                  <thead class="border-top border-dark">
                    <tr>
                      <th scope="col" class="fw-bold">표 이름</th>
                      <th scope="col" class="fw-bold">설명</th>
                    </tr>
                  </thead>
                  <tbody>
                    <c:forEach var="t" items="${status.tables}">
                      <tr>
                        <td class="text-nowrap"><c:out value="${t.name}" /></td>
                        <td><c:out value="${t.comment}" /></td>
                      </tr>
                    </c:forEach>
                  </tbody>
                </table>
              </div>
            </c:otherwise>
          </c:choose>
        </c:otherwise>
      </c:choose>
    </section>
  </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
