package com.nirvana.programtemple.temple.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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

import com.nirvana.programtemple.common.auth.CurrentOperatorArgumentResolver;
import com.nirvana.programtemple.common.auth.GatewayHeaders;
import com.nirvana.programtemple.common.exception.GlobalExceptionHandler;
import com.nirvana.programtemple.temple.service.BusinessApprovalCommandService;
import com.nirvana.programtemple.temple.service.BusinessApprovalQueryService;

class BusinessApprovalControllerWebTest {

	private static final String OPERATOR_PATH = "/api/v1/temples/approval-requests";
	private static final String ADMIN_PATH = "/api/v1/admin/temples/approval-requests";

	private final BusinessApprovalCommandService commandService = mock(BusinessApprovalCommandService.class);
	private final BusinessApprovalQueryService queryService = mock(BusinessApprovalQueryService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new OperatorBusinessApprovalController(commandService, queryService),
				new AdminBusinessApprovalController(commandService, queryService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.setCustomArgumentResolvers(new CurrentOperatorArgumentResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void submit_withValidRequest_returns201() throws Exception {
		UUID operatorUuid = UUID.randomUUID();

		mockMvc.perform(post(OPERATOR_PATH)
				.header(GatewayHeaders.USER_ID, operatorUuid)
				.contentType(MediaType.APPLICATION_JSON)
				.content(submitBody("1234567890")))
			.andExpect(status().isCreated());
		verify(commandService).submit(any(), eq(operatorUuid));
	}

	@Test
	void submit_withHyphenatedNumber_returns400() throws Exception {
		mockMvc.perform(post(OPERATOR_PATH)
				.header(GatewayHeaders.USER_ID, UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.content(submitBody("123-45-67890")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.details[0].field").value("registrationNumber"))
			.andExpect(jsonPath("$.error.details[0].reason").value("하이픈 없이 숫자 10자리로 입력해주세요."));
	}

	@Test
	void reject_withoutReason_returns400() throws Exception {
		mockMvc.perform(post(ADMIN_PATH + "/" + UUID.randomUUID() + "/reject")
				.header(GatewayHeaders.USER_ID, UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.details[0].field").value("rejectReason"));
	}

	private static String submitBody(String registrationNumber) {
		return """
			{"registrationType":"BUSINESS","registrationNumber":"%s","businessName":"테스트 사찰",
			 "representativeName":"홍길동","openingDate":"2020-01-01"}
			""".formatted(registrationNumber);
	}
}
