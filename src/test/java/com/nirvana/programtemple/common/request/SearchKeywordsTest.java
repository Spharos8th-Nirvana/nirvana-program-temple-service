package com.nirvana.programtemple.common.request;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SearchKeywordsTest {

	@Test
	void containsPattern_trimsAndWraps() {
		assertThat(SearchKeywords.containsPattern("  봉은사 ")).isEqualTo("%봉은사%");
	}

	@Test
	void containsPattern_blankMeansNoCondition() {
		assertThat(SearchKeywords.containsPattern("   ")).isNull();
		assertThat(SearchKeywords.containsPattern(null)).isNull();
	}

	// % _ 를 글자 그대로 찾도록 ! 로 막는다
	@Test
	void containsPattern_escapesWildcards() {
		assertThat(SearchKeywords.containsPattern("100%_할인!")).isEqualTo("%100!%!_할인!!%");
	}
}
