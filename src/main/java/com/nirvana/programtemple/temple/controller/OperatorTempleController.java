package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.AccountType;
import com.nirvana.programtemple.common.auth.CurrentAccount;
import com.nirvana.programtemple.common.auth.LoginAccount;
import com.nirvana.programtemple.common.auth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.request.ChangeTempleStatusRequest;
import com.nirvana.programtemple.temple.dto.request.CreateTempleRequest;
import com.nirvana.programtemple.temple.dto.request.UpdateTempleRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.service.TempleCommandService;
import com.nirvana.programtemple.temple.service.TempleQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 사찰 등록·수정·상태 변경·삭제
// 클래스 이름은 Operator 접두사를 쓰고, URL 에는 운영자 접두사를 두지 않는다 (12/02 결정)
// [미구현] 운영자가 자기 사찰을 상태와 상관없이(PREPARING 포함) 조회하는 API. 권한 연결 때 함께 만든다 (12/02 결정)
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/temples")
@RequiredArgsConstructor
public class OperatorTempleController {

	private final TempleCommandService templeCommandService;
	private final TempleQueryService templeQueryService;

	// 내 사찰. 공개 조회 /{templeUuid} 와 겹치지 않게 me 를 쓴다 (컨벤션 07, #42)
	@GetMapping("/me")
	public ApiResponse<TempleDetailResponse> getMyTemple(@LoginAccount CurrentAccount operator) {
		return ApiResponse.success(templeQueryService.getMyTemple(operator.accountId()));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<TempleDetailResponse> createTemple(
		@LoginAccount CurrentAccount operator,
		@Valid @RequestBody CreateTempleRequest request) {
		return ApiResponse.success(templeCommandService.createTemple(request, operator.accountId()));
	}

	@PatchMapping("/{templeUuid}")
	public ApiResponse<TempleDetailResponse> updateTemple(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid,
		@Valid @RequestBody UpdateTempleRequest request) {
		return ApiResponse.success(templeCommandService.updateTemple(templeUuid, request, operator.accountId()));
	}

	@PatchMapping("/{templeUuid}/status")
	public ApiResponse<TempleDetailResponse> changeTempleStatus(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid,
		@Valid @RequestBody ChangeTempleStatusRequest request) {
		return ApiResponse.success(templeCommandService.changeTempleStatus(templeUuid, request, operator.accountId()));
	}

	@DeleteMapping("/{templeUuid}")
	public ResponseEntity<Void> deleteTemple(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid) {
		templeCommandService.deleteTemple(templeUuid, operator.accountId());
		return ResponseEntity.noContent().build();
	}
}
