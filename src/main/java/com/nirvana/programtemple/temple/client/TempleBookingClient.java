package com.nirvana.programtemple.temple.client;

import java.util.UUID;

// 사찰 도메인이 예약 서비스(booking-payment-service)에 묻는 것
public interface TempleBookingClient {

	// 이 사찰에 결제 대기·확정 예약이 있는지
	boolean hasActiveBookings(UUID templeUuid);
}
