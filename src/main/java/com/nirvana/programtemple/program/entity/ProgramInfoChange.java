package com.nirvana.programtemple.program.entity;

import java.time.LocalDate;

// 프로그램 기본 정보 수정값. null 인 항목은 바꾸지 않는다
// clearEndDate 가 true 면 종료일을 비워 상시 프로그램으로 만든다
public record ProgramInfoChange(
	String name,
	ProgramCategory category,
	String description,
	Integer adultPrice,
	Integer youthPrice,
	Integer nights,
	String dietType,
	Boolean languageSupport,
	String intensity,
	LocalDate startDate,
	LocalDate endDate,
	boolean clearEndDate,
	String rules,
	String summary,
	String preparation,
	String contactEmail
) {
}
