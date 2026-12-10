package com.nirvana.programtemple.passport.event;

// 형식이 잘못된 이벤트 (JSON 아님·필수 값 누락·키 불일치·모르는 schemaVersion)
// 다시 받아도 결과가 같으므로 재시도 없이 바로 DLT 로 보낸다 (Kafka 통합본 K-15)
public class InvalidEventException extends RuntimeException {

	// 무엇이 잘못됐는지만 적는다. 이용자 식별값 같은 개인정보는 넣지 않는다
	public InvalidEventException(String message) {
		super(message);
	}
}
