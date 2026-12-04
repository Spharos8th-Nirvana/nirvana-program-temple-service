package com.nirvana.programtemple.temple.client;

import java.util.UUID;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

// [미구현] 예약 서비스 API 가 아직 없어 임시로 "예약 없음"을 돌려준다
// 예약 API 가 생기면 HTTP 구현으로 바꾼다. 그 전까지는 예약 확인 규칙이 실제로 막지 못한다
@Slf4j
@Component
public class StubTempleBookingClient implements TempleBookingClient {

	@Override
	public boolean hasActiveBookings(UUID templeUuid) {
		log.warn("Booking API not connected. Assuming no active bookings for temple {}", templeUuid);
		return false;
	}
}
