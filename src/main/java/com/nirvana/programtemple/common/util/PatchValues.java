package com.nirvana.programtemple.common.util;

// PATCH 요청에서 보내지 않은(null) 항목은 기존 값을 유지한다
public final class PatchValues {

	private PatchValues() {
	}

	public static <T> T orKeep(T newValue, T currentValue) {
		return newValue != null ? newValue : currentValue;
	}
}
