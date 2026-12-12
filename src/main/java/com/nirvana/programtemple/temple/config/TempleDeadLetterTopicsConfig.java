package com.nirvana.programtemple.temple.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

import com.nirvana.programtemple.common.config.KafkaErrorHandlingConfig;

// 사찰이 받는 그룹의 DLT 를 앱 시작 때 없으면 만든다 (D-12 임시안: 소비 서비스는 자기 DLT 를 NewTopic 으로 선언)
// 파티션은 원본 토픽과 같은 3개, 보존 14일. 인프라가 따로 만들면 nirvana.events.create-topics=false 로 끈다
@Configuration
@ConditionalOnProperty(name = "nirvana.events.create-topics", havingValue = "true", matchIfMissing = true)
public class TempleDeadLetterTopicsConfig {

	private static final int PARTITIONS = 3;
	private static final String RETENTION_14_DAYS_MS = "1209600000";

	@Bean
	public KafkaAdmin.NewTopics templeDeadLetterTopics(
		@Value("${nirvana.events.replication-factor:3}") int replicationFactor) {
		return new KafkaAdmin.NewTopics(deadLetterTopic("temple-owner-review", replicationFactor));
	}

	private NewTopic deadLetterTopic(String groupId, int replicationFactor) {
		return TopicBuilder.name(KafkaErrorHandlingConfig.deadLetterTopic(groupId))
			.partitions(PARTITIONS)
			.replicas(replicationFactor)
			.config("retention.ms", RETENTION_14_DAYS_MS)
			.build();
	}
}
