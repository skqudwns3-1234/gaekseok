-- 시연용 자료 되돌리기 — 회원 example1의 관람 기록·찜만 모두 지운다 (회원은 남김)
-- 지우는 작업이므로 실행 전에 사용자에게 확인한다 (CLAUDE.md)

SET @m = (SELECT member_id FROM members WHERE login_id = 'example1');

DELETE FROM watch_records WHERE member_id = @m;
DELETE FROM wishes WHERE member_id = @m;
