package com.nirvana.programtemple.temple.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.request.SaveStampDesignRequest;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.service.StampDesignCommandService;
import com.nirvana.programtemple.temple.service.StampDesignQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 스탬프 도안 초안 저장·수정·활성화·목록 (#27)
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/temples/{templeUuid}/stamp-designs")
@RequiredArgsConstructor
public class OperatorStampDesignController implements OperatorStampDesignApi {

	private final StampDesignCommandService commandService;
	private final StampDesignQueryService queryService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<StampDesignResponse> saveDraft(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid,
		@Valid @RequestBody SaveStampDesignRequest request) {
		return ApiResponse.success(commandService.saveDraft(templeUuid, request, operator.accountId()));
	}

	@PutMapping("/{stampDesignUuid}")
	public ApiResponse<StampDesignResponse> updateDraft(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid,
		@PathVariable UUID stampDesignUuid,
		@Valid @RequestBody SaveStampDesignRequest request) {
		return ApiResponse.success(
			commandService.updateDraft(templeUuid, stampDesignUuid, request, operator.accountId()));
	}

	@PostMapping("/{stampDesignUuid}/activation")
	public ApiResponse<StampDesignResponse> activate(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid,
		@PathVariable UUID stampDesignUuid) {
		return ApiResponse.success(commandService.activate(templeUuid, stampDesignUuid, operator.accountId()));
	}

	@GetMapping
	public ApiResponse<List<StampDesignResponse>> listDesigns(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid) {
		return ApiResponse.success(queryService.listDesigns(templeUuid, operator.accountId()));
	}
}
