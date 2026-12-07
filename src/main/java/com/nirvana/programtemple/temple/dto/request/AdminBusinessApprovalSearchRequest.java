package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.common.request.SearchKeywords.KEYWORD_MAX;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.nirvana.programtemple.common.request.SearchKeywords;
import com.nirvana.programtemple.common.time.KstDateTimes;
import com.nirvana.programtemple.temple.entity.ApprovalStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

// 관리자 승인 신청 목록 조건 (와이어프레임 관리자 4. 운영자 및 사찰 관리 > 사찰 등록 신청)
// ?status=PENDING&from=2026-12-01&to=2026-12-07&keyword=1234567890
// - from·to: 신청일(한국 날짜, 양끝 포함)
// - keyword: 등록번호 또는 상호명 부분 일치
// [하지 않음] 화면의 "API 확인 결과" 필터. 자동 승인(사업자번호 API)을 쓰지 않기로 해 값이 하나뿐이다 (12/6 결정)
// [미구현] "신청인 ID" 검색. 로그인 아이디는 Auth 소유라 여기엔 운영자 UUID 만 있다
public record AdminBusinessApprovalSearchRequest(
	ApprovalStatus status,
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
	@Size(max = KEYWORD_MAX) String keyword
) {

	@AssertTrue(message = "조회 시작일은 종료일보다 늦을 수 없습니다.")
	public boolean isRangeValid() {
		return from == null || to == null || !from.isAfter(to);
	}

	// createdAt 은 UTC 로 저장되므로 한국 날짜 경계를 UTC 로 바꿔 비교한다
	public LocalDateTime createdFromUtc() {
		return from == null ? null : KstDateTimes.startOfDayInUtc(from);
	}

	// 끝 날짜 다음 날 0시 전까지
	public LocalDateTime createdBeforeUtc() {
		return to == null ? null : KstDateTimes.startOfDayInUtc(to.plusDays(1));
	}

	public String keywordPattern() {
		return SearchKeywords.containsPattern(keyword);
	}
}
