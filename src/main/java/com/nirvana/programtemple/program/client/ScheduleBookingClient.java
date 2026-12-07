package com.nirvana.programtemple.program.client;

import java.util.UUID;

// 프로그램 도메인이 예약 서비스(booking-payment-service)에 묻는 것
public interface ScheduleBookingClient {

	// 이 회차에 취소되지 않은 예약이 있는지
	boolean hasBookings(UUID scheduleUuid);

	// 이 프로그램에 진행 중인 예약이 있는지 (판매 중지 전 확인, 12/07 결정)
	// 진행 중의 범위와 API 는 예약 서비스에 요청해 두었다. 나오면 맞춘다
	boolean hasOngoingBookings(UUID programUuid);

	// 예약·결제 이력이 하나라도 있는지 (취소된 것 포함). 하드 삭제 판단용 (결정 0015, PRG-X-010 별도 조회 요청)
	boolean hasBookingHistory(UUID scheduleUuid);

	boolean hasProgramBookingHistory(UUID programUuid);
}
