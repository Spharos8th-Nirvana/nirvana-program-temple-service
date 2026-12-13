package com.nirvana.programtemple.temple.client;

import java.util.UUID;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

// 예약 확인을 끈 환경(nirvana.booking.usage-check-enabled=false)에서 쓰는 임시 구현. 항상 "예약 없음"을 돌려주므로 규칙이 막지 못한다
// 켜면 HttpTempleBookingClient 가 우선한다
@Slf4j
@Component
public class StubTempleBookingClient implements TempleBookingClient {

	@Override
	public boolean hasActiveBookings(UUID templeUuid) {
		log.warn("Booking API not connected. Assuming no active bookings for temple {}", templeUuid);
		return false;
	}
}
