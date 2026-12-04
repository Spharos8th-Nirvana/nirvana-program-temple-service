package com.nirvana.programtemple.program.entity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

// 신규 프로그램은 SUSPENDED(중지)로 시작한다
public enum ProgramStatus {
	ACTIVE,
	SUSPENDED;

	public static final Set<ProgramStatus> ALL_STATUSES =
		Collections.unmodifiableSet(EnumSet.allOf(ProgramStatus.class));
}
