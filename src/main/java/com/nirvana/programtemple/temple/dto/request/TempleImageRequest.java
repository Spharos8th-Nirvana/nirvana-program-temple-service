package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.temple.dto.request.TempleInputLimits.MEDIA_URL_MAX;

import java.util.UUID;

import com.nirvana.programtemple.temple.entity.TempleMediaUsage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 사찰 이미지 한 장. 프론트가 media 에 올린 뒤 받은 mediaUuid·mediaUrl 을 그대로 보낸다
public record TempleImageRequest(
	@NotNull UUID mediaUuid,
	@NotNull TempleMediaUsage usageType,
	@NotBlank @Size(max = MEDIA_URL_MAX) String mediaUrl,
	boolean representative
) {
}
