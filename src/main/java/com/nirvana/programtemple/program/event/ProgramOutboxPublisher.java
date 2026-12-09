package com.nirvana.programtemple.program.event;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import com.nirvana.programtemple.common.outbox.OutboxDispatcher;
import com.nirvana.programtemple.common.outbox.OutboxStatus;
import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.program.config.ProgramDataSourceConfig;
import com.nirvana.programtemple.program.entity.ProgramOutboxEvent;
import com.nirvana.programtemple.program.repository.ProgramOutboxEventRepository;

// nirvana_program outboxEvents 의 PENDING 이벤트를 Kafka 로 보낸다 (#23). 끄려면 nirvana.events.publishing-enabled=false
@Component
@ConditionalOnProperty(name = "nirvana.events.publishing-enabled", havingValue = "true", matchIfMissing = true)
public class ProgramOutboxPublisher {

	private final OutboxDispatcher<ProgramOutboxEvent> dispatcher;

	public ProgramOutboxPublisher(KafkaTemplate<String, String> kafkaTemplate,
		@Qualifier(ProgramDataSourceConfig.TRANSACTION_MANAGER) PlatformTransactionManager transactionManager,
		ProgramOutboxEventRepository outboxRepository) {
		this.dispatcher = new OutboxDispatcher<>(kafkaTemplate, transactionManager,
			() -> outboxRepository.findTop100ByStatusAndNextAttemptAtLessThanEqualOrderByIdAsc(OutboxStatus.PENDING,
				UtcDateTimes.now()));
	}

	@Scheduled(fixedDelayString = "${nirvana.events.dispatch-delay:PT1S}")
	public void dispatch() {
		dispatcher.dispatch();
	}
}
