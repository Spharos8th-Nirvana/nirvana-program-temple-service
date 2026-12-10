package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.common.request.SearchKeywords.KEYWORD_MAX;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;

import com.nirvana.programtemple.common.request.SearchKeywords;
import com.nirvana.programtemple.program.entity.ProgramCategory;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

// 일반 사용자 프로그램 목록 조건 (와이어프레임 프로그램 메인 필터, PRG-Q-003·004·006·009)
// ?keyword=템플&region=11&category=TEMPLE_STAY&date=2026-12-20&languageSupport=true&minPrice=0&maxPrice=50000
// - keyword: 프로그램명 또는 사찰명 부분 일치
// - date: 그날 입실하는 판매 중 회차가 있는 프로그램
// - minPrice·maxPrice: 성인 참가비 기준
// [미구현] 인원 필터(PRG-Q-007). 잔여 좌석이 예약 서비스 소유라 Booking 조회가 필요하다 (D-18 미정)
public record ProgramSearchRequest(
	UUID templeUuid,
	ProgramCategory category,
	@Size(max = KEYWORD_MAX) String keyword,
	@Size(max = 20) String region,
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
	Boolean languageSupport,
	@Min(0) Integer minPrice,
	@Min(0) Integer maxPrice
) {

	public String templeUuidText() {
		return templeUuid == null ? null : templeUuid.toString();
	}

	public String keywordPattern() {
		return SearchKeywords.containsPattern(keyword);
	}

	public String regionCode() {
		return SearchKeywords.normalize(region);
	}

	@AssertTrue(message = "최소 가격은 최대 가격보다 클 수 없습니다.")
	public boolean isPriceRangeValid() {
		return minPrice == null || maxPrice == null || minPrice <= maxPrice;
	}
}
