package com.nirvana.programtemple.temple.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.PublicAccess;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.response.RegionResponse;
import com.nirvana.programtemple.temple.service.RegionService;

import lombok.RequiredArgsConstructor;

@PublicAccess
@RestController
@RequestMapping("/api/v1/regions")
@RequiredArgsConstructor
public class RegionController implements RegionApi {

	private final RegionService regionService;

	@GetMapping
	public ApiResponse<List<RegionResponse>> listRegions() {
		return ApiResponse.success(regionService.listRegions());
	}
}
