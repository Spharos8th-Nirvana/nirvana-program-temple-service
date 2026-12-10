package com.nirvana.programtemple.passport.entity;

import java.time.LocalDateTime;

import com.nirvana.programtemple.common.persistence.ColumnTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 처리한 이벤트의 eventId (DDL processedEvents). 같은 이벤트를 두 번 받아도 한 번만 처리하기 위한 기록
// 기록은 ProcessedEventRepository.markProcessed 로만 한다
@Entity
@Table(name = "processedEvents", schema = "nirvana_passport")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProcessedEvent {

	@Id
	@Column(columnDefinition = ColumnTypes.UUID)
	private String eventId;

	private String eventType;

	private LocalDateTime processedAt;
}
