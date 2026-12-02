-- =====================================================================
-- 002_allow_tied_rank.sql — 공동 순위를 저장할 수 있게 (P108–P109, E08)
-- 왜: 2026-06-24에 실제로 공동 2위가 있음(관객 34,938명으로 같음). 001의 UNIQUE(target_dt, rank_no)에 막혀
--     그날 10줄을 저장할 수 없음. 설계 때 83일 실측의 "동순위 0건"(K2)이 늘 맞는 것은 아니었음
-- 무엇: UNIQUE를 같은 칸의 일반 인덱스로 바꿈. 같은 날 같은 영화는 PRIMARY KEY가 계속 막음
--       저장된 줄은 바꾸거나 지우지 않는다
-- 실행: mysql -u root -p --default-character-set=utf8mb4 -e "source db/002_allow_tied_rank.sql"
--       두 번 실행하면 ERROR 1091(지울 인덱스 없음)로 멈추고 아무것도 바뀌지 않는다
-- 되돌리려면: 공동 순위 줄이 하나도 없을 때만 다시 UNIQUE로 바꿀 수 있다
-- =====================================================================

USE boxoffice;

-- 한 문장이라 둘 다 되거나 둘 다 안 된다
ALTER TABLE daily_box_offices
  DROP INDEX uq_dbo_date_rank,
  ADD INDEX ix_dbo_date_rank (target_dt, rank_no);

SELECT index_name, non_unique, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS columns_in_index
  FROM information_schema.statistics
 WHERE table_schema = 'boxoffice' AND table_name = 'daily_box_offices'
 GROUP BY index_name, non_unique
 ORDER BY index_name;
