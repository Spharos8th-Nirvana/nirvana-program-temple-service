package com.nirvana.programtemple.passport.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.passport.dto.response.PassportResponse;
import com.nirvana.programtemple.passport.dto.response.StampResponse;
import com.nirvana.programtemple.passport.entity.Stamp;
import com.nirvana.programtemple.passport.entity.UserPassport;
import com.nirvana.programtemple.passport.exception.PassportErrorCode;
import com.nirvana.programtemple.passport.repository.StampRepository;

@ExtendWith(MockitoExtension.class)
class PassportQueryServiceTest {

	private static final UUID USER_UUID = UUID.randomUUID();

	@Mock
	private PassportCommandService passportCommandService;

	@Mock
	private StampRepository stampRepository;

	@InjectMocks
	private PassportQueryService passportQueryService;

	@Test
	void getMyPassport_returnsPassportWithStampCount() {
		UserPassport passport = UserPassport.of(USER_UUID);
		given(passportCommandService.getOrCreate(USER_UUID)).willReturn(passport);
		given(stampRepository.countByUserUuid(USER_UUID.toString())).willReturn(3L);

		PassportResponse response = passportQueryService.getMyPassport(USER_UUID);

		assertThat(response.passportUuid().toString()).isEqualTo(passport.getUuid());
		assertThat(response.stampCount()).isEqualTo(3L);
	}

	@Test
	void listMyStamps_returnsStampsInRepositoryOrder() {
		Stamp newer = stamp("서울 사찰");
		Stamp older = stamp("부산 사찰");
		given(stampRepository.findByUserUuidOrderByIssuedAtDesc(USER_UUID.toString()))
			.willReturn(List.of(newer, older));

		List<StampResponse> responses = passportQueryService.listMyStamps(USER_UUID);

		assertThat(responses).extracting(StampResponse::templateName).containsExactly("서울 사찰", "부산 사찰");
	}

	@Test
	void getMyStamp_returnsOwnStamp() {
		Stamp stamp = stamp("서울 사찰");
		given(stampRepository.findByUuidAndUserUuid(stamp.getUuid(), USER_UUID.toString()))
			.willReturn(Optional.of(stamp));

		StampResponse response = passportQueryService.getMyStamp(USER_UUID, UUID.fromString(stamp.getUuid()));

		assertThat(response.templateName()).isEqualTo("서울 사찰");
	}

	@Test
	void getMyStamp_throwsNotFoundWhenStampIsNotMine() {
		UUID stampUuid = UUID.randomUUID();
		given(stampRepository.findByUuidAndUserUuid(stampUuid.toString(), USER_UUID.toString()))
			.willReturn(Optional.empty());

		assertThatThrownBy(() -> passportQueryService.getMyStamp(USER_UUID, stampUuid))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(PassportErrorCode.STAMP_NOT_FOUND);
	}

	// 발급 로직이 아직 없어 엔티티 생성 메서드가 없다. 시험에서만 값을 채운다
	private Stamp stamp(String templateName) {
		Stamp stamp = new TestStamp();
		ReflectionTestUtils.setField(stamp, "uuid", UUID.randomUUID().toString());
		ReflectionTestUtils.setField(stamp, "templeUuid", UUID.randomUUID().toString());
		ReflectionTestUtils.setField(stamp, "mediaUuid", UUID.randomUUID().toString());
		ReflectionTestUtils.setField(stamp, "templateName", templateName);
		ReflectionTestUtils.setField(stamp, "issuedAt", LocalDateTime.of(2026, 12, 9, 1, 0));
		return stamp;
	}

	private static class TestStamp extends Stamp {
	}
}
