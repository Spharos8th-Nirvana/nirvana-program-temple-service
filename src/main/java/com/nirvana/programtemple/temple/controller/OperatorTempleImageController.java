package com.nirvana.programtemple.temple.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.request.ReplaceTempleImagesRequest;
import com.nirvana.programtemple.temple.dto.response.TempleImageResponse;
import com.nirvana.programtemple.temple.service.TempleImageCommandService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 사찰 이미지 목록 교체 (#25)
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/temples")
@RequiredArgsConstructor
public class OperatorTempleImageController implements OperatorTempleImageApi {

	private final TempleImageCommandService imageCommandService;

	@PutMapping("/{templeUuid}/images")
	public ApiResponse<List<TempleImageResponse>> replaceImages(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid,
		@Valid @RequestBody ReplaceTempleImagesRequest request) {
		return ApiResponse.success(imageCommandService.replaceImages(templeUuid, request, operator.accountId()));
	}
}
