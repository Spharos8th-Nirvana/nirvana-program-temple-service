-- 261207 templeGates 사본 채우기 (#22)
-- 회차 개설 시 사찰 동시간 최대 수용 인원을 templeGates 에서 읽는다
-- 앱은 사찰 등록·수정·상태 변경 때부터 사본을 채우므로, 그 전에 있던 사찰은 이 SQL 로 한 번 채운다
-- 두 스키마를 모두 읽고 쓸 수 있는 관리자 계정으로 실행한다 (앱 계정은 자기 스키마만 가진다)
-- sourceVersion 이 더 큰 행은 건드리지 않으므로 여러 번 실행해도 된다

INSERT INTO nirvana_program.templeGates
  (templeUuid, templeName, status, statusChanging, maxConcurrentCapacity, sourceVersion)
SELECT t.uuid, t.name, t.status, t.statusChanging, t.maxConcurrentCapacity, t.version
FROM nirvana_temple.temples t
WHERE t.deletedAt IS NULL
ON DUPLICATE KEY UPDATE
  templeName            = IF(VALUES(sourceVersion) > sourceVersion, VALUES(templeName), templeName),
  status                = IF(VALUES(sourceVersion) > sourceVersion, VALUES(status), status),
  statusChanging        = IF(VALUES(sourceVersion) > sourceVersion, VALUES(statusChanging), statusChanging),
  maxConcurrentCapacity = IF(VALUES(sourceVersion) > sourceVersion, VALUES(maxConcurrentCapacity), maxConcurrentCapacity),
  sourceVersion         = GREATEST(VALUES(sourceVersion), sourceVersion);

-- 확인
SELECT g.templeUuid, g.templeName, g.status, g.maxConcurrentCapacity, g.sourceVersion
FROM nirvana_program.templeGates g;
