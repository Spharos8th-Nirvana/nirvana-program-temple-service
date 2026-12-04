package com.nirvana.programtemple.temple.entity;

import java.math.BigDecimal;

// 사찰 기본 정보 수정값. null 인 항목은 바꾸지 않는다
public record TempleInfoChange(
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
	Integer maxConcurrentCapacity
) {
}
