package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.temple.dto.request.StampDesignInputLimits.CHANGE_REASON_MAX;
import static com.nirvana.programtemple.temple.dto.request.StampDesignInputLimits.DESCRIPTION_MAX;
import static com.nirvana.programtemple.temple.dto.request.StampDesignInputLimits.NAME_MAX;

import java.util.UUID;

import com.nirvana.programtemple.temple.entity.StampDesign;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 도안 초안 저장과 초안 수정이 같은 요청이다. 저장하면 새 버전(DRAFT)이 된다
// mediaUuid 는 media 서비스에 올린 이미지. [미구현] 업로드한 본인 이미지인지 media 에 확인
public record SaveStampDesignRequest(
	@NotNull UUID mediaUuid,
	@NotBlank @Size(max = NAME_MAX) String name,
	@Size(max = DESCRIPTION_MAX) String description,
	@Size(max = CHANGE_REASON_MAX) String changeReason
) {

	public StampDesign toEntity(Long templeId, int versionNo, String operatorUuid) {
		return StampDesign.builder()
			.templeId(templeId)
			.versionNo(versionNo)
			.mediaUuid(mediaUuid.toString())
			.name(name)
			.description(description)
			.changeReason(changeReason)
			.createdBy(operatorUuid)
			.build();
	}
}
