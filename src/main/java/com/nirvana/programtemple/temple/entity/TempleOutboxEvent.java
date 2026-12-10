package com.nirvana.programtemple.temple.entity;

import com.nirvana.programtemple.common.outbox.OutboxEvent;
import com.nirvana.programtemple.common.outbox.OutboxMessage;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

// nirvana_temple 의 outboxEvents. aggregateType: TEMPLE
@Entity
@Table(name = "outboxEvents", schema = "nirvana_temple")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TempleOutboxEvent extends OutboxEvent {

	public TempleOutboxEvent(OutboxMessage message) {
		super(message);
	}
}
