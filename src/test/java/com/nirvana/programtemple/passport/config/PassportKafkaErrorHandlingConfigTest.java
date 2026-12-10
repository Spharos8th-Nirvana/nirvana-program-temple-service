package com.nirvana.programtemple.passport.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PassportKafkaErrorHandlingConfigTest {

	@Test
	void deadLetterTopic_usesGroupIdAsNameSuffix() {
		assertThat(PassportKafkaErrorHandlingConfig.deadLetterTopic("passport-booking-completion"))
			.isEqualTo("nirvana.dlt.passport-booking-completion");
		assertThat(PassportKafkaErrorHandlingConfig.deadLetterTopic("passport-stamp-template"))
			.isEqualTo("nirvana.dlt.passport-stamp-template");
	}
}
