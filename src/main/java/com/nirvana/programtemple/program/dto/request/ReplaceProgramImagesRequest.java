package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.MEDIA_URL_MAX;

import java.util.List;
import java.util.UUID;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramMedia;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// PUT: 프로그램 이미지 전체를 이 목록으로 바꾼다. 보낸 순서가 노출 순서다
// 장수·대표·중복·주소 형식은 ProgramImageValidator 가 확인한다 (INVALID_PROGRAM_IMAGES)
public record ReplaceProgramImagesRequest(
	@NotNull List<@NotNull @Valid Item> items
) {

	public record Item(
		@NotNull UUID mediaUuid,
		@NotBlank @Size(max = MEDIA_URL_MAX) String mediaUrl,
		@NotNull Boolean thumbnailed
	) {

		public ProgramMedia toEntity(Program program, int sortOrder, String operatorUuid) {
			return ProgramMedia.builder()
				.mediaUuid(mediaUuid.toString())
				.program(program)
				.mediaUrl(mediaUrl)
				.sortOrder(sortOrder)
				.thumbnailed(thumbnailed)
				.createdBy(operatorUuid)
				.build();
		}
	}
}
