package com.nirvana.programtemple.temple.entity;

// 사찰 상태를 바꾼 주체 (DDL templeStatusHistories). 플랫폼 관리자도 상태를 바꿀 수 있다 (MEM-22)
public enum StatusChangerType {
	OWNER,
	// [임의] 팀 DDL 복사본(nirvana-docs)에는 아직 ADMIN 이 없다. 실제 DB 의 enum 에 ADMIN 이 있어야 저장된다
	ADMIN,
	SYSTEM
}
