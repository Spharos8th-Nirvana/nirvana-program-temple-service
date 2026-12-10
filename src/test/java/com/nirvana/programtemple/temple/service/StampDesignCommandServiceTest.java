package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.temple.dto.request.SaveStampDesignRequest;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.StampDesignStatus;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.StampDesignRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

@ExtendWith(MockitoExtension.class)
class StampDesignCommandServiceTest {

	private static final UUID TEMPLE_UUID = UUID.randomUUID();
	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final Long TEMPLE_ID = 1L;

	@Mock
	private StampDesignRepository stampDesignRepository;

	@Mock
	private TempleRepository templeRepository;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@Mock
	private StampDesignEventRecorder eventRecorder;

	@InjectMocks
	private StampDesignCommandService commandService;

	@Test
	void saveDraft_firstDesignBecomesVersionOneDraft() {
		givenLockedTemple();
		given(stampDesignRepository.findLastVersionNo(TEMPLE_ID)).willReturn(0);
		given(stampDesignRepository.save(any(StampDesign.class))).willAnswer(call -> call.getArgument(0));

		StampDesignResponse response = commandService.saveDraft(TEMPLE_UUID, request(UUID.randomUUID()),
			OPERATOR_UUID);

		assertThat(response.versionNo()).isEqualTo(1);
		assertThat(response.status()).isEqualTo(StampDesignStatus.DRAFT);
	}

	@Test
	void saveDraft_doesNotTouchActiveDesign() {
		givenLockedTemple();
		given(stampDesignRepository.findLastVersionNo(TEMPLE_ID)).willReturn(1);
		given(stampDesignRepository.save(any(StampDesign.class))).willAnswer(call -> call.getArgument(0));

		StampDesignResponse response = commandService.saveDraft(TEMPLE_UUID, request(UUID.randomUUID()),
			OPERATOR_UUID);

		assertThat(response.versionNo()).isEqualTo(2);
		verify(stampDesignRepository, never()).findByTempleIdAndStatus(any(), any());
		verifyNoInteractions(eventRecorder);
	}

	@Test
	void saveDraft_blockedWhenMediaAlreadyUsed() {
		UUID usedMedia = UUID.randomUUID();
		givenLockedTemple();
		given(stampDesignRepository.existsByMediaUuid(usedMedia.toString())).willReturn(true);

		assertErrorCode(() -> commandService.saveDraft(TEMPLE_UUID, request(usedMedia), OPERATOR_UUID),
			TempleErrorCode.STAMP_DESIGN_MEDIA_ALREADY_USED);
		verify(stampDesignRepository, never()).save(any());
	}

	@Test
	void saveDraft_blockedWhenNotPermitted() {
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
			.given(permissionChecker).check(OPERATOR_UUID, TEMPLE_UUID, OperatorAction.TEMPLE_UPDATE);

		assertErrorCode(() -> commandService.saveDraft(TEMPLE_UUID, request(UUID.randomUUID()), OPERATOR_UUID),
			CommonErrorCode.FORBIDDEN);
		verify(stampDesignRepository, never()).save(any());
	}

	@Test
	void updateDraft_changesContentAndKeepsStatus() {
		StampDesign draft = design(2);
		givenLockedTemple();
		givenDesign(draft);
		UUID newMedia = UUID.randomUUID();

		StampDesignResponse response = commandService.updateDraft(TEMPLE_UUID, uuidOf(draft),
			new SaveStampDesignRequest(newMedia, "새 이름", "설명", null), OPERATOR_UUID);

		assertThat(response.name()).isEqualTo("새 이름");
		assertThat(response.mediaUuid()).isEqualTo(newMedia.toString());
		assertThat(response.status()).isEqualTo(StampDesignStatus.DRAFT);
	}

	@Test
	void updateDraft_keepingSameMediaSkipsDuplicateCheck() {
		StampDesign draft = design(2);
		givenLockedTemple();
		givenDesign(draft);

		commandService.updateDraft(TEMPLE_UUID, uuidOf(draft),
			new SaveStampDesignRequest(UUID.fromString(draft.getMediaUuid()), "이름만 변경", null, null),
			OPERATOR_UUID);

		verify(stampDesignRepository, never()).existsByMediaUuid(any());
	}

	@Test
	void updateDraft_blockedWhenNewMediaAlreadyUsed() {
		StampDesign draft = design(2);
		UUID usedMedia = UUID.randomUUID();
		givenLockedTemple();
		givenDesign(draft);
		given(stampDesignRepository.existsByMediaUuid(usedMedia.toString())).willReturn(true);

		assertErrorCode(() -> commandService.updateDraft(TEMPLE_UUID, uuidOf(draft), request(usedMedia),
			OPERATOR_UUID), TempleErrorCode.STAMP_DESIGN_MEDIA_ALREADY_USED);
	}

	@ParameterizedTest
	@EnumSource(value = StampDesignStatus.class, names = {"ACTIVE", "DISABLED"})
	void updateDraft_blockedWhenNotDraft(StampDesignStatus status) {
		StampDesign design = designWithStatus(status);
		givenLockedTemple();
		givenDesign(design);

		assertErrorCode(() -> commandService.updateDraft(TEMPLE_UUID, uuidOf(design), request(UUID.randomUUID()),
			OPERATOR_UUID), TempleErrorCode.STAMP_DESIGN_NOT_DRAFT);
	}

	@Test
	void updateDraft_notFoundWhenDesignBelongsToAnotherTemple() {
		givenLockedTemple();
		UUID unknown = UUID.randomUUID();
		given(stampDesignRepository.findByUuidAndTempleId(unknown.toString(), TEMPLE_ID))
			.willReturn(Optional.empty());

		assertErrorCode(() -> commandService.updateDraft(TEMPLE_UUID, unknown, request(UUID.randomUUID()),
			OPERATOR_UUID), TempleErrorCode.STAMP_DESIGN_NOT_FOUND);
	}

	@Test
	void activate_firstDraftBecomesActive() {
		StampDesign draft = design(1);
		givenLockedTemple();
		givenDesign(draft);

		StampDesignResponse response = commandService.activate(TEMPLE_UUID, uuidOf(draft), OPERATOR_UUID);

		assertThat(response.status()).isEqualTo(StampDesignStatus.ACTIVE);
		verify(eventRecorder).recordActivated(any(Temple.class), eq(draft));
	}

	@Test
	void activate_disablesPreviousActiveDesign() {
		StampDesign previous = designWithStatus(StampDesignStatus.ACTIVE);
		StampDesign draft = design(2);
		givenLockedTemple();
		givenDesign(draft);
		given(stampDesignRepository.findByTempleIdAndStatus(TEMPLE_ID, StampDesignStatus.ACTIVE))
			.willReturn(Optional.of(previous));

		commandService.activate(TEMPLE_UUID, uuidOf(draft), OPERATOR_UUID);

		assertThat(previous.getStatus()).isEqualTo(StampDesignStatus.DISABLED);
		assertThat(draft.getStatus()).isEqualTo(StampDesignStatus.ACTIVE);
		verify(stampDesignRepository).flush();
		verify(eventRecorder).recordActivated(any(Temple.class), eq(draft));
	}

	@ParameterizedTest
	@EnumSource(value = StampDesignStatus.class, names = {"ACTIVE", "DISABLED"})
	void activate_blockedWhenNotDraft(StampDesignStatus status) {
		StampDesign design = designWithStatus(status);
		givenLockedTemple();
		givenDesign(design);

		assertErrorCode(() -> commandService.activate(TEMPLE_UUID, uuidOf(design), OPERATOR_UUID),
			TempleErrorCode.STAMP_DESIGN_NOT_DRAFT);
		verifyNoInteractions(eventRecorder);
	}

	private void givenLockedTemple() {
		given(templeRepository.findByUuidForVersionIncrement(TEMPLE_UUID.toString()))
			.willReturn(Optional.of(temple()));
	}

	private void givenDesign(StampDesign design) {
		given(stampDesignRepository.findByUuidAndTempleId(design.getUuid(), TEMPLE_ID))
			.willReturn(Optional.of(design));
	}

	private static Temple temple() {
		Temple temple = Temple.builder().name("청연사").createdBy(OPERATOR_UUID.toString()).build();
		ReflectionTestUtils.setField(temple, "id", TEMPLE_ID);
		return temple;
	}

	private static StampDesign design(int versionNo) {
		return request(UUID.randomUUID()).toEntity(TEMPLE_ID, versionNo, OPERATOR_UUID.toString());
	}

	private static StampDesign designWithStatus(StampDesignStatus status) {
		StampDesign design = design(1);
		ReflectionTestUtils.setField(design, "status", status);
		return design;
	}

	private static UUID uuidOf(StampDesign design) {
		return UUID.fromString(design.getUuid());
	}

	private static SaveStampDesignRequest request(UUID mediaUuid) {
		return new SaveStampDesignRequest(mediaUuid, "청연사 연꽃 도장", null, null);
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
