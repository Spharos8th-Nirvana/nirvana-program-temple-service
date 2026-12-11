package com.nirvana.programtemple.temple.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nirvana.programtemple.common.event.EventEnvelopeReader;
import com.nirvana.programtemple.common.event.InvalidEventException;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.service.BusinessApprovalCommandService;

@ExtendWith(MockitoExtension.class)
class OwnerReviewRequestedConsumerTest {

	private final String applicationUuid = UUID.randomUUID().toString();
	private final String fileUuid = UUID.randomUUID().toString();

	@Mock
	private BusinessApprovalCommandService commandService;

	private OwnerReviewRequestedConsumer consumer;

	@BeforeEach
	void setUp() {
		consumer = new OwnerReviewRequestedConsumer(new EventEnvelopeReader(new ObjectMapper()), commandService);
	}

	@Test
	void receive_passesPayloadToService() {
		consumer.receive(record(applicationUuid, message("OwnerReviewRequested", 1, payload("BUSINESS", "1234567890"))));

		ArgumentCaptor<OwnerReviewRequestedPayload> captor = ArgumentCaptor.forClass(OwnerReviewRequestedPayload.class);
		then(commandService).should().receive(captor.capture());
		assertThat(captor.getValue().applicationUuid()).isEqualTo(applicationUuid);
		assertThat(captor.getValue().fileUuids()).containsExactly(fileUuid);
	}

	@Test
	void receive_ignoresOtherEventTypes() {
		consumer.receive(record(applicationUuid, message("SomethingElse", 1, payload("BUSINESS", "1234567890"))));

		then(commandService).should(never()).receive(any());
	}

	@Test
	void receive_rejectsKeyThatDiffersFromApplicationUuid() {
		assertThatThrownBy(() -> consumer.receive(record(UUID.randomUUID().toString(),
			message("OwnerReviewRequested", 1, payload("BUSINESS", "1234567890")))))
			.isInstanceOf(InvalidEventException.class);
		then(commandService).should(never()).receive(any());
	}

	@Test
	void receive_rejectsUnknownSchemaVersion() {
		assertThatThrownBy(() -> consumer.receive(record(applicationUuid,
			message("OwnerReviewRequested", 2, payload("BUSINESS", "1234567890")))))
			.isInstanceOf(InvalidEventException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = {"123-45-67890", "12345"})
	void receive_rejectsInvalidRegistrationNumber(String number) {
		assertThatThrownBy(() -> consumer.receive(record(applicationUuid,
			message("OwnerReviewRequested", 1, payload("BUSINESS", number)))))
			.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void receive_rejectsUnknownRegistrationType() {
		assertThatThrownBy(() -> consumer.receive(record(applicationUuid,
			message("OwnerReviewRequested", 1, payload("OTHER", "1234567890")))))
			.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void receive_rejectsEmptyFileList() {
		String body = payload("BUSINESS", "1234567890").replace("\"" + fileUuid + "\"", "");
		assertThatThrownBy(() -> consumer.receive(record(applicationUuid, message("OwnerReviewRequested", 1, body))))
			.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void receive_turnsBusinessRuleViolationIntoNonRetryableError() {
		given(commandService.receive(any())).willThrow(new BusinessException(TempleErrorCode.OPERATOR_ALREADY_APPROVED));

		assertThatThrownBy(() -> consumer.receive(record(applicationUuid,
			message("OwnerReviewRequested", 1, payload("BUSINESS", "1234567890")))))
			.isInstanceOf(InvalidEventException.class);
	}

	private String payload(String type, String number) {
		return """
			{"applicationUuid":"%s","operatorUuid":"%s","registrationType":"%s","registrationNumber":"%s",
			 "businessName":"테스트 사찰","representativeName":"홍길동","openingDate":"2020-01-01",
			 "fileUuids":["%s"]}
			""".formatted(applicationUuid, UUID.randomUUID(), type, number, fileUuid);
	}

	private static String message(String eventType, int schemaVersion, String payload) {
		return """
			{"eventId":"%s","eventType":"%s","schemaVersion":%d,"payload":%s}
			""".formatted(UUID.randomUUID(), eventType, schemaVersion, payload);
	}

	private static ConsumerRecord<String, String> record(String key, String value) {
		return new ConsumerRecord<>("nirvana.auth.owner-review-requested", 0, 0L, key, value);
	}
}
