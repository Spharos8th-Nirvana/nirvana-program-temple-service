package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.temple.client.ProgramClient;
import com.nirvana.programtemple.temple.client.TempleBookingClient;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

@ExtendWith(MockitoExtension.class)
class TempleUsageValidatorTest {

	private static final UUID TEMPLE_UUID = UUID.randomUUID();

	@Mock
	private ProgramClient programClient;

	@Mock
	private TempleBookingClient bookingClient;

	@InjectMocks
	private TempleUsageValidator usageValidator;

	@Test
	void suspend_blockedByOnSalePrograms() {
		given(programClient.hasOnSalePrograms(TEMPLE_UUID)).willReturn(true);

		assertErrorCode(() -> usageValidator.validateStatusChange(TEMPLE_UUID, TempleStatus.ACTIVE,
			TempleStatus.INACTIVE), TempleErrorCode.TEMPLE_HAS_ON_SALE_PROGRAMS);
	}

	@Test
	void suspend_blockedByActiveBookings() {
		given(bookingClient.hasActiveBookings(TEMPLE_UUID)).willReturn(true);

		assertErrorCode(() -> usageValidator.validateStatusChange(TEMPLE_UUID, TempleStatus.ACTIVE,
			TempleStatus.INACTIVE), TempleErrorCode.TEMPLE_HAS_ACTIVE_BOOKINGS);
	}

	@Test
	void resume_hasNoCondition() {
		assertThatCode(() -> usageValidator.validateStatusChange(TEMPLE_UUID, TempleStatus.INACTIVE,
			TempleStatus.ACTIVE)).doesNotThrowAnyException();
		verify(programClient, never()).hasOnSalePrograms(any());
		verify(bookingClient, never()).hasActiveBookings(any());
	}

	@Test
	void close_blockedByActiveBookings() {
		given(bookingClient.hasActiveBookings(TEMPLE_UUID)).willReturn(true);

		assertErrorCode(() -> usageValidator.validateStatusChange(TEMPLE_UUID, TempleStatus.INACTIVE,
			TempleStatus.CLOSED), TempleErrorCode.TEMPLE_HAS_ACTIVE_BOOKINGS);
	}

	@Test
	void delete_blockedByPrograms() {
		given(programClient.hasPrograms(TEMPLE_UUID)).willReturn(true);

		assertErrorCode(() -> usageValidator.validateDeletable(TEMPLE_UUID), TempleErrorCode.TEMPLE_HAS_PROGRAMS);
	}

	@Test
	void delete_blockedByActiveBookings() {
		given(bookingClient.hasActiveBookings(TEMPLE_UUID)).willReturn(true);

		assertErrorCode(() -> usageValidator.validateDeletable(TEMPLE_UUID),
			TempleErrorCode.TEMPLE_HAS_ACTIVE_BOOKINGS);
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
