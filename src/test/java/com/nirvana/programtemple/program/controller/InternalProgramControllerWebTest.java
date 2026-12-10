package com.nirvana.programtemple.program.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.nirvana.internalauth.AccountType;
import com.nirvana.programtemple.common.auth.InternalAuthTestSupport;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.GlobalExceptionHandler;
import com.nirvana.programtemple.program.dto.response.InternalProgramResponse;
import com.nirvana.programtemple.program.dto.response.InternalScheduleResponse;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;
import com.nirvana.programtemple.program.entity.ProgramStatus;
import com.nirvana.programtemple.program.entity.ScheduleCloseType;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.service.ProgramInternalService;

class InternalProgramControllerWebTest {

	private final ProgramInternalService internalService = mock(ProgramInternalService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders
			.standaloneSetup(new InternalProgramController(internalService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.build();
	}

	@Test
	void hasOnSalePrograms_withoutHeaders_returns200() throws Exception {
		UUID templeUuid = UUID.randomUUID();
		given(internalService.hasOnSalePrograms(templeUuid)).willReturn(true);

		mockMvc.perform(get("/internal/v1/temples/{uuid}/programs/on-sale-exists", templeUuid))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.hasOnSalePrograms").value(true));
	}

	@Test
	void getProgram_withoutHeaders_returns200() throws Exception {
		UUID programUuid = UUID.randomUUID();
		given(internalService.getProgram(programUuid)).willReturn(new InternalProgramResponse(
			programUuid.toString(), UUID.randomUUID().toString(), "템플스테이", ProgramCategory.TEMPLE_STAY, 50000,
			30000, 1, ProgramStatus.ACTIVE, false, LocalDate.of(2026, 12, 1), null));

		mockMvc.perform(get("/internal/v1/programs/{uuid}", programUuid))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.programUuid").value(programUuid.toString()))
			.andExpect(jsonPath("$.data.adultPrice").value(50000))
			.andExpect(jsonPath("$.data.adminSuspended").value(false));
	}

	@Test
	void getProgram_notFound_returns404() throws Exception {
		UUID programUuid = UUID.randomUUID();
		given(internalService.getProgram(programUuid))
			.willThrow(new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND));

		mockMvc.perform(get("/internal/v1/programs/{uuid}", programUuid))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void getSchedule_closed_returnsCloseType() throws Exception {
		UUID scheduleUuid = UUID.randomUUID();
		given(internalService.getSchedule(scheduleUuid)).willReturn(new InternalScheduleResponse(
			scheduleUuid.toString(), UUID.randomUUID().toString(), UUID.randomUUID().toString(),
			LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21), LocalTime.of(14, 0), LocalTime.of(10, 0), 20,
			ProgramScheduleStatus.ACTIVE, false, ScheduleCloseType.ADMIN_SUSPENDED));

		mockMvc.perform(get("/internal/v1/program-schedules/{uuid}", scheduleUuid))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.capacity").value(20))
			.andExpect(jsonPath("$.data.bookable").value(false))
			.andExpect(jsonPath("$.data.closeType").value("ADMIN_SUSPENDED"));
	}

	@Test
	void getProgram_withIdentityHeaderOnly_returns401() throws Exception {
		mockMvc.perform(get("/internal/v1/programs/{uuid}", UUID.randomUUID())
				.with(InternalAuthTestSupport.identityWithoutSecret(UUID.randomUUID(), AccountType.USER)))
			.andExpect(status().isUnauthorized());
	}
}
