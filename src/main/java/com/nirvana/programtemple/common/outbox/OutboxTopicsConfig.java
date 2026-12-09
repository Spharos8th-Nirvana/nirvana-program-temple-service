package com.nirvana.programtemple.common.outbox;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

// 발행하는 토픽을 앱 시작 때 없으면 만든다 (D-12 임시안: 서비스별 NewTopic). 이미 있는 토픽은 건드리지 않는다
// 인프라가 토픽을 따로 만들기로 하면 nirvana.events.create-topics=false 로 끈다
// 브로커에 닿지 못하면 KafkaAdmin 이 경고만 남기고 앱은 그대로 뜬다
@Configuration
@ConditionalOnProperty(name = "nirvana.events.create-topics", havingValue = "true", matchIfMissing = true)
public class OutboxTopicsConfig {

	// 파티션 3 (통합본 인프라 기준). 복제 수는 공용 3, 로컬 단일 브로커는 1
	private static final int PARTITIONS = 3;

	@Bean
	public KafkaAdmin.NewTopics outboxTopics(@Value("${nirvana.events.replication-factor:3}") int replicationFactor) {
		NewTopic[] topics = OutboxTopics.allTopics().stream()
			.map(name -> TopicBuilder.name(name).partitions(PARTITIONS).replicas(replicationFactor).build())
			.toArray(NewTopic[]::new);
		return new KafkaAdmin.NewTopics(topics);
	}
}
