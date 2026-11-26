// UserPromptSubmit 훅: 이 폴더에서 연 Claude Code 세션의 모든 프롬프트를
// records/prompt-log.md에 원문 그대로 P001, P002… 번호를 붙여 누적 기록한다.
// 기록이 실패해도 프롬프트 처리는 막지 않도록 오류는 모두 무시한다.
const fs = require('fs');
const path = require('path');

const LOG_FILE = path.resolve(__dirname, '..', '..', 'records', 'prompt-log.md');
const HEADER = [
  '# 프롬프트 로그 (자동 기록)',
  '',
  '> `.claude/hooks/log-prompt.cjs` 훅이 이 폴더에서 연 Claude Code 세션의 모든 프롬프트를 원문 그대로 추가합니다. 손으로 고치지 마세요.',
  '> 보고서와 기록 파일에서는 `P001` 같은 번호로 인용합니다.',
  '',
].join('\n');

const pad = (n) => String(n).padStart(2, '0');

function timestamp(d) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function nextId(log) {
  const ids = [...log.matchAll(/^### \[P(\d+)\]/gm)].map((m) => Number(m[1]));
  return (ids.length ? Math.max(...ids) : 0) + 1;
}

// 프롬프트 안의 ``` 보다 긴 펜스를 써야 코드 블록이 깨지지 않는다
function fenceFor(text) {
  const longest = Math.max(0, ...(text.match(/`+/g) || []).map((s) => s.length));
  return '`'.repeat(Math.max(3, longest + 1));
}

let raw = '';
process.stdin.setEncoding('utf8');
process.stdin.on('data', (chunk) => (raw += chunk));
process.stdin.on('end', () => {
  try {
    const input = JSON.parse(raw);
    const prompt = String(input.prompt || '')
      .replace(/<pasted_content[^>]*>/g, '[붙여넣은 내용 시작]')
      .replace(/<\/pasted_content[^>]*>/g, '[붙여넣은 내용 끝]')
      .trim();
    if (!prompt) return;

    fs.mkdirSync(path.dirname(LOG_FILE), { recursive: true });
    const log = fs.existsSync(LOG_FILE) ? fs.readFileSync(LOG_FILE, 'utf8') : '';
    const id = `P${String(nextId(log)).padStart(3, '0')}`;
    const session = String(input.session_id || '').slice(0, 8);
    const fence = fenceFor(prompt);
    const entry = `\n### [${id}] ${timestamp(new Date())} · 세션 ${session}\n\n${fence}text\n${prompt}\n${fence}\n`;

    fs.appendFileSync(LOG_FILE, (log ? '' : HEADER) + entry, 'utf8');
    process.stdout.write(JSON.stringify({
      hookSpecificOutput: {
        hookEventName: 'UserPromptSubmit',
        additionalContext: `[prompt-log] 이 프롬프트는 records/prompt-log.md에 ${id}로 기록됨`,
      },
    }));
  } catch {
    // 기록 실패는 무시한다
  }
});
