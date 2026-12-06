package com.nirvana.programtemple.temple.dto.request;

import com.nirvana.programtemple.temple.entity.TempleStatus;

import jakarta.validation.constraints.NotNull;

public record ChangeTempleStatusRequest(
	@NotNull TempleStatus status
) {
}
