package com.nirvana.programtemple.program.client;

import java.util.UUID;

// 프로그램 도메인이 예약 서비스(booking-payment-service)에 묻는 것
public interface ScheduleBookingClient {

	// 이 회차에 취소되지 않은 예약이 있는지
	boolean hasBookings(UUID scheduleUuid);
}
