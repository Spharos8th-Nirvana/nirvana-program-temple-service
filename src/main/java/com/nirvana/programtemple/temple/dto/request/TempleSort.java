package com.nirvana.programtemple.temple.dto.request;

import org.springframework.data.domain.Sort;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 일반 사용자 사찰 목록 정렬. 사찰명 가나다순(오름·내림) (도메인별_확정_정책 Temple 조회)
// 같은 이름이면 id 로 순서를 고정해 페이지가 넘어가도 항목이 겹치거나 빠지지 않게 한다
// [미구현] 인기순(즐겨찾기 많은 순). 즐겨찾기는 Member 소유라 Member API 가 필요하다 (TD-08)
@Getter
@RequiredArgsConstructor
public enum TempleSort {
	NAME_ASC(Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"))),
	NAME_DESC(Sort.by(Sort.Order.desc("name"), Sort.Order.asc("id")));

	public static final TempleSort DEFAULT = NAME_ASC;

	private final Sort sort;

	// 사찰명 내림차순인지 (커서 다음 조건의 비교 방향, #144)
	public boolean nameDescending() {
		return this == NAME_DESC;
	}
}
