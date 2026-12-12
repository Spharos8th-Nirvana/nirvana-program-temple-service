package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.program.dto.response.InternalProgramResponse;
import com.nirvana.programtemple.program.dto.response.InternalProgramUsageResponse;
import com.nirvana.programtemple.program.dto.response.InternalScheduleResponse;
import com.nirvana.programtemple.program.service.ProgramInternalService;

import lombok.RequiredArgsConstructor;

// 서비스 간 호출용 (사찰·예약 등). 게이트웨이가 /internal 을 라우팅하지 않아 외부에서 닿지 않는다.
// 인증하지 않으므로(결정 34) 정책 애너테이션(@PublicAccess·@RequireAccountType)을 붙이지 않는다
@RestController
@RequestMapping("/internal/v1")
@RequiredArgsConstructor
public class InternalProgramController implements InternalProgramApi {

	private final ProgramInternalService internalService;

	// 사찰: 판매 중인 프로그램이 있는지
	@GetMapping("/temples/{templeUuid}/programs/on-sale-exists")
	public ApiResponse<InternalProgramUsageResponse> hasOnSalePrograms(@PathVariable UUID templeUuid) {
		return ApiResponse.success(new InternalProgramUsageResponse(internalService.hasOnSalePrograms(templeUuid)));
	}

	// 예약: 프로그램 정보
	@GetMapping("/programs/{programUuid}")
	public ApiResponse<InternalProgramResponse> getProgram(@PathVariable UUID programUuid) {
		return ApiResponse.success(internalService.getProgram(programUuid));
	}

	// 예약: 회차 정보와 판매 가능 여부
	@GetMapping("/program-schedules/{scheduleUuid}")
	public ApiResponse<InternalScheduleResponse> getSchedule(@PathVariable UUID scheduleUuid) {
		return ApiResponse.success(internalService.getSchedule(scheduleUuid));
	}
}
