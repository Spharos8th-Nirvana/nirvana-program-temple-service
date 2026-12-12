package com.nirvana.programtemple.common.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.nirvana.programtemple.common.exception.BusinessException;

// 커서 페이지네이션 공통 규칙 (#144): 1만 건 상한, 다음 여부, 커서 인코딩
class CursorPaginationTest {

	@Test
	void window_firstRequest_givesSizeAndReadsOneMore() {
		CursorWindow window = CursorWindow.of(0, 20);

		assertThat(window.limit()).isEqualTo(20);
		assertThat(window.fetchSize()).isEqualTo(21);
		assertThat(window.hasNext(21)).isTrue();
		assertThat(window.hasNext(20)).isFalse();
		assertThat(window.nextServed()).isEqualTo(20);
	}

	@Test
	void window_nearMaxResults_givesOnlyRemaining() {
		CursorWindow window = CursorWindow.of(CursorQuery.MAX_RESULTS - 5, 20);

		assertThat(window.limit()).isEqualTo(5);
		assertThat(window.hasNext(6)).isFalse();
	}

	@Test
	void window_atMaxResults_isExhausted() {
		assertThat(CursorWindow.of(CursorQuery.MAX_RESULTS, 20).exhausted()).isTrue();
	}

	@Test
	void window_trim_keepsOnlyLimit() {
		assertThat(CursorWindow.of(0, 2).trim(List.of(1, 2, 3))).containsExactly(1, 2);
		assertThat(CursorWindow.of(0, 2).trim(List.of(1))).containsExactly(1);
	}

	@Test
	void codec_roundTrip_keepsSeparatorAndKorean() {
		String cursor = CursorCodec.encode("NAME_ASC", "용주사.본사", "12");

		assertThat(CursorCodec.decode(cursor, 3)).containsExactly("NAME_ASC", "용주사.본사", "12");
	}

	@Test
	void codec_wrongFieldCountOrNotBase64_rejected() {
		String cursor = CursorCodec.encode("A", "B");

		assertThatThrownBy(() -> CursorCodec.decode(cursor, 3)).isInstanceOf(BusinessException.class);
		assertThatThrownBy(() -> CursorCodec.decode("@@@.###", 2)).isInstanceOf(BusinessException.class);
	}

	@Test
	void codec_servedOutOfRange_rejected() {
		assertThatThrownBy(() -> CursorCodec.toServed("-1")).isInstanceOf(BusinessException.class);
		assertThatThrownBy(() -> CursorCodec.toServed(String.valueOf(CursorQuery.MAX_RESULTS + 1)))
			.isInstanceOf(BusinessException.class);
	}

	@Test
	void query_defaultsSizeAndTreatsBlankCursorAsFirst() {
		assertThat(new CursorQuery(" ", null)).isEqualTo(new CursorQuery(null, CursorQuery.DEFAULT_SIZE));
	}
}
