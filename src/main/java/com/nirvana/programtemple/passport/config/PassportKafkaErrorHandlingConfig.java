package com.nirvana.programtemple.passport.config;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.KafkaUtils;
import org.springframework.util.backoff.ExponentialBackOff;

import com.nirvana.programtemple.passport.event.InvalidEventException;

import lombok.extern.slf4j.Slf4j;

// 이벤트 소비 실패 규칙 (Kafka 통합본 K-15·K-16)
// - 형식 오류: 재시도 없이 DLT + WARN
// - 일시 오류(DB 등): 1초부터 2배, 최대 60초 간격, 누적 10분 재시도 → DLT + ERROR
// - DLT 이름 nirvana.dlt.{그룹}, 원본과 같은 파티션
// Spring Boot 가 이 CommonErrorHandler 빈을 모든 @KafkaListener 에 붙인다
@Slf4j
@Configuration(proxyBeanMethods = false)
public class PassportKafkaErrorHandlingConfig {

	static final String DEAD_LETTER_TOPIC_PREFIX = "nirvana.dlt.";
	private static final long INITIAL_INTERVAL_MS = 1_000;
	private static final double MULTIPLIER = 2.0;
	private static final long MAX_INTERVAL_MS = 60_000;
	private static final long MAX_ELAPSED_MS = 600_000;

	@Bean
	DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafkaTemplate) {
		DefaultErrorHandler errorHandler = new DefaultErrorHandler(deadLetterRecoverer(kafkaTemplate), retryBackOff());
		errorHandler.addNotRetryableExceptions(InvalidEventException.class);
		return errorHandler;
	}

	// 소비 그룹 이름으로 DLT 이름을 만든다. 예: passport-booking-completion → nirvana.dlt.passport-booking-completion
	static String deadLetterTopic(String groupId) {
		return DEAD_LETTER_TOPIC_PREFIX + groupId;
	}

	// 실패 종류에 맞는 로그를 남기고 원본과 같은 파티션의 DLT 로 보낸다
	private ConsumerRecordRecoverer deadLetterRecoverer(KafkaTemplate<?, ?> kafkaTemplate) {
		DeadLetterPublishingRecoverer publisher = new DeadLetterPublishingRecoverer(kafkaTemplate,
			(record, exception) -> new TopicPartition(deadLetterTopic(KafkaUtils.getConsumerGroupId()),
				record.partition()));
		return (record, exception) -> {
			logFailure(record, exception);
			publisher.accept(record, exception);
		};
	}

	// 형식 오류는 보낸 쪽 문제라 WARN, 재시도를 다 쓴 일시 오류는 우리가 봐야 하므로 ERROR
	private void logFailure(ConsumerRecord<?, ?> record, Exception exception) {
		if (isInvalidEvent(exception)) {
			log.warn("Invalid event sent to DLT. topic={} partition={} offset={} reason={}",
				record.topic(), record.partition(), record.offset(), rootMessage(exception));
			return;
		}
		log.error("Event failed after retries, sent to DLT. topic={} partition={} offset={}",
			record.topic(), record.partition(), record.offset(), exception);
	}

	// 1초부터 2배씩, 최대 60초 간격으로 누적 10분까지 다시 시도한다
	private ExponentialBackOff retryBackOff() {
		ExponentialBackOff backOff = new ExponentialBackOff(INITIAL_INTERVAL_MS, MULTIPLIER);
		backOff.setMaxInterval(MAX_INTERVAL_MS);
		backOff.setMaxElapsedTime(MAX_ELAPSED_MS);
		return backOff;
	}

	// 리스너 예외는 감싸져서 오므로 원인까지 따라가 형식 오류인지 본다
	private boolean isInvalidEvent(Throwable exception) {
		for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
			if (cause instanceof InvalidEventException) {
				return true;
			}
		}
		return false;
	}

	private String rootMessage(Throwable exception) {
		Throwable cause = exception;
		while (cause.getCause() != null) {
			cause = cause.getCause();
		}
		return cause.getMessage();
	}
}
