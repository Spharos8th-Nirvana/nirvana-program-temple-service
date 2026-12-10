package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.temple.dto.request.TempleImageRequest;
import com.nirvana.programtemple.temple.entity.TempleMediaUsage;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

class TempleImageValidatorTest {

	private final TempleImageValidator validator = new TempleImageValidator();

	@Test
	void validate_withEmptyList_passes() {
		assertThatCode(() -> validator.validate(List.of())).doesNotThrowAnyException();
	}

	@Test
	void validate_withOneRepresentativeAcrossUsages_passes() {
		List<TempleImageRequest> images = List.of(
			image(TempleMediaUsage.INTRODUCTION, true),
			image(TempleMediaUsage.INTRODUCTION, false),
			image(TempleMediaUsage.GUIDE, false));

		assertThatCode(() -> validator.validate(images)).doesNotThrowAnyException();
	}

	@Test
	void validate_withTenImagesPerUsage_passes() {
		List<TempleImageRequest> images = new ArrayList<>(images(TempleMediaUsage.INTRODUCTION, 10, true));
		images.addAll(images(TempleMediaUsage.GUIDE, 10, false));

		assertThatCode(() -> validator.validate(images)).doesNotThrowAnyException();
	}

	@Test
	void validate_withElevenImagesInOneUsage_throwsTooMany() {
		List<TempleImageRequest> images = images(TempleMediaUsage.GUIDE, 11, true);

		assertCode(images, TempleErrorCode.TOO_MANY_TEMPLE_IMAGES);
	}

	@ParameterizedTest
	@ValueSource(ints = {0, 2})
	void validate_withWrongRepresentativeCount_throwsInvalidRepresentative(int representativeCount) {
		List<TempleImageRequest> images = IntStream.range(0, 3)
			.mapToObj(index -> image(TempleMediaUsage.INTRODUCTION, index < representativeCount))
			.toList();

		assertCode(images, TempleErrorCode.INVALID_REPRESENTATIVE_IMAGE);
	}

	@Test
	void validate_withSameMediaInTwoUsages_throwsDuplicate() {
		UUID mediaUuid = UUID.randomUUID();
		List<TempleImageRequest> images = List.of(
			new TempleImageRequest(mediaUuid, TempleMediaUsage.INTRODUCTION, urlOf(mediaUuid, "jpg"), true),
			new TempleImageRequest(mediaUuid, TempleMediaUsage.GUIDE, urlOf(mediaUuid, "jpg"), false));

		assertCode(images, TempleErrorCode.DUPLICATE_TEMPLE_IMAGE);
	}

	@ParameterizedTest
	@ValueSource(strings = {"jpg", "png", "webp", "JPG"})
	void validate_withAllowedExtension_passes(String extension) {
		UUID mediaUuid = UUID.randomUUID();
		List<TempleImageRequest> images = List.of(
			new TempleImageRequest(mediaUuid, TempleMediaUsage.INTRODUCTION, urlOf(mediaUuid, extension), true));

		assertThatCode(() -> validator.validate(images)).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@ValueSource(strings = {"https://cdn.example.com/media/%s.gif", "https://cdn.example.com/media/%s",
		"https://cdn.example.com/files/%s.jpg", "https://cdn.example.com/media/other.jpg",
		"https://cdn.example.com/xmedia/%s.jpg"})
	void validate_withMismatchedMediaUrl_throwsInvalidMediaUrl(String urlTemplate) {
		UUID mediaUuid = UUID.randomUUID();
		String url = urlTemplate.formatted(mediaUuid);
		List<TempleImageRequest> images = List.of(
			new TempleImageRequest(mediaUuid, TempleMediaUsage.INTRODUCTION, url, true));

		assertCode(images, TempleErrorCode.INVALID_MEDIA_URL);
	}

	@Test
	void validate_withMediaUrlOfOtherUuid_throwsInvalidMediaUrl() {
		UUID mediaUuid = UUID.randomUUID();
		List<TempleImageRequest> images = List.of(new TempleImageRequest(
			mediaUuid, TempleMediaUsage.INTRODUCTION, urlOf(UUID.randomUUID(), "jpg"), true));

		assertCode(images, TempleErrorCode.INVALID_MEDIA_URL);
	}

	private void assertCode(List<TempleImageRequest> images, ErrorCode expected) {
		assertThatThrownBy(() -> validator.validate(images))
			.isInstanceOf(BusinessException.class)
			.extracting(exception -> ((BusinessException)exception).getErrorCode())
			.isEqualTo(expected);
	}

	private static List<TempleImageRequest> images(TempleMediaUsage usage, int count, boolean firstRepresentative) {
		return IntStream.range(0, count)
			.mapToObj(index -> image(usage, firstRepresentative && index == 0))
			.toList();
	}

	private static TempleImageRequest image(TempleMediaUsage usage, boolean representative) {
		UUID mediaUuid = UUID.randomUUID();
		return new TempleImageRequest(mediaUuid, usage, urlOf(mediaUuid, "jpg"), representative);
	}

	private static String urlOf(UUID mediaUuid, String extension) {
		return "https://cdn.example.com/media/" + mediaUuid + "." + extension;
	}
}
