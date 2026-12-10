-- 261207 programs.openedAt 추가·채우기 (#38, 결정 0015 '일주일' 정책)
-- openedAt = 프로그램을 처음 판매(ACTIVE)로 바꾼 시각(UTC). NULL 이면 오픈 전 → 예약 확인 없이 행째 지울 수 있다
-- 서비스 서버 DB 는 12/6 에 칸을 추가했다. 1번은 칸이 없는 DB(개발 서버 등)에서만 실행한다

-- 1. 칸 추가 (칸이 없는 DB 만)
ALTER TABLE nirvana_program.programs
  ADD COLUMN `openedAt` DATETIME NULL COMMENT '처음 판매(ACTIVE)로 바꾼 시각. NULL = 오픈 전' AFTER `adminSuspendedAt`;

-- 2. 기존 프로그램 채우기 (모든 DB, 여러 번 실행해도 된다)
-- 앱은 이 칸을 추가한 뒤의 첫 ACTIVE 전환부터 채운다. 그 전에 판매했던 프로그램은 언제 열었는지 모른다
-- 오픈 전으로 잘못 보면 예약 확인 없이 지워질 수 있으므로, 판매 중이거나 회차가 있는 프로그램은 등록 시각에 연 것으로 본다
UPDATE nirvana_program.programs p
SET p.openedAt = p.createdAt
WHERE p.openedAt IS NULL
  AND (p.status = 'ACTIVE'
       OR EXISTS (SELECT 1 FROM nirvana_program.programSchedules s WHERE s.programId = p.id));
