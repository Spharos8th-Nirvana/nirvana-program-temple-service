package com.nirvana.programtemple.common.outbox;

import java.time.LocalDateTime;

import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 스키마마다 있는 outboxEvents 의 공통 칸 (DDL DESIGN.md 아웃박스)
// 업무 변경과 같은 트랜잭션에 PENDING 으로 저장하고, 발행기가 Kafka 로 보낸 뒤 PUBLISHED 로 바꾼다
// 스키마를 넘는 공용 아웃박스는 두지 않으므로 도메인마다 이 클래스를 상속한 엔티티를 둔다
@MappedSuperclass
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class OutboxEvent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String eventId;

	private String aggregateType;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String aggregateUuid;

	private String eventType;

	// 메시지 전체(공통 필드 + 이벤트 필드). 발행기는 이 값을 그대로 보낸다
	@Column(columnDefinition = ColumnTypes.JSON)
	private String payload;

	@Enumerated(EnumType.STRING)
	private OutboxStatus status;

	private Integer attemptCount;

	private LocalDateTime nextAttemptAt;

	private String lastError;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime publishedAt;

	// 실패 n번째의 재시도 간격은 2^n 초, 최대 300초. [임의] 통합본 K-11 은 10번째 실패에서 포기이나, 5번째 실패(약 30초 뒤까지 4번 재시도)로 줄였다 (12/09 의견)
	// 포기한 행은 FAILED 로 남고, 원인을 고친 뒤 수동으로 PENDING 으로 되돌린다
	private static final int MAX_ATTEMPTS = 5;
	private static final long MAX_RETRY_DELAY_SECONDS = 300;

	// 브로커가 받은 것을 확인한 뒤에만 부른다
	public void markPublished() {
		this.status = OutboxStatus.PUBLISHED;
		this.publishedAt = UtcDateTimes.now();
		this.lastError = null;
	}

	public void recordFailure(String error) {
		this.attemptCount = attemptCount + 1;
		this.lastError = error;
		if (attemptCount >= MAX_ATTEMPTS) {
			this.status = OutboxStatus.FAILED;
			return;
		}
		long delaySeconds = Math.min(1L << attemptCount, MAX_RETRY_DELAY_SECONDS);
		this.nextAttemptAt = UtcDateTimes.now().plusSeconds(delaySeconds);
	}

	protected OutboxEvent(OutboxMessage message) {
		LocalDateTime now = UtcDateTimes.now();
		this.eventId = message.eventId();
		this.aggregateType = message.aggregateType();
		this.aggregateUuid = message.aggregateUuid();
		this.eventType = message.eventType();
		this.payload = message.payloadJson();
		this.status = OutboxStatus.PENDING;
		this.attemptCount = 0;
		this.nextAttemptAt = now;
		this.createdAt = now;
	}
}
