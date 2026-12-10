-- 261208 templeMedia.mediaUrl 추가 (#25)
-- 프론트가 media 에 올린 뒤 받은 주소를 그대로 저장한다. uuid 만으로는 확장자를 몰라 주소를 만들 수 없다 (12/8 결정)
-- 개발·서비스 서버 DB 는 반영 완료. 칸이 없는 DB(로컬 등)에서만 실행한다. templeMedia 가 비어 있어야 NOT NULL 로 바로 추가된다
-- [확인 필요] 팀 DDL(nirvana-docs 04_temple.sql)에는 아직 이 칸이 없다

ALTER TABLE nirvana_temple.templeMedia
  ADD COLUMN `mediaUrl` VARCHAR(500) NOT NULL COMMENT 'media 서비스가 준 이미지 주소 (media/{mediaUuid}.확장자)' AFTER `sortOrder`;
