package com.nirvana.programtemple.common.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.program.entity.ProgramOutboxEvent;

class OutboxEventTest {

	private ProgramOutboxEvent newEvent() {
		return new ProgramOutboxEvent(new OutboxMessage("e-1", "SCHEDULE", "s-1", "ScheduleCreated", "{}"));
	}

	@Test
	void markPublished_setsStatusAndTime() {
		ProgramOutboxEvent event = newEvent();
		event.recordFailure("boom");

		event.markPublished();

		assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
		assertThat(event.getPublishedAt()).isNotNull();
		assertThat(event.getLastError()).isNull();
	}

	// 실패 n번째 재시도 간격 2^n 초, 최대 300초
	@ParameterizedTest
	@CsvSource({"1,2", "2,4", "3,8", "4,16", "8,256", "9,300"})
	void recordFailure_backsOffExponentially(int failures, long expectedSeconds) {
		ProgramOutboxEvent event = newEvent();
		LocalDateTime before = UtcDateTimes.now();
		for (int i = 0; i < failures; i++) {
			before = UtcDateTimes.now();
			event.recordFailure("boom");
		}

		assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
		assertThat(event.getAttemptCount()).isEqualTo(failures);
		assertThat(Duration.between(before, event.getNextAttemptAt()).toMillis())
			.isBetween(expectedSeconds * 1000 - 100, expectedSeconds * 1000 + 1000);
	}

	@Test
	void recordFailure_givesUpAtTenthFailure() {
		ProgramOutboxEvent event = newEvent();

		for (int i = 0; i < 9; i++) {
			event.recordFailure("boom");
		}
		assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);

		event.recordFailure("boom");

		assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
		assertThat(event.getLastError()).isEqualTo("boom");
	}
}
