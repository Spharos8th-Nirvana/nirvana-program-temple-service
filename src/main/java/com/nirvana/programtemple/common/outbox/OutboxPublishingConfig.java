package com.nirvana.programtemple.common.outbox;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// outbox 발행기(@Scheduled)를 돌린다. 발행기는 nirvana.events.publishing-enabled 로 켜고 끈다
@Configuration
@EnableScheduling
public class OutboxPublishingConfig {
}
