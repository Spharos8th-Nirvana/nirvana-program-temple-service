package com.nirvana.programtemple.program.entity;

// templeGates.status. 사찰 운영 상태의 사본이라 값은 사찰 쪽과 같다
// 사찰 코드에 묶이지 않으려고 프로그램 도메인에 따로 둔다
public enum TempleGateStatus {
	PREPARING,
	ACTIVE,
	INACTIVE,
	CLOSED
}
