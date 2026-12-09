package com.nirvana.programtemple.common.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import com.nirvana.programtemple.program.entity.ProgramOutboxEvent;

@SuppressWarnings("unchecked")
class OutboxDispatcherTest {

	private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
	private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);

	@BeforeEach
	void setUp() {
		given(transactionManager.getTransaction(org.mockito.ArgumentMatchers.any()))
			.willReturn(new SimpleTransactionStatus());
	}

	private ProgramOutboxEvent event(String eventId, String aggregateUuid, String eventType) {
		return new ProgramOutboxEvent(new OutboxMessage(eventId, "SCHEDULE", aggregateUuid, eventType, "{\"a\":1}"));
	}

	private OutboxDispatcher<ProgramOutboxEvent> dispatcherOf(ProgramOutboxEvent... events) {
		return new OutboxDispatcher<>(kafkaTemplate, transactionManager, () -> List.of(events));
	}

	@Test
	void dispatch_sendsToTopicWithKeyAndMarksPublished() {
		ProgramOutboxEvent event = event("e-1", "s-1", "ScheduleCreated");
		given(kafkaTemplate.send("nirvana.program.schedule-lifecycle", "s-1", "{\"a\":1}"))
			.willReturn(CompletableFuture.completedFuture(null));

		dispatcherOf(event).dispatch();

		assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
	}

	@Test
	void dispatch_recordsFailureAndKeepsOrderOfSameAggregate() {
		ProgramOutboxEvent first = event("e-1", "s-1", "ScheduleCreated");
		ProgramOutboxEvent second = event("e-2", "s-1", "ScheduleCapacityChanged");
		ProgramOutboxEvent other = event("e-3", "s-2", "ScheduleCreated");
		given(kafkaTemplate.send(anyString(), anyString(), anyString())).willAnswer(invocation ->
			"s-1".equals(invocation.getArgument(1))
				? CompletableFuture.failedFuture(new IllegalStateException("rejected"))
				: CompletableFuture.completedFuture(null));

		dispatcherOf(first, second, other).dispatch();

		assertThat(first.getAttemptCount()).isEqualTo(1);
		assertThat(first.getStatus()).isEqualTo(OutboxStatus.PENDING);
		// 같은 대상의 뒤 이벤트는 건드리지 않는다
		assertThat(second.getAttemptCount()).isZero();
		assertThat(other.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
	}

	@Test
	void dispatch_stopsWithoutCountingWhenKafkaUnreachable() {
		ProgramOutboxEvent first = event("e-1", "s-1", "ScheduleCreated");
		ProgramOutboxEvent second = event("e-2", "s-2", "ScheduleCreated");
		given(kafkaTemplate.send(anyString(), anyString(), anyString())).willReturn(
			CompletableFuture.failedFuture(new org.apache.kafka.common.errors.TimeoutException("no broker")));

		dispatcherOf(first, second).dispatch();

		assertThat(first.getAttemptCount()).isZero();
		verify(kafkaTemplate, org.mockito.Mockito.times(1)).send(anyString(), anyString(), anyString());
	}

	@Test
	void dispatch_countsFailureForUnknownEventType() {
		ProgramOutboxEvent event = event("e-1", "s-1", "Mystery");

		dispatcherOf(event).dispatch();

		assertThat(event.getAttemptCount()).isEqualTo(1);
		verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
	}
}
