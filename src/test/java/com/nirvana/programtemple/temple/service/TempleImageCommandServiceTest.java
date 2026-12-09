package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.temple.dto.request.ReplaceTempleImagesRequest;
import com.nirvana.programtemple.temple.dto.request.TempleImageRequest;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleMedia;
import com.nirvana.programtemple.temple.entity.TempleMediaUsage;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.TempleMediaRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

@ExtendWith(MockitoExtension.class)
class TempleImageCommandServiceTest {

	private static final long TEMPLE_ID = 7L;
	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final UUID KEPT = UUID.randomUUID();
	private static final UUID ADDED = UUID.randomUUID();
	private static final UUID REMOVED = UUID.randomUUID();

	@Mock
	private TempleRepository templeRepository;

	@Mock
	private TempleMediaRepository mediaRepository;

	@Mock
	private TempleImageValidator imageValidator;

	@Mock
	private TempleImageReader imageReader;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@Mock
	private TempleEventRecorder templeEventRecorder;

	@Mock
	private TempleMediaEventRecorder mediaEventRecorder;

	@InjectMocks
	private TempleImageCommandService imageCommandService;

	@Test
	void replaceImages_replacesAllAndRecordsOnlyChangedMedia() {
		Temple temple = temple();
		UUID templeUuid = UUID.fromString(temple.getUuid());
		given(templeRepository.findByUuidForVersionIncrement(temple.getUuid())).willReturn(Optional.of(temple));
		given(mediaRepository.findMediaUuidsByTempleId(TEMPLE_ID)).willReturn(List.of(KEPT.toString(),
			REMOVED.toString()));
		ReplaceTempleImagesRequest request = new ReplaceTempleImagesRequest(List.of(
			image(KEPT, TempleMediaUsage.INTRODUCTION, true),
			image(ADDED, TempleMediaUsage.INTRODUCTION, false)));

		imageCommandService.replaceImages(templeUuid, request, OPERATOR_UUID);

		verify(permissionChecker).check(OPERATOR_UUID, templeUuid, OperatorAction.TEMPLE_UPDATE);
		verify(mediaRepository).deleteAllByTempleId(TEMPLE_ID);
		verify(mediaEventRecorder).recordAttached(temple, Set.of(ADDED.toString()), OPERATOR_UUID);
		verify(mediaEventRecorder).recordDetached(temple, Set.of(REMOVED.toString()), OPERATOR_UUID);
		verify(templeEventRecorder).recordUpserted(temple);
	}

	@Test
	void replaceImages_givesSortOrderPerUsageInSentOrder() {
		Temple temple = temple();
		given(templeRepository.findByUuidForVersionIncrement(temple.getUuid())).willReturn(Optional.of(temple));
		given(mediaRepository.findMediaUuidsByTempleId(TEMPLE_ID)).willReturn(List.of());
		UUID guideFirst = UUID.randomUUID();
		ReplaceTempleImagesRequest request = new ReplaceTempleImagesRequest(List.of(
			image(KEPT, TempleMediaUsage.INTRODUCTION, true),
			image(guideFirst, TempleMediaUsage.GUIDE, false),
			image(ADDED, TempleMediaUsage.INTRODUCTION, false)));

		imageCommandService.replaceImages(UUID.fromString(temple.getUuid()), request, OPERATOR_UUID);

		ArgumentCaptor<List<TempleMedia>> saved = ArgumentCaptor.forClass(List.class);
		verify(mediaRepository).saveAll(saved.capture());
		assertThat(saved.getValue())
			.extracting(TempleMedia::getMediaUuid, TempleMedia::getSortOrder, TempleMedia::getThumbnailed,
				TempleMedia::getTempleId, TempleMedia::getCreatedBy)
			.containsExactly(
				tuple(KEPT.toString(), 1000, true, TEMPLE_ID, OPERATOR_UUID.toString()),
				tuple(guideFirst.toString(), 1000, false, TEMPLE_ID,
					OPERATOR_UUID.toString()),
				tuple(ADDED.toString(), 2000, false, TEMPLE_ID,
					OPERATOR_UUID.toString()));
	}

	@Test
	void replaceImages_withEmptyList_detachesEverythingAndAttachesNothing() {
		Temple temple = temple();
		given(templeRepository.findByUuidForVersionIncrement(temple.getUuid())).willReturn(Optional.of(temple));
		given(mediaRepository.findMediaUuidsByTempleId(TEMPLE_ID)).willReturn(List.of(KEPT.toString()));

		imageCommandService.replaceImages(UUID.fromString(temple.getUuid()), new ReplaceTempleImagesRequest(List.of()),
			OPERATOR_UUID);

		verify(mediaEventRecorder).recordAttached(temple, Set.of(), OPERATOR_UUID);
		verify(mediaEventRecorder).recordDetached(temple, Set.of(KEPT.toString()), OPERATOR_UUID);
	}

	@Test
	void replaceImages_withoutPermission_changesNothing() {
		UUID templeUuid = UUID.randomUUID();
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
			.given(permissionChecker).check(OPERATOR_UUID, templeUuid, OperatorAction.TEMPLE_UPDATE);

		assertThatThrownBy(() -> imageCommandService.replaceImages(templeUuid, new ReplaceTempleImagesRequest(
			List.of()), OPERATOR_UUID)).isInstanceOf(BusinessException.class);

		verifyNoInteractions(imageValidator, mediaRepository, mediaEventRecorder, templeEventRecorder);
	}

	@Test
	void replaceImages_withInvalidImages_doesNotTouchStoredImages() {
		UUID templeUuid = UUID.randomUUID();
		ReplaceTempleImagesRequest request = new ReplaceTempleImagesRequest(
			List.of(image(KEPT, TempleMediaUsage.GUIDE, false)));
		willThrow(new BusinessException(TempleErrorCode.INVALID_REPRESENTATIVE_IMAGE))
			.given(imageValidator).validate(request.images());

		assertThatThrownBy(() -> imageCommandService.replaceImages(templeUuid, request, OPERATOR_UUID))
			.isInstanceOf(BusinessException.class);

		verify(mediaRepository, never()).deleteAllByTempleId(any());
		verify(mediaEventRecorder, never()).recordAttached(any(), anyCollection(), any());
		verify(templeEventRecorder, never()).recordUpserted(any());
	}

	@Test
	void replaceImages_whenTempleMissing_throwsNotFound() {
		UUID templeUuid = UUID.randomUUID();
		given(templeRepository.findByUuidForVersionIncrement(templeUuid.toString())).willReturn(Optional.empty());

		assertThatThrownBy(() -> imageCommandService.replaceImages(templeUuid, new ReplaceTempleImagesRequest(
			List.of()), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(exception -> ((BusinessException)exception).getErrorCode())
			.isEqualTo(TempleErrorCode.TEMPLE_NOT_FOUND);
	}

	private static Temple temple() {
		Temple temple = Temple.builder()
			.name("테스트 사찰")
			.region("11")
			.postalCode("00000")
			.address("테스트 주소")
			.contactNumber("000-0000-0000")
			.createdBy(OPERATOR_UUID.toString())
			.build();
		ReflectionTestUtils.setField(temple, "id", TEMPLE_ID);
		return temple;
	}

	private static TempleImageRequest image(UUID mediaUuid, TempleMediaUsage usage, boolean representative) {
		return new TempleImageRequest(mediaUuid, usage,
			"https://cdn.example.com/media/" + mediaUuid + ".jpg", representative);
	}
}
