package com.nirvana.programtemple.temple.dto.response;

import com.nirvana.programtemple.temple.entity.Region;

public record RegionResponse(String code, String name) {

	public static RegionResponse from(Region region) {
		return new RegionResponse(region.getCode(), region.getName());
	}
}
