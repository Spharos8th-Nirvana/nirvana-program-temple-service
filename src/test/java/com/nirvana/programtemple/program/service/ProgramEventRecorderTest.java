package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramOutboxEvent;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleCloseType;
import com.nirvana.programtemple.program.entity.ScheduleSale;
import com.nirvana.programtemple.program.entity.ScheduleSlot;
import com.nirvana.programtemple.program.repository.ProgramMediaRepository;
import com.nirvana.programtemple.program.repository.ProgramOutboxEventRepository;
import com.nirvana.programtemple.program.repository.TempleGateRepository;

@ExtendWith(MockitoExtension.class)
class ProgramEventRecorderTest {

	private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules()
		.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

	@Mock
	private ProgramOutboxEventRepository outboxRepository;

	@Mock
	private TempleGateRepository gateRepository;

	@Mock
	private ProgramMediaRepository mediaRepository;

	private ProgramEventRecorder recorder() {
		return new ProgramEventRecorder(new OutboxMessageFactory(objectMapper), outboxRepository, gateRepository,
			mediaRepository);
	}

	// 예약과 합의한 필드 (PRG-X-004, BK-48)
	@Test
	void scheduleCreatedCarriesAgreedFields() throws Exception {
		ProgramSchedule schedule = schedule();

		recorder().recordScheduleCreated(schedule, new ScheduleSale(true, null));

		JsonNode message = savedMessage();
		JsonNode json = message.get("payload");
		assertThat(message.get("eventType").asText()).isEqualTo("ScheduleCreated");
		assertThat(json.get("scheduleUuid").asText()).isEqualTo(schedule.getUuid());
		assertThat(json.get("programUuid").asText()).isEqualTo(schedule.getProgram().getUuid());
		assertThat(json.get("startDate").asText()).isEqualTo("2027-01-10");
		// 예약 수신 형식: 정원은 capacity, 퇴실일 endDate 는 선택
		assertThat(json.get("capacity").asInt()).isEqualTo(10);
		assertThat(json.has("maxCapacity")).isFalse();
		assertThat(json.get("endDate").asText()).isEqualTo("2027-01-10");
		assertThat(json.get("bookable").asBoolean()).isTrue();
		assertThat(json.get("saleVersion").asInt()).isEqualTo(1);
		assertThat(message.hasNonNull("eventId")).isTrue();
		assertThat(message.hasNonNull("occurredAt")).isTrue();
	}

	// 날짜 변경: ScheduleCreated 와 같은 필드 (12/9 예약 합의)
	@Test
	void scheduleUpdatedCarriesSameFieldsAsCreated() throws Exception {
		ProgramSchedule schedule = schedule();

		recorder().recordScheduleUpdated(schedule, new ScheduleSale(true, null));

		JsonNode message = savedMessage();
		JsonNode json = message.get("payload");
		assertThat(message.get("eventType").asText()).isEqualTo("ScheduleUpdated");
		assertThat(json.get("scheduleUuid").asText()).isEqualTo(schedule.getUuid());
		assertThat(json.get("programUuid").asText()).isEqualTo(schedule.getProgram().getUuid());
		assertThat(json.get("templeUuid").asText()).isEqualTo(schedule.getProgram().getTempleUuid());
		assertThat(json.get("startDate").asText()).isEqualTo("2027-01-10");
		assertThat(json.get("endDate").asText()).isEqualTo("2027-01-10");
		assertThat(json.get("capacity").asInt()).isEqualTo(10);
		assertThat(json.get("bookable").asBoolean()).isTrue();
		assertThat(json.get("saleVersion").asInt()).isEqualTo(1);
	}

	// 예약은 capacity(새 정원 절대값)를 읽는다
	@Test
	void capacityChangedCarriesCapacity() throws Exception {
		ProgramSchedule schedule = schedule();

		recorder().recordScheduleCapacityChanged(schedule);

		JsonNode message = savedMessage();
		JsonNode json = message.get("payload");
		assertThat(message.get("eventType").asText()).isEqualTo("ScheduleCapacityChanged");
		assertThat(json.get("scheduleUuid").asText()).isEqualTo(schedule.getUuid());
		assertThat(json.get("capacity").asInt()).isEqualTo(10);
		assertThat(json.has("maxCapacity")).isFalse();
	}

	@Test
	void saleStatusChangedCarriesCloseTypeAndSaleVersion() throws Exception {
		ProgramSchedule schedule = schedule();
		schedule.increaseSaleVersion();

		recorder().recordScheduleSaleStatusChanged(schedule,
			new ScheduleSale(false, ScheduleCloseType.PROGRAM_SUSPENDED));

		JsonNode json = savedMessage().get("payload");
		assertThat(json.get("bookable").asBoolean()).isFalse();
		assertThat(json.get("closeType").asText()).isEqualTo("PROGRAM_SUSPENDED");
		assertThat(json.get("saleVersion").asInt()).isEqualTo(2);
	}

	// 예약은 판매 상태·관리자 중지를 ProgramUpserted 로만 받는다 (통합본 20번)
	@Test
	void statusChangedAlsoRecordsProgramUpserted() throws Exception {
		Program program = schedule().getProgram();
		program.suspendByAdmin("사유", UUID.randomUUID().toString());

		recorder().recordProgramStatusChanged(program);

		ArgumentCaptor<ProgramOutboxEvent> saved = ArgumentCaptor.forClass(ProgramOutboxEvent.class);
		verify(outboxRepository, times(2)).save(saved.capture());
		assertThat(saved.getAllValues()).extracting(ProgramOutboxEvent::getEventType)
			.containsExactly("ProgramUpserted", "ProgramStatusChanged");
		JsonNode upserted = objectMapper.readTree(saved.getAllValues().get(0).getPayload()).get("payload");
		assertThat(upserted.get("adminSuspended").asBoolean()).isTrue();
		assertThat(upserted.get("status").asText()).isEqualTo("SUSPENDED");
	}

	@Test
	void adminSuspendedCarriesProgramTempleAndReason() throws Exception {
		Program program = schedule().getProgram();
		program.suspendByAdmin("부적절한 소개 문구", UUID.randomUUID().toString());

		recorder().recordProgramAdminSuspended(program);

		ArgumentCaptor<ProgramOutboxEvent> saved = ArgumentCaptor.forClass(ProgramOutboxEvent.class);
		verify(outboxRepository).save(saved.capture());
		assertThat(saved.getValue().getEventType()).isEqualTo("ProgramAdminSuspended");
		JsonNode json = objectMapper.readTree(saved.getValue().getPayload()).get("payload");
		assertThat(json.get("programUuid").asText()).isEqualTo(program.getUuid());
		assertThat(json.get("templeUuid").asText()).isEqualTo(program.getTempleUuid());
		assertThat(json.get("reason").asText()).isEqualTo("부적절한 소개 문구");
	}

	private JsonNode savedMessage() throws Exception {
		ArgumentCaptor<ProgramOutboxEvent> saved = ArgumentCaptor.forClass(ProgramOutboxEvent.class);
		verify(outboxRepository).save(saved.capture());
		assertThat(saved.getValue().getAggregateType()).isEqualTo("SCHEDULE");
		return objectMapper.readTree(saved.getValue().getPayload());
	}

	private static ProgramSchedule schedule() {
		Program program = Program.builder()
			.templeUuid(UUID.randomUUID().toString())
			.name("템플스테이")
			.category(ProgramCategory.TEMPLE_STAY)
			.adultPrice(30000)
			.youthPrice(20000)
			.rules("이용규칙")
			.createdBy(UUID.randomUUID().toString())
			.build();
		LocalDate day = LocalDate.of(2027, 1, 10);
		return ProgramSchedule.builder()
			.program(program)
			.slot(ScheduleSlot.of(day, day, LocalTime.of(9, 0), LocalTime.of(12, 0)))
			.maxCapacity(10)
			.createdBy(UUID.randomUUID().toString())
			.build();
	}
}
