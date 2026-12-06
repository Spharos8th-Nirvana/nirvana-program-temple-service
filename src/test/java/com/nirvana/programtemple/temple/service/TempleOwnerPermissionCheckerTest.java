package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

@ExtendWith(MockitoExtension.class)
class TempleOwnerPermissionCheckerTest {

	private static final UUID TEMPLE_UUID = UUID.randomUUID();
	private static final UUID OWNER_UUID = UUID.randomUUID();

	@Mock
	private TempleInternalService templeInternalService;

	@InjectMocks
	private TempleOwnerPermissionChecker checker;

	@Test
	void allowsTempleOwner() {
		given(templeInternalService.getOwnerUuid(TEMPLE_UUID)).willReturn(OWNER_UUID.toString());

		assertThatCode(() -> checker.check(OWNER_UUID, TEMPLE_UUID, OperatorAction.PROGRAM_CREATE))
			.doesNotThrowAnyException();
	}

	@Test
	void allowsOwnerStoredInUppercase() {
		given(templeInternalService.getOwnerUuid(TEMPLE_UUID)).willReturn(OWNER_UUID.toString().toUpperCase());

		assertThatCode(() -> checker.check(OWNER_UUID, TEMPLE_UUID, OperatorAction.TEMPLE_UPDATE))
			.doesNotThrowAnyException();
	}

	@Test
	void forbidsOperatorOfAnotherTemple() {
		given(templeInternalService.getOwnerUuid(TEMPLE_UUID)).willReturn(OWNER_UUID.toString());

		assertThatThrownBy(() -> checker.check(UUID.randomUUID(), TEMPLE_UUID, OperatorAction.TEMPLE_UPDATE))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(CommonErrorCode.FORBIDDEN);
	}

	@Test
	void reportsMissingTempleAsNotFound() {
		given(templeInternalService.getOwnerUuid(TEMPLE_UUID))
			.willThrow(new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND));

		assertThatThrownBy(() -> checker.check(OWNER_UUID, TEMPLE_UUID, OperatorAction.TEMPLE_UPDATE))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(TempleErrorCode.TEMPLE_NOT_FOUND);
	}
}
