package com.nirvana.programtemple.temple.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.client.ProgramClient;
import com.nirvana.programtemple.temple.client.TempleBookingClient;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

import lombok.RequiredArgsConstructor;

// 사찰이 다른 도메인(프로그램·예약)에서 아직 쓰이고 있어 상태 변경·삭제를 막아야 하는지 확인한다
// 조건마다 에러 코드가 달라 화면에서 이유를 안내할 수 있다 (정책: 전환 조건 미충족 시 이유 안내)
@Component
@RequiredArgsConstructor
public class TempleUsageValidator {

	private final ProgramClient programClient;
	private final TempleBookingClient bookingClient;

	public void validateStatusChange(UUID templeUuid, TempleStatus currentStatus, TempleStatus newStatus) {
		// ACTIVE → INACTIVE: 판매 중 프로그램과 결제 대기·확정 예약이 없어야 한다 (BK-51)
		if (currentStatus == TempleStatus.ACTIVE && newStatus == TempleStatus.INACTIVE) {
			validateNoOnSalePrograms(templeUuid);
			validateNoActiveBookings(templeUuid);
		}
		// CLOSED: 진행 중 예약이 없어야 한다 (TD-03 A)
		if (newStatus == TempleStatus.CLOSED) {
			validateNoActiveBookings(templeUuid);
		}
	}

	// 프로그램·예약이 남은 사찰은 삭제할 수 없다 (12/02 결정)
	public void validateDeletable(UUID templeUuid) {
		if (programClient.hasPrograms(templeUuid)) {
			throw new BusinessException(TempleErrorCode.TEMPLE_HAS_PROGRAMS);
		}
		validateNoActiveBookings(templeUuid);
	}

	private void validateNoOnSalePrograms(UUID templeUuid) {
		if (programClient.hasOnSalePrograms(templeUuid)) {
			throw new BusinessException(TempleErrorCode.TEMPLE_HAS_ON_SALE_PROGRAMS);
		}
	}

	private void validateNoActiveBookings(UUID templeUuid) {
		if (bookingClient.hasActiveBookings(templeUuid)) {
			throw new BusinessException(TempleErrorCode.TEMPLE_HAS_ACTIVE_BOOKINGS);
		}
	}
}
