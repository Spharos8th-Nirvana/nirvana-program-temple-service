package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.common.request.InputLimits.NOT_BLANK_PATTERN;
import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.*;

import java.time.LocalDate;

import com.nirvana.programtemple.common.request.InputLimits;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramInfoChange;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// PATCH: 보내지 않은(null) 항목은 바꾸지 않는다
// 비우기는 종료일만 지원한다. "clearEndDate": true 로 상시 프로그램으로 되돌린다 (12/02 결정)
public record UpdateProgramRequest(
	@Size(max = NAME_MAX) @Pattern(regexp = NOT_BLANK_PATTERN) String name,
	ProgramCategory category,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) String description,
	@Min(PRICE_MIN) Integer adultPrice,
	@Min(PRICE_MIN) Integer youthPrice,
	@Min(NIGHTS_MIN) Integer nights,
	// 식사·난이도는 정해진 값 없이 문자열로 받는다. 화면은 예시 문구를 보여 준다 (12/07 결정)
	@Schema(description = "식사", example = "채식") @Size(max = DIET_TYPE_MAX) String dietType,
	Boolean languageSupport,
	@Schema(description = "난이도", example = "하") @Size(max = INTENSITY_MAX) String intensity,
	LocalDate startDate,
	LocalDate endDate,
	Boolean clearEndDate,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) @Pattern(regexp = NOT_BLANK_PATTERN) String rules,
	@Size(max = SUMMARY_MAX) String summary,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) String preparation,
	@Email @Size(max = CONTACT_EMAIL_MAX) String contactEmail
) {

	@AssertTrue(message = "종료일 지정과 비우기를 함께 요청할 수 없습니다.")
	public boolean isEndDateChangeSingle() {
		return !(clearsEndDate() && endDate != null);
	}

	public ProgramInfoChange toChange() {
		return new ProgramInfoChange(name, category, description, adultPrice, youthPrice, nights, dietType,
			languageSupport, intensity, startDate, endDate, clearsEndDate(), rules, summary, preparation, contactEmail);
	}

	private boolean clearsEndDate() {
		return Boolean.TRUE.equals(clearEndDate);
	}
}
