package com.nirvana.programtemple.temple.entity;

import static com.nirvana.programtemple.temple.entity.TempleStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

// 상태 전이 표 (정책: CLOSED 불가역, INACTIVE → ACTIVE 재개 가능)
class TempleStatusTest {

	@ParameterizedTest(name = "{0} -> {1} : {2}")
	@CsvSource({
		"PREPARING, ACTIVE, true",
		"PREPARING, INACTIVE, false",
		"PREPARING, CLOSED, true",
		"ACTIVE, PREPARING, false",
		"ACTIVE, INACTIVE, true",
		"ACTIVE, CLOSED, true",
		"INACTIVE, PREPARING, false",
		"INACTIVE, ACTIVE, true",
		"INACTIVE, CLOSED, true",
		"CLOSED, PREPARING, false",
		"CLOSED, ACTIVE, false",
		"CLOSED, INACTIVE, false"
	})
	void canChangeTo_followsTransitionTable(TempleStatus from, TempleStatus to, boolean allowed) {
		assertThat(from.canChangeTo(to)).isEqualTo(allowed);
	}

	@ParameterizedTest
	@CsvSource({"PREPARING, true", "ACTIVE, true", "INACTIVE, false", "CLOSED, false"})
	void canHostPrograms_allowsOnlyPreparingAndActive(TempleStatus status, boolean expected) {
		assertThat(status.canHostPrograms()).isEqualTo(expected);
	}

	@ParameterizedTest
	@CsvSource({"PREPARING, false", "ACTIVE, true", "INACTIVE, true", "CLOSED, false"})
	void isPublic_showsActiveAndInactive(TempleStatus status, boolean expected) {
		assertThat(status.isPublic()).isEqualTo(expected);
		assertThat(PUBLIC_STATUSES.contains(status)).isEqualTo(expected);
	}
}
