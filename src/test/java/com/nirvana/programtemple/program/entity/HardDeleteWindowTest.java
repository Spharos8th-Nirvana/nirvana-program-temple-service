package com.nirvana.programtemple.program.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class HardDeleteWindowTest {

	private static final LocalDateTime OPENED_AT = LocalDateTime.of(2027, 1, 1, 9, 0);

	@Test
	void openBeforeOpening() {
		assertThat(HardDeleteWindow.isOpen(null, OPENED_AT)).isTrue();
	}

	@Test
	void openUntilExactlySevenDaysAfterOpening() {
		assertThat(HardDeleteWindow.isOpen(OPENED_AT, OPENED_AT.plusDays(7))).isTrue();
		assertThat(HardDeleteWindow.isOpen(OPENED_AT, OPENED_AT.plusDays(7).plusSeconds(1))).isFalse();
	}
}
