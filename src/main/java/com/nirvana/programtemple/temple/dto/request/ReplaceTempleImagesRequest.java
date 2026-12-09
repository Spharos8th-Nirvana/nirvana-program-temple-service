package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.temple.dto.request.TempleInputLimits.IMAGES_TOTAL_MAX;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 사찰 이미지 목록 통째 교체. 보낸 순서가 탭 안 순서가 된다. 빈 목록이면 이미지를 모두 뺀다
public record ReplaceTempleImagesRequest(
	@NotNull @Size(max = IMAGES_TOTAL_MAX) List<@Valid @NotNull TempleImageRequest> images
) {
}
