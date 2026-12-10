package com.nirvana.programtemple.temple.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.nirvana.programtemple.temple.dto.response.OperatorReviewIntakeResponse;
import com.nirvana.programtemple.temple.service.BusinessApprovalCommandService;
import com.nirvana.programtemple.temple.service.BusinessApprovalQueryService;

class BusinessApprovalControllerWebTest {

	private static final String OPERATOR_PATH = "/api/v1/temples/approval-requests";
	private static final String INTERNAL_PATH = "/internal/v1/operator-reviews";
	private static final String ADMIN_PATH = "/api/v1/admin/temples/approval-requests";

	private final BusinessApprovalCommandService commandService = mock(BusinessApprovalCommandService.class);
	private final BusinessApprovalQueryService queryService = mock(BusinessApprovalQueryService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new OperatorBusinessApprovalController(queryService),
				new AdminBusinessApprovalController(commandService, queryService),
				new InternalOperatorReviewController(commandService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void receive_withValidRequest_returnsApprovalRequestUuid() throws Exception {
		UUID approvalRequestUuid = UUID.randomUUID();
		given(commandService.receive(any())).willReturn(new OperatorReviewIntakeResponse(approvalRequestUuid));

		mockMvc.perform(post(INTERNAL_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.content(intakeBody("1234567890")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.approvalRequestUuid").value(approvalRequestUuid.toString()));
	}

	@Test
	void receive_withHyphenatedNumber_returns400() throws Exception {
		mockMvc.perform(post(INTERNAL_PATH)
				.contentType(MediaType.APPLICATION_JSON)
				.content(intakeBody("123-45-67890")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.details[0].field").value("registrationNumber"))
			.andExpect(jsonPath("$.error.details[0].reason").value("하이픈 없이 숫자 10자리로 입력해주세요."));
		verifyNoInteractions(commandService);
	}

	@Test
	void reject_withoutReason_returns400() throws Exception {
		mockMvc.perform(post(ADMIN_PATH + "/" + UUID.randomUUID() + "/reject")
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.details[0].field").value("rejectReason"));
	}

	@Test
	void approve_asAdmin_passesAdminAccountId() throws Exception {
		UUID approvalRequestUuid = UUID.randomUUID();
		UUID adminUuid = UUID.randomUUID();

		mockMvc.perform(post(ADMIN_PATH + "/" + approvalRequestUuid + "/approve")
				.with(InternalAuthTestSupport.loginAs(adminUuid, AccountType.ADMIN)))
			.andExpect(status().isOk());
		verify(commandService).approve(approvalRequestUuid, adminUuid);
	}

	@Test
	void approve_asOperator_returns403() throws Exception {
		mockMvc.perform(post(ADMIN_PATH + "/" + UUID.randomUUID() + "/approve")
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.OPERATOR)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
		verifyNoInteractions(commandService);
	}

	@Test
	void approve_withoutLogin_returns401() throws Exception {
		mockMvc.perform(post(ADMIN_PATH + "/" + UUID.randomUUID() + "/approve"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
		verifyNoInteractions(commandService);
	}

	@Test
	void getMyLatest_asUser_returns403() throws Exception {
		mockMvc.perform(get(OPERATOR_PATH + "/me")
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.USER)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
		verifyNoInteractions(queryService);
	}

	private static String intakeBody(String registrationNumber) {
		return """
			{"operatorUuid":"%s","registrationType":"BUSINESS","registrationNumber":"%s","businessName":"테스트 사찰",
			 "representativeName":"홍길동","openingDate":"2020-01-01"}
			""".formatted(UUID.randomUUID(), registrationNumber);
	}
}
