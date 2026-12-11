package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

@ExtendWith(MockitoExtension.class)
class BusinessReviewEventRecorderTest {

	private static final String OPERATOR_UUID = UUID.randomUUID().toString();

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Mock
	private TempleOutboxEventRepository outboxRepository;

	private BusinessReviewEventRecorder recorder;

	@BeforeEach
	void setUp() {
		recorder = new BusinessReviewEventRecorder(new OutboxMessageFactory(objectMapper), outboxRepository);
	}

	@Test
	void recordApproved_savesOperatorKeyedEventWithoutRejectReason() throws Exception {
		BusinessApprovalRequest request = request();
		request.approve(UUID.randomUUID().toString());

		recorder.recordApproved(request);

		TempleOutboxEvent event = saved();
		assertThat(event.getEventType()).isEqualTo("BusinessApproved");
		assertThat(event.getAggregateType()).isEqualTo("OPERATOR");
		assertThat(event.getAggregateUuid()).isEqualTo(OPERATOR_UUID);
		JsonNode payload = objectMapper.readTree(event.getPayload()).get("payload");
		assertThat(payload.get("operatorUuid").asText()).isEqualTo(OPERATOR_UUID);
		assertThat(payload.get("approvalRequestUuid").asText()).isEqualTo(request.getUuid());
		assertThat(payload.get("decidedAt").asText()).endsWith("Z");
		assertThat(payload.get("rejectReason").isNull()).isTrue();
	}

	@Test
	void recordRejected_includesRejectReason() throws Exception {
		BusinessApprovalRequest request = request();
		request.reject(UUID.randomUUID().toString(), "증빙 불일치");

		recorder.recordRejected(request);

		TempleOutboxEvent event = saved();
		assertThat(event.getEventType()).isEqualTo("BusinessRejected");
		assertThat(event.getAggregateUuid()).isEqualTo(OPERATOR_UUID);
		JsonNode payload = objectMapper.readTree(event.getPayload()).get("payload");
		assertThat(payload.get("rejectReason").asText()).isEqualTo("증빙 불일치");
		assertThat(payload.get("decidedAt").asText()).endsWith("Z");
	}

	@Test
	void recordSubmitted_savesApplicationKeyedEventWithApprovalUuid() throws Exception {
		String applicationUuid = UUID.randomUUID().toString();
		BusinessApprovalRequest request = BusinessApprovalRequest.builder()
			.applicationUuid(applicationUuid).operatorUuid(OPERATOR_UUID).registrationType(RegistrationType.BUSINESS)
			.registrationNumber("1234567890").businessName("테스트 사찰").representativeName("홍길동")
			.openingDate(LocalDate.of(2020, 1, 1)).build();

		recorder.recordSubmitted(request);

		TempleOutboxEvent event = saved();
		assertThat(event.getEventType()).isEqualTo("OwnerReviewSubmitted");
		assertThat(event.getAggregateType()).isEqualTo("OWNER_APPLICATION");
		assertThat(event.getAggregateUuid()).isEqualTo(applicationUuid);
		JsonNode payload = objectMapper.readTree(event.getPayload()).get("payload");
		assertThat(payload.get("applicationUuid").asText()).isEqualTo(applicationUuid);
		assertThat(payload.get("operatorUuid").asText()).isEqualTo(OPERATOR_UUID);
		assertThat(payload.get("approvalUuid").asText()).isEqualTo(request.getUuid());
	}

	@Test
	void recordSubmissionFailed_savesApplicationKeyedEventWithReasonCode() throws Exception {
		String applicationUuid = UUID.randomUUID().toString();

		recorder.recordSubmissionFailed(applicationUuid, OPERATOR_UUID, "OPERATOR_ALREADY_APPROVED");

		TempleOutboxEvent event = saved();
		assertThat(event.getEventType()).isEqualTo("OwnerReviewSubmissionFailed");
		assertThat(event.getAggregateType()).isEqualTo("OWNER_APPLICATION");
		assertThat(event.getAggregateUuid()).isEqualTo(applicationUuid);
		JsonNode payload = objectMapper.readTree(event.getPayload()).get("payload");
		assertThat(payload.get("applicationUuid").asText()).isEqualTo(applicationUuid);
		assertThat(payload.get("operatorUuid").asText()).isEqualTo(OPERATOR_UUID);
		assertThat(payload.get("reasonCode").asText()).isEqualTo("OPERATOR_ALREADY_APPROVED");
	}

	private TempleOutboxEvent saved() {
		ArgumentCaptor<TempleOutboxEvent> captor = ArgumentCaptor.forClass(TempleOutboxEvent.class);
		verify(outboxRepository).save(captor.capture());
		return captor.getValue();
	}

	private BusinessApprovalRequest request() {
		return BusinessApprovalRequest.builder()
			.operatorUuid(OPERATOR_UUID)
			.registrationType(RegistrationType.BUSINESS)
			.registrationNumber("1234567890")
			.businessName("테스트")
			.representativeName("대표")
			.openingDate(LocalDate.of(2020, 1, 1))
			.certificateMediaUuid(UUID.randomUUID().toString())
			.build();
	}
}
