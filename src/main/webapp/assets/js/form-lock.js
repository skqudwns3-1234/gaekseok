// 두 번 눌러 같은 요청이 두 번 가지 않게 — <form data-lock-once>의 보내기 버튼을 잠근다 (서버와 DB도 막는다).
// 뒤로 가기로 돌아오면 다시 풀린다. (04_member, W4)
document.querySelectorAll('form[data-lock-once]').forEach(function (form) {
  var button = form.querySelector('button[type="submit"]');
  form.addEventListener('submit', function (event) {
    if (button.disabled) {
      event.preventDefault();
      return;
    }
    button.disabled = true;
  });
  window.addEventListener('pageshow', function () {
    button.disabled = false;
  });
});
