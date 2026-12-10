-- 261210 programs.category 를 5개 유형으로 교체 (#112)
-- 실행은 직접 한다. 예약 programReferences.category 등 받는 쪽 DB 를 먼저 바꾼 뒤 이 서비스를 배포한다
-- 옛 값 이전: OVERNIGHT·DAY → TEMPLE_STAY, REST → MINDFULNESS, EXPERIENCE → OTHER

UPDATE nirvana_program.programs SET category = 'TEMPLE_STAY' WHERE category IN ('OVERNIGHT','DAY');
UPDATE nirvana_program.programs SET category = 'MINDFULNESS' WHERE category = 'REST';
UPDATE nirvana_program.programs SET category = 'OTHER'       WHERE category = 'EXPERIENCE';

-- 아래 SELECT 결과에 옛 값이 하나라도 있으면 ALTER 는 실행하지 말 것
SELECT category, COUNT(*) FROM nirvana_program.programs GROUP BY category;

ALTER TABLE nirvana_program.programs
  MODIFY COLUMN `category` ENUM('TEMPLE_STAY','TEMPLE_FOOD','MINDFULNESS','SEON_MUDO','OTHER') NOT NULL
  COMMENT '템플스테이/사찰음식/마음챙김/선무도/그 밖의 수행';
