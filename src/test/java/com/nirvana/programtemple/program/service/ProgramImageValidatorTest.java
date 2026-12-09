package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramImagesRequest.Item;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;

class ProgramImageValidatorTest {

	private final ProgramImageValidator validator = new ProgramImageValidator();

	@Test
	void acceptsEmptyListAndTenImagesWithOneThumbnail() {
		List<Item> ten = IntStream.range(0, 10).mapToObj(i -> item(UUID.randomUUID(), i == 0)).toList();

		assertThatCode(() -> validator.validate(List.of())).doesNotThrowAnyException();
		assertThatCode(() -> validator.validate(ten)).doesNotThrowAnyException();
	}

	static Stream<List<Item>> invalidLists() {
		UUID same = UUID.randomUUID();
		UUID uuid = UUID.randomUUID();
		return Stream.of(
			IntStream.range(0, 11).mapToObj(i -> item(UUID.randomUUID(), i == 0)).toList(),
			List.of(item(UUID.randomUUID(), false)),
			List.of(item(UUID.randomUUID(), true), item(UUID.randomUUID(), true)),
			List.of(item(same, true), item(same, false)),
			List.of(new Item(uuid, "https://cdn.example.com/media/" + UUID.randomUUID() + ".jpg", true)),
			List.of(new Item(uuid, "https://cdn.example.com/media/" + uuid + ".gif", true)));
	}

	@ParameterizedTest
	@MethodSource("invalidLists")
	void rejectsBrokenImageRules(List<Item> items) {
		assertThatThrownBy(() -> validator.validate(items))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.INVALID_PROGRAM_IMAGES);
	}

	private static Item item(UUID mediaUuid, boolean thumbnailed) {
		return new Item(mediaUuid, "https://cdn.example.com/media/" + mediaUuid + ".webp", thumbnailed);
	}
}
