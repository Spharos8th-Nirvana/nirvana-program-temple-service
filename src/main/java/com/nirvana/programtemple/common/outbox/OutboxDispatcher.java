package com.nirvana.programtemple.common.outbox;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.extern.slf4j.Slf4j;

// 보낼 시각이 된 outbox 이벤트를 한 묶음 읽어 Kafka 로 보낸다. 도메인별 발행기가 자기 저장소·트랜잭션으로 쓴다
// 보낸 결과(브로커 수신)를 확인한 뒤에만 PUBLISHED 로 바꾼다. 엔티티는 트랜잭션 안에서 읽으므로 변경이 커밋 때 저장된다
// Kafka 에 닿지 못하면(시간 초과) 이번 실행을 멈추고 횟수를 세지 않는다. 그 밖의 실패는 횟수를 올려 나중에 다시 보낸다
// 같은 대상의 이벤트는 순서를 지킨다: 앞 이벤트가 실패하면 이번 실행에서 뒤 이벤트를 보내지 않는다
@Slf4j
public class OutboxDispatcher<E extends OutboxEvent> {

	// 보낸 결과를 기다리는 시간. producer 의 max.block.ms + delivery.timeout.ms 보다 길게 둔다
	private static final long SEND_TIMEOUT_SECONDS = 10;

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final TransactionTemplate transactionTemplate;
	private final Supplier<List<E>> dueEvents;

	public OutboxDispatcher(KafkaTemplate<String, String> kafkaTemplate, PlatformTransactionManager transactionManager,
		Supplier<List<E>> dueEvents) {
		this.kafkaTemplate = kafkaTemplate;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
		this.dueEvents = dueEvents;
	}

	public void dispatch() {
		try {
			transactionTemplate.executeWithoutResult(status -> publishAll(dueEvents.get()));
		} catch (RuntimeException e) {
			log.warn("Outbox dispatch failed, will retry next run", e);
		}
	}

	private void publishAll(List<E> events) {
		Set<String> blockedAggregates = new HashSet<>();
		for (E event : events) {
			if (blockedAggregates.contains(event.getAggregateUuid())) {
				continue;
			}
			Throwable failure = send(event);
			if (failure == null) {
				event.markPublished();
			} else if (isUnreachable(failure)) {
				log.warn("Kafka unreachable, stop dispatching. eventId={} cause={}", event.getEventId(),
					describe(failure));
				return;
			} else {
				event.recordFailure(describe(failure));
				blockedAggregates.add(event.getAggregateUuid());
				log.warn("Outbox event publish failed. eventId={} eventType={} attemptCount={} status={} cause={}",
					event.getEventId(), event.getEventType(), event.getAttemptCount(), event.getStatus(),
					describe(failure));
			}
		}
	}

	private Throwable send(E event) {
		try {
			String topic = OutboxTopics.topicOf(event.getEventType());
			String key = OutboxTopics.keyOf(event.getEventType(), event.getAggregateType(), event.getAggregateUuid());
			kafkaTemplate.send(topic, key, event.getPayload()).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
			return null;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return e;
		} catch (ExecutionException e) {
			return e.getCause() == null ? e : e.getCause();
		} catch (TimeoutException | RuntimeException e) {
			return e;
		}
	}

	private static boolean isUnreachable(Throwable failure) {
		for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
			if (cause instanceof org.apache.kafka.common.errors.TimeoutException
				|| cause instanceof TimeoutException || cause instanceof InterruptedException) {
				return true;
			}
		}
		return false;
	}

	private static String describe(Throwable failure) {
		String message = failure.getClass().getSimpleName() + ": " + failure.getMessage();
		return message.length() > 500 ? message.substring(0, 500) : message;
	}
}
