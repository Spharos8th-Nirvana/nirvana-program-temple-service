package com.nirvana.programtemple.temple.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.nirvana.internalauth.AccountType;
import com.nirvana.programtemple.common.auth.InternalAuthTestSupport;
import com.nirvana.programtemple.common.exception.GlobalExceptionHandler;
import com.nirvana.programtemple.temple.dto.response.CancellationPolicyResponse;
import com.nirvana.programtemple.temple.dto.response.CancellationPolicyRuleResponse;
import com.nirvana.programtemple.temple.service.CancellationPolicyCommandService;
import com.nirvana.programtemple.temple.service.CancellationPolicyQueryService;

class OperatorCancellationPolicyControllerWebTest {

	private final UUID templeUuid = UUID.randomUUID();
	private final CancellationPolicyCommandService commandService = mock(CancellationPolicyCommandService.class);
	private final CancellationPolicyQueryService queryService = mock(CancellationPolicyQueryService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new OperatorCancellationPolicyController(commandService, queryService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void replacePolicy_withoutOperatorHeader_returns401() throws Exception {
		mockMvc.perform(put(path()).contentType(MediaType.APPLICATION_JSON).content(body(3, 50)))
			.andExpect(status().isUnauthorized());

		verifyNoInteractions(commandService);
	}

	@Test
	void replacePolicy_withValidRequest_returnsPolicy() throws Exception {
		UUID operatorUuid = UUID.randomUUID();
		given(commandService.replacePolicy(eq(templeUuid), any(), eq(operatorUuid))).willReturn(response());

		mockMvc.perform(put(path())
				.with(InternalAuthTestSupport.loginAs(operatorUuid, AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content(body(3, 50)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.versionNo").value(1))
			.andExpect(jsonPath("$.data.rules[0].refundRate").value(50));

		verify(commandService).replacePolicy(eq(templeUuid), any(), eq(operatorUuid));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{}",
		"{\"rules\":[]}",
		"{\"rules\":[{\"deadlineDaysBefore\":-1,\"refundRate\":50}]}",
		"{\"rules\":[{\"deadlineDaysBefore\":3,\"refundRate\":101}]}",
		"{\"rules\":[{\"deadlineDaysBefore\":3,\"refundRate\":-1}]}",
		"{\"rules\":[{\"refundRate\":50}]}"
	})
	void replacePolicy_withInvalidBody_returns400(String json) throws Exception {
		mockMvc.perform(put(path())
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content(json))
			.andExpect(status().isBadRequest());

		verifyNoInteractions(commandService);
	}

	@Test
	void getPolicy_returnsActivePolicy() throws Exception {
		UUID operatorUuid = UUID.randomUUID();
		given(queryService.getActivePolicy(templeUuid, operatorUuid)).willReturn(response());

		mockMvc.perform(get(path()).with(InternalAuthTestSupport.loginAs(operatorUuid, AccountType.OPERATOR)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.rules[0].deadlineDaysBefore").value(3));
	}

	private String body(int days, int rate) {
		return "{\"rules\":[{\"deadlineDaysBefore\":%d,\"refundRate\":%d}]}".formatted(days, rate);
	}

	private CancellationPolicyResponse response() {
		return new CancellationPolicyResponse(UUID.randomUUID().toString(), 1, LocalDateTime.now(),
			List.of(new CancellationPolicyRuleResponse(3, 50)));
	}

	private String path() {
		return "/api/v1/temples/" + templeUuid + "/cancellation-policy";
	}
}
