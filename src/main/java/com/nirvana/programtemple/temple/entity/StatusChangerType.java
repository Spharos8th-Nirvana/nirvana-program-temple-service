package com.nirvana.programtemple.temple.entity;

// 사찰 상태를 바꾼 주체. 사찰 상태는 OWNER 만 바꾼다 (DDL templeStatusHistories)
public enum StatusChangerType {
	OWNER,
	SYSTEM
}
