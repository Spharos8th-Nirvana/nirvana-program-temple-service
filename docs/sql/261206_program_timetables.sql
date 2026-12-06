-- 261206 programTimetables + programs 상세 컬럼 3개 (#40, 설계안 4장 그대로)
USE nirvana_program;

-- 12/2 결정: 프로그램 상세 화면용 컬럼 3개. 기존 행이 있으므로 모두 NULL 허용
ALTER TABLE programs
  ADD COLUMN summary      VARCHAR(200) NULL COMMENT '한 줄 소개' AFTER description,
  ADD COLUMN preparation  TEXT         NULL COMMENT '준비물' AFTER rules,
  ADD COLUMN contactEmail VARCHAR(254) NULL COMMENT '문의 이메일(사찰 공용 주소 권장, 공개 조회 노출)' AFTER preparation;

CREATE TABLE `programTimetables` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `programId` BIGINT NOT NULL,
  `scheduleId` BIGINT NULL COMMENT 'NULL = 프로그램 공통 일정. 값 = 그 회차 전용 일정(로직 미구현)',
  `dayNo` INT NOT NULL DEFAULT 1 COMMENT '몇 일차. 당일형은 1',
  `startTime` TIME NOT NULL COMMENT '한국 시각',
  `endTime` TIME NOT NULL COMMENT '한국 시각',
  `title` VARCHAR(100) NOT NULL COMMENT '활동 이름 (예: 새벽 예불)',
  `description` VARCHAR(500) NULL,
  `createdBy` CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `createdAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `IX_programTimetables_program_day` (`programId`, `scheduleId`, `dayNo`, `startTime`),
  CONSTRAINT `FK_programs_TO_programTimetables` FOREIGN KEY (`programId`) REFERENCES `programs` (`id`),
  CONSTRAINT `FK_programSchedules_TO_programTimetables` FOREIGN KEY (`scheduleId`) REFERENCES `programSchedules` (`id`),
  CONSTRAINT `CK_programTimetables_dayNo` CHECK (`dayNo` >= 1),
  CONSTRAINT `CK_programTimetables_time` CHECK (`endTime` > `startTime`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='프로그램 하루 일정표. 수정은 프로그램(또는 회차) 단위로 통째 교체한다';
