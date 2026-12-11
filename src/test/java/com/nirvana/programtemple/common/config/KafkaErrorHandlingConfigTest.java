package com.nirvana.programtemple.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class KafkaErrorHandlingConfigTest {

	@Test
	void deadLetterTopic_usesGroupIdAsNameSuffix() {
		assertThat(KafkaErrorHandlingConfig.deadLetterTopic("passport-booking-completion"))
			.isEqualTo("nirvana.dlt.passport-booking-completion");
		assertThat(KafkaErrorHandlingConfig.deadLetterTopic("passport-stamp-template"))
			.isEqualTo("nirvana.dlt.passport-stamp-template");
	}
}
