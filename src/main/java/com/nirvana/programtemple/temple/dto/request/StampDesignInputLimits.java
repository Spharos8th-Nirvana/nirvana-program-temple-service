package com.nirvana.programtemple.temple.dto.request;

// 스탬프 도안 입력값 제한. 길이는 DDL(04_temple.sql) stampTemplateVersions 를 따른다
public final class StampDesignInputLimits {

	public static final int NAME_MAX = 100;
	public static final int DESCRIPTION_MAX = 255;
	public static final int CHANGE_REASON_MAX = 255;

	private StampDesignInputLimits() {
	}
}
