package com.nirvana.programtemple.temple.dto.response;

import com.nirvana.programtemple.temple.entity.Temple;

// 다른 도메인(프로그램 목록·상세)에 넘기는 사찰 요약. 화면에 사찰명·지역·주소·전화를 같이 보여줄 때 쓴다
public record TempleBriefResponse(
	String templeUuid,
	String name,
	String region,
	String address,
	String contactNumber
) {

	public static TempleBriefResponse from(Temple temple) {
		return new TempleBriefResponse(
			temple.getUuid(),
			temple.getName(),
			temple.getRegion(),
			temple.getAddress(),
			temple.getContactNumber());
	}
}
