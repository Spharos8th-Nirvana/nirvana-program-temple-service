package com.nirvana.programtemple.passport.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nirvana.programtemple.common.event.EventPayload;

// 18 BookingCompleted (booking → passport, 통합본 4.5). 이용완료(예약완료 아님)
// programUuid·scheduleUuid·completedAt 도 오지만 스탬프 발급에는 쓰지 않는다
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookingCompletedPayload(String bookingUuid, String userUuid, String templeUuid) implements EventPayload {

	public static final String EVENT_TYPE = "BookingCompleted";

	@Override
	public void validate() {
		EventPayload.requireUuid(bookingUuid, "bookingUuid");
		EventPayload.requireUuid(userUuid, "userUuid");
		EventPayload.requireUuid(templeUuid, "templeUuid");
	}
}
