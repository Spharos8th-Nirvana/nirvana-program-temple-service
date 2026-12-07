package com.nirvana.programtemple.temple.event;

import com.nirvana.programtemple.temple.entity.Temple;

// 사찰 등록·수정·상태 변경을 다른 도메인에 알리는 내용. 프로그램 도메인이 templeGates 사본을 맞출 때 쓴다
// 지금은 같은 앱 안의 이벤트로 보낸다. Kafka(TempleUpserted, #37)가 붙으면 그 메시지로 바꾼다
// 상태는 사찰 enum 대신 이름으로 보내 받는 쪽이 사찰 코드에 묶이지 않게 한다
public record TempleChanged(
	String templeUuid,
	String templeName,
	String status,
	boolean statusChanging,
	Integer maxConcurrentCapacity,
	long sourceVersion
) {

	// 변경이 DB 에 반영된 뒤(flush 후) 불러야 version 이 맞다
	public static TempleChanged from(Temple temple) {
		return new TempleChanged(temple.getUuid(), temple.getName(), temple.getStatus().name(),
			Boolean.TRUE.equals(temple.getStatusChanging()), temple.getMaxConcurrentCapacity(),
			temple.getVersion() == null ? 0 : temple.getVersion());
	}
}
