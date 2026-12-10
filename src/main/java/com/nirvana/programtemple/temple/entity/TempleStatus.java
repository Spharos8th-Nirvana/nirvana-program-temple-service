package com.nirvana.programtemple.temple.entity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

// 사찰 운영 상태와 전이 규칙 (도메인별_확정_정책 Temple 운영 상태, 12/02 반영)
public enum TempleStatus {
	PREPARING,
	ACTIVE,
	INACTIVE,
	CLOSED;

	// 일반 사용자에게 보이는 상태. 일시 중단(INACTIVE) 사찰도 목록에는 보인다 (12/01 수연 결정)
	public static final Set<TempleStatus> PUBLIC_STATUSES =
		Collections.unmodifiableSet(EnumSet.of(ACTIVE, INACTIVE));

	public static final Set<TempleStatus> ALL_STATUSES =
		Collections.unmodifiableSet(EnumSet.allOf(TempleStatus.class));

	// INACTIVE → ACTIVE 재개는 조건 없음 (BK-51). CLOSED 는 되돌릴 수 없다 (TD-03 A)
	// [임의] 정책에 없는 PREPARING 관련 전이: PREPARING → ACTIVE·CLOSED 만 허용하고, PREPARING 으로 되돌리기는 막는다
	public boolean canChangeTo(TempleStatus target) {
		return switch (this) {
			case PREPARING -> target == ACTIVE || target == CLOSED;
			case ACTIVE -> target == INACTIVE || target == CLOSED;
			case INACTIVE -> target == ACTIVE || target == CLOSED;
			case CLOSED -> false;
		};
	}

	public boolean isPublic() {
		return PUBLIC_STATUSES.contains(this);
	}

	// 사용자에게 프로그램을 보여 주는 사찰 상태. 사찰과 프로그램 모두 ACTIVE 여야 노출한다 (#21, 12/07 결정)
	// 사찰 정보는 INACTIVE 여도 상태와 함께 보이지만(PUBLIC_STATUSES), 그 사찰의 프로그램은 숨긴다
	public static final TempleStatus PROGRAM_SELLING_STATUS = ACTIVE;

	public boolean sellsPrograms() {
		return this == PROGRAM_SELLING_STATUS;
	}

	// 프로그램은 PREPARING(개설 직후 초기 세팅, D-06 A)·ACTIVE 일 때만 등록할 수 있다. INACTIVE·CLOSED 는 막는다 (결정 0016, #69)
	public boolean canHostPrograms() {
		return this == PREPARING || this == ACTIVE;
	}
}
