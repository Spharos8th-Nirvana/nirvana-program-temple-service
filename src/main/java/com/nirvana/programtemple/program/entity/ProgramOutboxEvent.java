package com.nirvana.programtemple.program.entity;

import com.nirvana.programtemple.common.outbox.OutboxEvent;
import com.nirvana.programtemple.common.outbox.OutboxMessage;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

// nirvana_program 의 outboxEvents. aggregateType: PROGRAM·SCHEDULE
@Entity
@Table(name = "outboxEvents", schema = "nirvana_program")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProgramOutboxEvent extends OutboxEvent {

	public ProgramOutboxEvent(OutboxMessage message) {
		super(message);
	}
}
