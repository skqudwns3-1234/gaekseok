// 흥행 비교 (06_compare) — 화면의 전체 표(#allDays)를 읽어 선을 겹쳐 그린다.
// Chart.js를 못 받았으면 차트 자리는 숨은 채, 표는 펼쳐 둔다.
(function () {
  var table = document.getElementById('allDays');
  if (!table) {
    return;
  }
  if (typeof Chart === 'undefined') {
    document.getElementById('allBox').open = true;
    return;
  }

  var canvas = document.getElementById('cmpChart');
  var rank = canvas.dataset.metric === 'rank';
  var names = Array.prototype.map.call(table.querySelectorAll('thead .gs-ttl'), function (el) {
    return el.textContent.trim();
  });
  // 색 + 굵기 + 점선으로 나눠 색을 못 봐도 구분된다 (Compare3)
  var styles = [
    { borderColor: '#55489E', borderWidth: 3 },
    { borderColor: '#111111', borderWidth: 2 },
    { borderColor: '#8A8A8A', borderWidth: 2, borderDash: [6, 4] }
  ];
  var labels = [];
  var lines = names.map(function () { return []; });
  table.querySelectorAll('tbody tr').forEach(function (tr, i) {
    labels.push(i + 1);
    tr.querySelectorAll('td').forEach(function (td, j) {
      lines[j].push(td.dataset.v === '' ? null : Number(td.dataset.v));
    });
  });

  function man(value) {
    return value >= 10000 ? (value / 10000).toLocaleString('ko-KR') + '만' : value.toLocaleString('ko-KR');
  }

  function isAlone(line, i) {
    // 앞뒤가 비어 있으면 선이 안 그려지므로 점으로 보인다
    return line[i] !== null && (i === 0 || line[i - 1] === null) && (i === line.length - 1 || line[i + 1] === null);
  }

  document.getElementById('chartBox').hidden = false;
  try {
    new Chart(canvas, {
      type: 'line',
      data: {
        labels: labels,
        datasets: lines.map(function (line, i) {
          return {
            label: names[i], data: line, spanGaps: false, clip: 6, // 끝에 닿은 선(1위)이 잘리지 않게 (V2)
            borderColor: styles[i].borderColor, backgroundColor: styles[i].borderColor,
            borderWidth: styles[i].borderWidth, borderDash: styles[i].borderDash || [],
            pointRadius: function (c) { return isAlone(line, c.dataIndex) ? 4 : 0; }, pointHoverRadius: 4
          };
        })
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: false,
        interaction: { mode: 'index', intersect: false },
        plugins: {
          legend: { display: false },
          tooltip: {
            callbacks: {
              title: function (items) { return items[0].label + '일차'; },
              label: function (c) { return c.dataset.label + ' ' + c.parsed.y.toLocaleString('ko-KR') + (rank ? '위' : '명'); }
            }
          }
        },
        scales: {
          x: { grid: { display: false }, title: { display: true, text: '개봉 N일차' }, ticks: { maxRotation: 0, autoSkipPadding: 16 } },
          y: rank
            ? { reverse: true, min: 1, max: 10, ticks: { stepSize: 1, callback: function (v) { return v + '위'; } }, grid: { color: '#EAEAEA' } }
            : { beginAtZero: true, ticks: { callback: man, maxTicksLimit: 6, precision: 0 }, grid: { color: '#EAEAEA' } }
        }
      }
    });
  } catch (e) {
    document.getElementById('chartBox').hidden = true;
    document.getElementById('allBox').open = true;
  }
})();
