<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%--
  공통 바닥 (0-4): 출처 표시(FR-19, KOBIS 약관) + Bootstrap JS + </body></html>.
  header.jsp가 연 <html>·<body>를 여기서 닫는다 — 이 파일에서 <html>을 다시 열지 않는다.
--%>
<footer class="gs-footer mt-auto">
  <div class="container gs-container d-flex flex-wrap justify-content-between gap-2">
    <span>데이터 출처: <a href="https://www.kobis.or.kr/kobisopenapi/homepg/main/main.do" target="_blank" rel="noopener noreferrer">영화진흥위원회 영화관입장권 통합전산망 오픈API</a></span>
    <span>웹서비스 개발 과제용 비상업 서비스입니다</span>
  </div>
</footer>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
