package com.nirvana.programtemple.program.client;

// 프로그램 화면에 같이 보여줄 사찰 요약 (와이어프레임 프로그램 카드·상세: 사찰명·지역·주소·전화)
public record TempleBrief(
	String templeUuid,
	String name,
	String region,
	String address,
	String contactNumber
) {
}
