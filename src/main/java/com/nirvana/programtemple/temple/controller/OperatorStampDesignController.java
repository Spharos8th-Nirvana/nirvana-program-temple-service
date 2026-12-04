package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.CurrentOperator;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.request.ReplaceStampDesignRequest;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.service.StampDesignService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 스탬프 도안 (사찰당 하나, 게이트웨이 경로 등록표 TEM-I-004)
@RestController
@RequestMapping("/api/v1/temples/{templeUuid}/stamp-design")
@RequiredArgsConstructor
public class OperatorStampDesignController {

	private final StampDesignService stampDesignService;

	@PutMapping
	public ApiResponse<StampDesignResponse> replaceStampDesign(
		@CurrentOperator UUID operatorUuid,
		@PathVariable UUID templeUuid,
		@Valid @RequestBody ReplaceStampDesignRequest request) {
		return ApiResponse.success(stampDesignService.replace(templeUuid, request, operatorUuid));
	}

	@GetMapping
	public ApiResponse<StampDesignResponse> getStampDesign(
		@CurrentOperator UUID operatorUuid,
		@PathVariable UUID templeUuid) {
		return ApiResponse.success(stampDesignService.getActive(templeUuid));
	}
}
