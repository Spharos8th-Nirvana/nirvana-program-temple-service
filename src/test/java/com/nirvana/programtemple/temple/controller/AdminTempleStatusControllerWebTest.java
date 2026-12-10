package com.nirvana.programtemple.temple.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.nirvana.internalauth.AccountType;
import com.nirvana.programtemple.common.auth.InternalAuthTestSupport;
import com.nirvana.programtemple.common.exception.GlobalExceptionHandler;
import com.nirvana.programtemple.temple.service.TempleCommandService;
import com.nirvana.programtemple.temple.service.TempleQueryService;

class AdminTempleStatusControllerWebTest {

	private final TempleCommandService commandService = mock(TempleCommandService.class);
	private final UUID templeUuid = UUID.randomUUID();
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new AdminTempleController(mock(TempleQueryService.class), commandService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void changeStatus_asAdmin_passesAdminAccountId() throws Exception {
		UUID adminUuid = UUID.randomUUID();

		mockMvc.perform(patch("/api/v1/admin/temples/" + templeUuid + "/status")
				.with(InternalAuthTestSupport.loginAs(adminUuid, AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"INACTIVE\",\"reason\":\"운영 정책 위반\"}"))
			.andExpect(status().isOk());
		verify(commandService).changeTempleStatusByAdmin(eq(templeUuid), any(), eq(adminUuid));
	}

	@Test
	void changeStatus_withoutReason_returns400() throws Exception {
		mockMvc.perform(patch("/api/v1/admin/temples/" + templeUuid + "/status")
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"INACTIVE\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.details[0].field").value("reason"));
		verifyNoInteractions(commandService);
	}

	@Test
	void changeStatus_asOperator_returns403() throws Exception {
		mockMvc.perform(patch("/api/v1/admin/temples/" + templeUuid + "/status")
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"INACTIVE\",\"reason\":\"사유\"}"))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
		verifyNoInteractions(commandService);
	}
}
