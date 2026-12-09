package com.nirvana.programtemple.temple.event;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import com.nirvana.programtemple.common.outbox.OutboxDispatcher;
import com.nirvana.programtemple.common.outbox.OutboxStatus;
import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.temple.config.TempleDataSourceConfig;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

// nirvana_temple outboxEvents 의 PENDING 이벤트를 Kafka 로 보낸다 (#23). 끄려면 nirvana.events.publishing-enabled=false
@Component
@ConditionalOnProperty(name = "nirvana.events.publishing-enabled", havingValue = "true", matchIfMissing = true)
public class TempleOutboxPublisher {

	private final OutboxDispatcher<TempleOutboxEvent> dispatcher;

	public TempleOutboxPublisher(KafkaTemplate<String, String> kafkaTemplate,
		@Qualifier(TempleDataSourceConfig.TRANSACTION_MANAGER) PlatformTransactionManager transactionManager,
		TempleOutboxEventRepository outboxRepository) {
		this.dispatcher = new OutboxDispatcher<>(kafkaTemplate, transactionManager,
			() -> outboxRepository.findTop100ByStatusAndNextAttemptAtLessThanEqualOrderByIdAsc(OutboxStatus.PENDING,
				UtcDateTimes.now()));
	}

	@Scheduled(fixedDelayString = "${nirvana.events.dispatch-delay:PT1S}")
	public void dispatch() {
		dispatcher.dispatch();
	}
}
