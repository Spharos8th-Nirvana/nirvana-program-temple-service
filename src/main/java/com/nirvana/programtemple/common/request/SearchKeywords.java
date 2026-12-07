package com.nirvana.programtemple.common.request;

// 목록 검색어 정리. 앞뒤 공백을 지우고, 비었으면 null(조건 없음)로 본다
// LIKE 의 % _ 는 글자 그대로 찾도록 ! 로 막는다. JPQL 에서 ESCAPE '!' 와 같이 쓴다
// (MySQL 은 문자열 안의 \ 를 이스케이프로 읽어 ESCAPE '\' 가 깨지므로 ! 를 쓴다)
public final class SearchKeywords {

	public static final int KEYWORD_MAX = 50;
	private static final String ESCAPE = "!";

	private SearchKeywords() {
	}

	public static String normalize(String keyword) {
		if (keyword == null || keyword.isBlank()) {
			return null;
		}
		return keyword.strip();
	}

	// LIKE '%검색어%' 에 넣을 값. 검색어가 없으면 null
	public static String containsPattern(String keyword) {
		String normalized = normalize(keyword);
		if (normalized == null) {
			return null;
		}
		String escaped = normalized.replace(ESCAPE, ESCAPE + ESCAPE).replace("%", ESCAPE + "%").replace("_", ESCAPE + "_");
		return "%" + escaped + "%";
	}
}
