// 영화 상세 흥행 추이 (03_movies) — 화면의 표(#trend)를 읽어 Chart.js로 그리고, 차트/표 탭을 켠다.
// Chart.js를 못 받았으면 아무것도 하지 않는다: 탭은 숨은 채, 표는 보이는 채로 남는다 (M20).
(function () {
  var table = document.getElementById('trend');
  if (!table || typeof Chart === 'undefined') {
    return;
  }

  var FOLD = 30; // 10위 밖이 이보다 길면 차트에서는 한 칸으로 접는다 (F8)
  var labels = [];
  var counts = [];
  var totals = [];
  var last = null;

  function push(label, count, total) {
    labels.push(label);
    counts.push(count);
    totals.push(total);
  }

  // '2026-11-30' → UTC 날짜. 시간대 때문에 하루가 밀리지 않게 한다
  function toDay(iso) {
    return new Date(iso + 'T00:00:00Z');
  }

  function text(day) {
    return String(day.getUTCFullYear()).slice(2) + '.' + (day.getUTCMonth() + 1) + '.' + day.getUTCDate();
  }

  table.querySelectorAll('tbody tr').forEach(function (tr) {
    if (tr.dataset.gap) {
      var gap = Number(tr.dataset.gap);
      if (gap > FOLD) {
        push('… ' + gap + '일', null, null);
        return;
      }
      for (var i = 1; i <= gap; i++) {
        push(text(new Date(last.getTime() + i * 86400000)), null, null);
      }
      return;
    }
    last = toDay(tr.dataset.day);
    push(text(last), Number(tr.dataset.cnt), Number(tr.dataset.acc));
  });

  function man(value) {
    return value >= 10000 ? (value / 10000).toLocaleString('ko-KR') + '만' : value.toLocaleString('ko-KR');
  }

  var fewDays = table.querySelectorAll('tr[data-day]').length < 8;
  var alone = totals.map(function (value, i) {
    // 앞뒤가 모두 비어 있으면 선이 안 그려지므로 점으로 보인다
    return value !== null && (totals[i - 1] === undefined || totals[i - 1] === null) && (totals[i + 1] === undefined || totals[i + 1] === null);
  });

  try {
    new Chart(document.getElementById('trendChart'), {
      data: {
        labels: labels,
        datasets: [
          {
            type: 'line', label: '누적 관객', data: totals, yAxisID: 'total',
            borderColor: '#55489E', backgroundColor: '#55489E', borderWidth: 2.5, spanGaps: false,
            pointRadius: function (c) { return fewDays || alone[c.dataIndex] ? 4 : 0; }, pointHoverRadius: 5
          },
          { type: 'bar', label: '그날 관객', data: counts, yAxisID: 'count', backgroundColor: '#8A8A8A', maxBarThickness: 48 }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: false,
        interaction: { mode: 'index', intersect: false },
        plugins: {
          legend: { display: false },
          tooltip: { callbacks: { label: function (c) { return c.dataset.label + ' ' + c.parsed.y.toLocaleString('ko-KR') + '명'; } } }
        },
        scales: {
          x: { grid: { display: false }, ticks: { maxRotation: 0, autoSkipPadding: 16 } },
          count: { position: 'left', beginAtZero: true, ticks: { callback: man, maxTicksLimit: 6, precision: 0 }, grid: { color: '#EAEAEA' } },
          total: { position: 'right', beginAtZero: true, ticks: { callback: man, maxTicksLimit: 6, precision: 0, color: '#55489E' }, grid: { display: false } }
        }
      }
    });
  } catch (e) {
    return; // 그리다 실패하면 표만 남긴다
  }

  var tabs = Array.prototype.slice.call(document.querySelectorAll('#trendTabs [role=tab]'));

  function select(tab, focus) {
    tabs.forEach(function (t) {
      var on = t === tab;
      t.setAttribute('aria-selected', String(on));
      t.tabIndex = on ? 0 : -1;
      document.getElementById(t.getAttribute('aria-controls')).hidden = !on;
    });
    if (focus) {
      tab.focus();
    }
  }

  tabs.forEach(function (tab, i) {
    tab.addEventListener('click', function () {
      select(tab, false);
    });
    tab.addEventListener('keydown', function (event) {
      var move = { ArrowRight: 1, ArrowLeft: -1 }[event.key];
      if (move) {
        event.preventDefault();
        select(tabs[(i + move + tabs.length) % tabs.length], true);
      }
    });
  });

  document.getElementById('trendTabs').hidden = false;
  select(tabs[0], false);
})();
