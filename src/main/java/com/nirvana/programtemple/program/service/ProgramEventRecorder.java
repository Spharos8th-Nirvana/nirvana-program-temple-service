package com.nirvana.programtemple.program.service;

import static com.nirvana.programtemple.common.outbox.OutboxMessageFactory.fields;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramMedia;
import com.nirvana.programtemple.program.entity.ProgramOutboxEvent;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleSale;
import com.nirvana.programtemple.program.entity.ScheduleSlot;
import com.nirvana.programtemple.program.entity.TempleGate;
import com.nirvana.programtemple.program.repository.ProgramMediaRepository;
import com.nirvana.programtemple.program.repository.ProgramOutboxEventRepository;
import com.nirvana.programtemple.program.repository.TempleGateRepository;

import lombok.RequiredArgsConstructor;

// 프로그램·회차 이벤트를 nirvana_program.outboxEvents 에 저장한다. 업무 변경과 같은 트랜잭션에서 불러야 한다
// 토픽은 OutboxTopics 가 이벤트 이름으로 정한다 (예: ProgramUpserted → nirvana.program.program-upserted,
// ScheduleCreated·ScheduleCapacityChanged·ScheduleSaleStatusChanged → nirvana.program.schedule-lifecycle). 파티션 키 aggregateUuid
// 예약용(#23): ScheduleCreated·ScheduleCapacityChanged·ScheduleSaleStatusChanged (PRG-X-004~006, BK-48)
// 화면 조회 모델용(#55): ProgramUpserted·ProgramStatusChanged·ScheduleUpserted. [임의] payload 는 카탈로그 테이블 칸 기준
@Component
@RequiredArgsConstructor
public class ProgramEventRecorder {

	static final String PROGRAM = "PROGRAM";
	static final String SCHEDULE = "SCHEDULE";

	private final OutboxMessageFactory messageFactory;
	private final ProgramOutboxEventRepository outboxRepository;
	private final TempleGateRepository gateRepository;
	private final ProgramMediaRepository mediaRepository;

	// 등록·정보 수정. 예약의 programReferences(상품명·단가 사본)와 카탈로그 programs 가 받는다
	// 변경이 DB 에 반영된 뒤(flush 후) 불러야 sourceVersion(programs.version)이 맞다
	public void recordProgramUpserted(Program program) {
		record(PROGRAM, program.getUuid(), "ProgramUpserted", fields(
			"programUuid", program.getUuid(),
			"templeUuid", program.getTempleUuid(),
			"templeName", templeName(program),
			"name", program.getName(),
			"category", program.getCategory().name(),
			"summary", program.getSummary(),
			"description", program.getDescription(),
			"adultPrice", program.getAdultPrice(),
			"youthPrice", program.getYouthPrice(),
			"nights", program.getNights(),
			"dietType", program.getDietType(),
			"languageSupport", program.getLanguageSupport(),
			"intensity", program.getIntensity(),
			"startDate", program.getStartDate(),
			"endDate", program.getEndDate(),
			"status", program.getStatus().name(),
			"adminSuspended", program.getAdminSuspended(),
			"thumbnailUrl", thumbnailUrl(program),
			"sourceVersion", sourceVersion(program)));
	}

	// 판매 상태 변경, 관리자 중지·재개, 삭제
	// 예약의 programReferences 는 status·adminSuspended 를 ProgramUpserted 로만 받는다 (통합본 20번)
	// 그래서 행이 남는 변경에는 ProgramUpserted 도 함께 남긴다. 행째 지우는 삭제는 사본을 갱신할 값이 없어 남기지 않는다
	public void recordProgramStatusChanged(Program program) {
		if (program.getDeletedAt() == null) {
			recordProgramUpserted(program);
		}
		record(PROGRAM, program.getUuid(), "ProgramStatusChanged", fields(
			"programUuid", program.getUuid(),
			"templeUuid", program.getTempleUuid(),
			"status", program.getStatus().name(),
			"adminSuspended", program.getAdminSuspended(),
			"deleted", program.getDeletedAt() != null,
			"sourceVersion", sourceVersion(program)));
	}

	// 관리자 운영 중지 알림 (통합본 21번, Notification 이 사찰 운영자에게 알린다). 재개는 알리지 않는다
	public void recordProgramAdminSuspended(Program program) {
		record(PROGRAM, program.getUuid(), "ProgramAdminSuspended", fields(
			"programUuid", program.getUuid(),
			"templeUuid", program.getTempleUuid(),
			"reason", program.getAdminSuspendReason()));
	}

	// 회차 생성 (PRG-X-004). 예약은 재고 행이 없을 때만 만든다
	// 정원 칸은 예약 수신 형식에 맞춰 capacity 다 (통합본 D-6). endDate 는 예약이 선택으로 읽는다
	// [임의] 예약 재고(scheduleInventory)에 templeUuid 칸이 있어 같이 담는다
	public void recordScheduleCreated(ProgramSchedule schedule, ScheduleSale sale) {
		record(SCHEDULE, schedule.getUuid(), "ScheduleCreated", fields(
			"scheduleUuid", schedule.getUuid(),
			"programUuid", schedule.getProgram().getUuid(),
			"templeUuid", schedule.getProgram().getTempleUuid(),
			"startDate", schedule.getSlot().getOperationStartDate(),
			"endDate", schedule.getSlot().getOperationEndDate(),
			"capacity", schedule.getMaxCapacity(),
			"bookable", sale.bookable(),
			"saleVersion", schedule.getSaleVersion()));
	}

	// 회차 날짜 변경. 예약이 없는 회차만 날짜를 바꿀 수 있어서 예약은 재고의 날짜를 이 값으로 고친다 (12/9 합의)
	// 정원도 같이 담으므로 같은 수정에서는 ScheduleCapacityChanged 를 따로 보내지 않는다
	public void recordScheduleUpdated(ProgramSchedule schedule, ScheduleSale sale) {
		record(SCHEDULE, schedule.getUuid(), "ScheduleUpdated", fields(
			"scheduleUuid", schedule.getUuid(),
			"programUuid", schedule.getProgram().getUuid(),
			"templeUuid", schedule.getProgram().getTempleUuid(),
			"startDate", schedule.getSlot().getOperationStartDate(),
			"endDate", schedule.getSlot().getOperationEndDate(),
			"capacity", schedule.getMaxCapacity(),
			"bookable", sale.bookable(),
			"saleVersion", schedule.getSaleVersion()));
	}

	// 정원 변경 (PRG-X-005). 증감량이 아니라 새 정원 절대값
	public void recordScheduleCapacityChanged(ProgramSchedule schedule) {
		record(SCHEDULE, schedule.getUuid(), "ScheduleCapacityChanged", fields(
			"scheduleUuid", schedule.getUuid(),
			"capacity", schedule.getMaxCapacity()));
	}

	// 최종 판매 가능 여부가 바뀜 (PRG-X-006). saleVersion 을 올린 뒤 부른다
	public void recordScheduleSaleStatusChanged(ProgramSchedule schedule, ScheduleSale sale) {
		record(SCHEDULE, schedule.getUuid(), "ScheduleSaleStatusChanged", fields(
			"scheduleUuid", schedule.getUuid(),
			"bookable", sale.bookable(),
			"closeType", sale.closeType() == null ? null : sale.closeType().name(),
			"saleVersion", schedule.getSaleVersion()));
	}

	// 화면용 회차 전체 값 (#55). 날짜·시각·정원·상태가 바뀔 때마다 보낸다
	// [임의] contentVersion: 회차에 version 칸이 없어 기록 시각(밀리초)을 쓴다. 소비자는 더 클 때만 덮어쓴다
	public void recordScheduleUpserted(ProgramSchedule schedule) {
		Program program = schedule.getProgram();
		ScheduleSlot slot = schedule.getSlot();
		record(SCHEDULE, schedule.getUuid(), "ScheduleUpserted", fields(
			"scheduleUuid", schedule.getUuid(),
			"programUuid", program.getUuid(),
			"templeUuid", program.getTempleUuid(),
			"programName", program.getName(),
			"operationStartDate", slot.getOperationStartDate(),
			"operationEndDate", slot.getOperationEndDate(),
			"startTime", slot.getStartTime(),
			"endTime", slot.getEndTime(),
			"maxCapacity", schedule.getMaxCapacity(),
			"status", schedule.getStatus().name(),
			"deleted", schedule.getDeletedAt() != null,
			"contentVersion", Instant.now().toEpochMilli()));
	}

	// 새로 붙은 사진. Media 가 파일을 TEMP → ATTACHED 로 바꾼다 (통합본 25번, 토픽 nirvana.media.media-lifecycle)
	public void recordMediaAttached(Program program, List<String> mediaUuids, UUID operatorUuid) {
		recordMedia("MediaAttached", program, mediaUuids, operatorUuid);
	}

	// 빠진 사진 (통합본 26번)
	public void recordMediaDetached(Program program, List<String> mediaUuids, UUID operatorUuid) {
		recordMedia("MediaDetached", program, mediaUuids, operatorUuid);
	}

	// Kafka 키는 ownerType:ownerUuid. 발행기(#23)가 outbox 의 aggregateType·aggregateUuid 로 만든다
	private void recordMedia(String eventType, Program program, List<String> mediaUuids, UUID operatorUuid) {
		record(PROGRAM, program.getUuid(), eventType, fields(
			"mediaUuids", mediaUuids,
			"ownerType", PROGRAM,
			"ownerUuid", program.getUuid(),
			"actorUuid", operatorUuid.toString(),
			"actorType", "OPERATOR"));
	}

	private String thumbnailUrl(Program program) {
		return mediaRepository.findByProgramAndThumbnailedTrue(program).map(ProgramMedia::getMediaUrl).orElse(null);
	}

	private void record(String aggregateType, String aggregateUuid, String eventType,
		Map<String, Object> eventFields) {
		outboxRepository.save(new ProgramOutboxEvent(
			messageFactory.create(aggregateType, aggregateUuid, eventType, eventFields)));
	}

	// 사찰명은 사찰 사본(templeGates)에서 읽는다. 사본이 아직 없는 사찰이면 비운다
	private String templeName(Program program) {
		return gateRepository.findById(program.getTempleUuid()).map(TempleGate::getTempleName).orElse(null);
	}

	// 저장 전 엔티티(테스트)는 version 이 비어 있다
	private static long sourceVersion(Program program) {
		return program.getVersion() == null ? 0 : program.getVersion();
	}
}
