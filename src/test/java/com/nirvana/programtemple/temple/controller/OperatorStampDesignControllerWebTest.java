package com.nirvana.programtemple.temple.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.nirvana.internalauth.AccountType;
import com.nirvana.programtemple.common.auth.InternalAuthTestSupport;
import com.nirvana.programtemple.common.exception.GlobalExceptionHandler;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.entity.StampDesignStatus;
import com.nirvana.programtemple.temple.service.StampDesignCommandService;
import com.nirvana.programtemple.temple.service.StampDesignQueryService;

// 도장 API 는 운영자 계정만 부를 수 있다. 계정 유형은 필터가, OWNER 여부는 서비스가 확인한다
class OperatorStampDesignControllerWebTest {

	private static final String BODY = "{\"mediaUuid\":\"%s\",\"name\":\"연꽃 도장\"}";

	private final UUID templeUuid = UUID.randomUUID();
	private final UUID stampDesignUuid = UUID.randomUUID();
	private final StampDesignCommandService commandService = mock(StampDesignCommandService.class);
	private final StampDesignQueryService queryService = mock(StampDesignQueryService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new OperatorStampDesignController(commandService, queryService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void everyEndpoint_withoutLogin_returns401() throws Exception {
		for (MockHttpServletRequestBuilder request : allRequests()) {
			mockMvc.perform(request).andExpect(status().isUnauthorized());
		}

		verifyNoInteractions(commandService, queryService);
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"USER", "ADMIN"})
	void everyEndpoint_withNonOperatorAccount_returns403(AccountType accountType) throws Exception {
		for (MockHttpServletRequestBuilder request : allRequests()) {
			mockMvc.perform(request.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), accountType)))
				.andExpect(status().isForbidden());
		}

		verifyNoInteractions(commandService, queryService);
	}

	@Test
	void everyEndpoint_withIdentityButNoSecret_returns401() throws Exception {
		for (MockHttpServletRequestBuilder request : allRequests()) {
			mockMvc.perform(request.with(
					InternalAuthTestSupport.identityWithoutSecret(UUID.randomUUID(), AccountType.OPERATOR)))
				.andExpect(status().isUnauthorized());
		}

		verifyNoInteractions(commandService, queryService);
	}

	@Test
	void saveDraft_withOperator_returns201() throws Exception {
		UUID operatorUuid = UUID.randomUUID();
		given(commandService.saveDraft(eq(templeUuid), any(), eq(operatorUuid))).willReturn(response());

		mockMvc.perform(post(path())
				.with(InternalAuthTestSupport.loginAs(operatorUuid, AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content(BODY.formatted(UUID.randomUUID())))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.status").value("DRAFT"));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{}",
		"{\"name\":\"연꽃 도장\"}",
		"{\"mediaUuid\":\"not-a-uuid\",\"name\":\"연꽃 도장\"}",
		"{\"mediaUuid\":\"11111111-1111-1111-1111-111111111111\",\"name\":\" \"}"
	})
	void saveDraft_withInvalidBody_returns400(String json) throws Exception {
		mockMvc.perform(post(path())
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content(json))
			.andExpect(status().isBadRequest());

		verifyNoInteractions(commandService);
	}

	@Test
	void activate_withOperator_returnsActiveDesign() throws Exception {
		UUID operatorUuid = UUID.randomUUID();
		given(commandService.activate(templeUuid, stampDesignUuid, operatorUuid))
			.willReturn(response(StampDesignStatus.ACTIVE));

		mockMvc.perform(post(path() + "/" + stampDesignUuid + "/activation")
				.with(InternalAuthTestSupport.loginAs(operatorUuid, AccountType.OPERATOR)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.status").value("ACTIVE"));
	}

	@Test
	void listDesigns_withOperator_returnsVersions() throws Exception {
		UUID operatorUuid = UUID.randomUUID();
		given(queryService.listDesigns(templeUuid, operatorUuid)).willReturn(List.of(response()));

		mockMvc.perform(get(path()).with(InternalAuthTestSupport.loginAs(operatorUuid, AccountType.OPERATOR)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].versionNo").value(1));
	}

	private List<MockHttpServletRequestBuilder> allRequests() {
		String json = BODY.formatted(UUID.randomUUID());
		return List.of(
			post(path()).contentType(MediaType.APPLICATION_JSON).content(json),
			put(path() + "/" + stampDesignUuid).contentType(MediaType.APPLICATION_JSON).content(json),
			post(path() + "/" + stampDesignUuid + "/activation"),
			get(path()));
	}

	private StampDesignResponse response() {
		return response(StampDesignStatus.DRAFT);
	}

	private StampDesignResponse response(StampDesignStatus status) {
		return new StampDesignResponse(stampDesignUuid.toString(), templeUuid.toString(), 1, status,
			UUID.randomUUID().toString(), "연꽃 도장", null, null, Instant.now(), Instant.now());
	}

	private String path() {
		return "/api/v1/temples/" + templeUuid + "/stamp-designs";
	}
}
