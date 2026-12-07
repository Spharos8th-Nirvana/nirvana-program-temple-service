package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.*;

import java.time.LocalDate;
import java.util.UUID;

import com.nirvana.programtemple.common.request.InputLimits;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateProgramRequest(
	// 운영자의 이 사찰 권한은 서비스가 OperatorPermissionChecker 로 확인한다 (#24)
	// 사찰이 있고 프로그램을 등록할 수 있는 상태인지는 서비스가 TempleClient 로 확인한다
	@NotNull UUID templeUuid,
	@NotBlank @Size(max = NAME_MAX) String name,
	@NotNull ProgramCategory category,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) String description,
	@NotNull @Min(PRICE_MIN) Integer adultPrice,
	@NotNull @Min(PRICE_MIN) Integer youthPrice,
	@Min(NIGHTS_MIN) Integer nights,
	@Size(max = DIET_TYPE_MAX) String dietType,
	Boolean languageSupport,
	@Size(max = INTENSITY_MAX) String intensity,
	LocalDate startDate,
	LocalDate endDate,
	@NotBlank @Size(max = InputLimits.TEXT_MAX_LENGTH) String rules,
	@Size(max = SUMMARY_MAX) String summary,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) String preparation,
	@Email @Size(max = CONTACT_EMAIL_MAX) String contactEmail
) {

	public Program toEntity(String operatorUuid) {
		return Program.builder()
			.templeUuid(templeUuid.toString())
			.name(name)
			.category(category)
			.description(description)
			.adultPrice(adultPrice)
			.youthPrice(youthPrice)
			.nights(nights)
			.dietType(dietType)
			.languageSupport(languageSupport)
			.intensity(intensity)
			.startDate(startDate)
			.endDate(endDate)
			.rules(rules)
			.summary(summary)
			.preparation(preparation)
			.contactEmail(contactEmail)
			.createdBy(operatorUuid)
			.build();
	}
}
