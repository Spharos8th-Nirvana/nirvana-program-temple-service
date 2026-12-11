package com.nirvana.programtemple.passport.event;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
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
import com.nirvana.programtemple.passport.service.StampIssueCommandService;

@ExtendWith(MockitoExtension.class)
class BookingCompletedConsumerTest {

	private static final String BOOKING_UUID = UUID.randomUUID().toString();
	private static final String USER_UUID = UUID.randomUUID().toString();
	private static final String TEMPLE_UUID = UUID.randomUUID().toString();

	@Mock
	private StampIssueCommandService stampIssueCommandService;

	private BookingCompletedConsumer consumer;

	@org.junit.jupiter.api.BeforeEach
	void setUp() {
		consumer = new BookingCompletedConsumer(new EventEnvelopeReader(new ObjectMapper()),
			stampIssueCommandService);
	}

	@Test
	void receive_issuesStampForCompletedBooking() {
		consumer.receive(record(BOOKING_UUID, message("e-1", "BookingCompleted", 1, payload(BOOKING_UUID, USER_UUID,
			TEMPLE_UUID))));

		ArgumentCaptor<BookingCompletedPayload> captor = ArgumentCaptor.forClass(BookingCompletedPayload.class);
		then(stampIssueCommandService).should().issue(eq("e-1"), eq("BookingCompleted"), captor.capture());
		org.assertj.core.api.Assertions.assertThat(captor.getValue())
			.isEqualTo(new BookingCompletedPayload(BOOKING_UUID, USER_UUID, TEMPLE_UUID));
	}

	@ParameterizedTest
	@ValueSource(strings = {"BookingCreated", "BookingCanceled", "BookingConfirmed"})
	void receive_ignoresOtherEventTypesOfTheSameTopic(String eventType) {
		consumer.receive(record(BOOKING_UUID, message("e-2", eventType, 1, "{}")));

		then(stampIssueCommandService).should(never()).issue(any(), any(), any());
	}

	@Test
	void receive_ignoresExtraPayloadFields() {
		String payload = "{\"bookingUuid\":\"" + BOOKING_UUID + "\",\"userUuid\":\"" + USER_UUID
			+ "\",\"templeUuid\":\"" + TEMPLE_UUID + "\",\"programUuid\":\"" + UUID.randomUUID()
			+ "\",\"scheduleUuid\":\"" + UUID.randomUUID() + "\",\"completedAt\":\"2026-12-05T03:00:00Z\"}";

		consumer.receive(record(BOOKING_UUID, message("e-3", "BookingCompleted", 1, payload)));

		then(stampIssueCommandService).should().issue(eq("e-3"), eq("BookingCompleted"), any());
	}

	@ParameterizedTest
	@ValueSource(strings = {"userUuid", "templeUuid", "bookingUuid"})
	void receive_rejectsPayloadMissingRequiredField(String missing) {
		String payload = payload(BOOKING_UUID, USER_UUID, TEMPLE_UUID).replaceFirst("\"" + missing + "\":\"[^\"]*\",?",
			"").replace(",}", "}");

		assertThatThrownBy(() -> consumer.receive(record(BOOKING_UUID,
			message("e-4", "BookingCompleted", 1, payload)))).isInstanceOf(InvalidEventException.class);
		then(stampIssueCommandService).should(never()).issue(any(), any(), any());
	}

	@Test
	void receive_rejectsNonUuidValue() {
		assertThatThrownBy(() -> consumer.receive(record(BOOKING_UUID,
			message("e-5", "BookingCompleted", 1, payload(BOOKING_UUID, "not-a-uuid", TEMPLE_UUID)))))
			.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void receive_rejectsUnknownSchemaVersion() {
		assertThatThrownBy(() -> consumer.receive(record(BOOKING_UUID,
			message("e-6", "BookingCompleted", 2, payload(BOOKING_UUID, USER_UUID, TEMPLE_UUID)))))
			.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void receive_rejectsKeyThatDiffersFromBookingUuid() {
		assertThatThrownBy(() -> consumer.receive(record(UUID.randomUUID().toString(),
			message("e-7", "BookingCompleted", 1, payload(BOOKING_UUID, USER_UUID, TEMPLE_UUID)))))
			.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void receive_rejectsMessageThatIsNotJson() {
		assertThatThrownBy(() -> consumer.receive(record(BOOKING_UUID, "not json")))
			.isInstanceOf(InvalidEventException.class);
	}

	private static String payload(String bookingUuid, String userUuid, String templeUuid) {
		return "{\"bookingUuid\":\"%s\",\"userUuid\":\"%s\",\"templeUuid\":\"%s\"}".formatted(bookingUuid, userUuid,
			templeUuid);
	}

	private static String message(String eventId, String eventType, int schemaVersion, String payload) {
		return "{\"eventId\":\"%s\",\"eventType\":\"%s\",\"schemaVersion\":%d,\"payload\":%s}".formatted(eventId,
			eventType, schemaVersion, payload);
	}

	private static ConsumerRecord<String, String> record(String key, String value) {
		return new ConsumerRecord<>("nirvana.booking.booking-lifecycle", 0, 0L, key, value);
	}
}
