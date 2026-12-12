package com.nirvana.programtemple.passport.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.passport.dto.response.PassportResponse;
import com.nirvana.programtemple.passport.dto.response.StampResponse;
import com.nirvana.programtemple.passport.service.PassportQueryService;

import lombok.RequiredArgsConstructor;

// 일반 사용자: 내 패스포트와 받은 스탬프 조회 (#27)
@RequireAccountType(AccountType.USER)
@RestController
@RequestMapping("/api/v1/passports/me")
@RequiredArgsConstructor
public class UserPassportController implements UserPassportApi {

	private final PassportQueryService passportQueryService;

	@GetMapping
	public ApiResponse<PassportResponse> getMyPassport(@LoginAccount CurrentAccount user) {
		return ApiResponse.success(passportQueryService.getMyPassport(user.accountId()));
	}

	@GetMapping("/stamps")
	public ApiResponse<List<StampResponse>> listMyStamps(@LoginAccount CurrentAccount user) {
		return ApiResponse.success(passportQueryService.listMyStamps(user.accountId()));
	}

	@GetMapping("/stamps/{stampUuid}")
	public ApiResponse<StampResponse> getMyStamp(@LoginAccount CurrentAccount user, @PathVariable UUID stampUuid) {
		return ApiResponse.success(passportQueryService.getMyStamp(user.accountId(), stampUuid));
	}
}
