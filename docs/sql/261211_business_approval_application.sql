-- 운영자 가입 심사 접수를 Kafka 로 받으면서 businessApprovalRequests 에 칸 2개를 추가한다 (#133)
-- 실행은 직접 한다. 새 코드를 배포하기 전에 먼저 실행해야 접수가 실패하지 않는다
-- certificateMediaUuid 는 지우지 않는다 (대표 파일 = fileUuids 의 첫 번째, 관리자 화면 호환)
-- 기존 행은 두 칸이 NULL 이다 (applicationUuid UNIQUE 는 NULL 을 여러 개 허용한다)

ALTER TABLE nirvana_temple.businessApprovalRequests
    ADD COLUMN applicationUuid CHAR(36) NULL COMMENT 'Auth 가입 신청 번호. 중복 접수 방지' AFTER uuid,
    ADD COLUMN fileUuids JSON NULL COMMENT '증빙 파일 UUID 1~5개 (Auth ownerApplications.fileUuids 와 같다)' AFTER certificateMediaUuid,
    ADD UNIQUE KEY uk_businessApprovalRequests_applicationUuid (applicationUuid);

-- 팀 DDL(nirvana-docs 의 04_temple.sql)에도 같은 두 칸과 UNIQUE 키를 businessApprovalRequests 에 반영한다
