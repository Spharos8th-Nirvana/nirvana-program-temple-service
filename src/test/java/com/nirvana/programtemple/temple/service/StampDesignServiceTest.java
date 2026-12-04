package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.temple.dto.request.ReplaceStampDesignRequest;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.StampDesignStatus;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.StampDesignRepository;

@ExtendWith(MockitoExtension.class)
class StampDesignServiceTest {

	private static final UUID TEMPLE_UUID = UUID.randomUUID();
	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final Long TEMPLE_ID = 1L;

	@Mock
	private StampDesignRepository stampDesignRepository;

	@Mock
	private TempleReader templeReader;

	@InjectMocks
	private StampDesignService stampDesignService;

	@Test
	void replace_firstDesignBecomesVersionOne() {
		given(templeReader.getTempleForUpdate(TEMPLE_UUID)).willReturn(temple());
		given(stampDesignRepository.findLastVersionNo(TEMPLE_ID)).willReturn(0);
		given(stampDesignRepository.save(any(StampDesign.class))).willAnswer(invocation -> invocation.getArgument(0));

		StampDesignResponse response = stampDesignService.replace(TEMPLE_UUID, request(UUID.randomUUID()),
			OPERATOR_UUID);

		assertThat(response.versionNo()).isEqualTo(1);
	}

	@Test
	void replace_disablesPreviousActiveDesign() {
		StampDesign previous = design(1);
		given(templeReader.getTempleForUpdate(TEMPLE_UUID)).willReturn(temple());
		given(stampDesignRepository.findByTempleIdAndStatus(TEMPLE_ID, StampDesignStatus.ACTIVE))
			.willReturn(Optional.of(previous));
		given(stampDesignRepository.findLastVersionNo(TEMPLE_ID)).willReturn(1);
		given(stampDesignRepository.save(any(StampDesign.class))).willAnswer(invocation -> invocation.getArgument(0));

		StampDesignResponse response = stampDesignService.replace(TEMPLE_UUID, request(UUID.randomUUID()),
			OPERATOR_UUID);

		assertThat(previous.getStatus()).isEqualTo(StampDesignStatus.DISABLED);
		assertThat(response.versionNo()).isEqualTo(2);
	}

	@Test
	void replace_blockedWhenMediaAlreadyUsed() {
		UUID usedMedia = UUID.randomUUID();
		given(templeReader.getTempleForUpdate(TEMPLE_UUID)).willReturn(temple());
		given(stampDesignRepository.existsByMediaUuid(usedMedia.toString())).willReturn(true);

		assertErrorCode(() -> stampDesignService.replace(TEMPLE_UUID, request(usedMedia), OPERATOR_UUID),
			TempleErrorCode.STAMP_DESIGN_MEDIA_ALREADY_USED);
		verify(stampDesignRepository, never()).save(any());
	}

	@Test
	void getActive_notFoundWhenNoDesign() {
		given(templeReader.getTemple(TEMPLE_UUID)).willReturn(temple());
		given(stampDesignRepository.findByTempleIdAndStatus(TEMPLE_ID, StampDesignStatus.ACTIVE))
			.willReturn(Optional.empty());

		assertErrorCode(() -> stampDesignService.getActive(TEMPLE_UUID), TempleErrorCode.STAMP_DESIGN_NOT_FOUND);
	}

	private static Temple temple() {
		Temple temple = Temple.builder().name("청연사").createdBy(OPERATOR_UUID.toString()).build();
		ReflectionTestUtils.setField(temple, "id", TEMPLE_ID);
		return temple;
	}

	private static StampDesign design(int versionNo) {
		return request(UUID.randomUUID()).toEntity(TEMPLE_ID, versionNo, OPERATOR_UUID.toString());
	}

	private static ReplaceStampDesignRequest request(UUID mediaUuid) {
		return new ReplaceStampDesignRequest(mediaUuid, "청연사 연꽃 도장", null, null);
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
