package com.nirvana.programtemple.temple.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.nirvana.programtemple.temple.entity.TempleStatus;

// 운영자의 내 사찰 화면 한 번에 쓰는 응답 (#73): 기본 정보 + 이미지 + 읽기 전용 사업자 정보
// 공개·관리자 상세(TempleDetailResponse)와 따로 두어 사업자 정보가 다른 응답으로 새지 않게 한다
// 취소·환불 정책은 저장·버전이 따로라 cancellation-policy API 로 조회한다
public record MyTempleResponse(
	String templeUuid,
	String name,
	String region,
	String postalCode,
	String address,
	String addressDetail,
	BigDecimal latitude,
	BigDecimal longitude,
	String contactNumber,
	String introduction,
	String facilities,
	TempleStatus status,
	Integer maxConcurrentCapacity,
	Instant createdAt,
	Instant updatedAt,
	List<TempleImageResponse> images,
	// 연결된 승인 건이 없으면 null
	MyTempleBusinessResponse business
) {

	public static MyTempleResponse of(TempleDetailResponse detail, MyTempleBusinessResponse business) {
		return new MyTempleResponse(
			detail.templeUuid(),
			detail.name(),
			detail.region(),
			detail.postalCode(),
			detail.address(),
			detail.addressDetail(),
			detail.latitude(),
			detail.longitude(),
			detail.contactNumber(),
			detail.introduction(),
			detail.facilities(),
			detail.status(),
			detail.maxConcurrentCapacity(),
			detail.createdAt(),
			detail.updatedAt(),
			detail.images(),
			business);
	}
}
