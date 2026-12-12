package com.nirvana.programtemple.temple.controller;

import static org.assertj.core.api.Assertions.assertThat;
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

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.InternalAuthFilter;
import com.nirvana.programtemple.common.auth.InternalAuthTestSupport;
import com.nirvana.programtemple.common.exception.GlobalExceptionHandler;
import com.nirvana.programtemple.common.request.CursorQuery;
import com.nirvana.programtemple.common.response.CursorResponse;
import com.nirvana.programtemple.temple.dto.request.TempleSearchRequest;
import com.nirvana.programtemple.temple.service.TempleCommandService;
import com.nirvana.programtemple.temple.service.TempleQueryService;

class TempleControllerWebTest {

	private static final String TEMPLES = "/api/v1/temples";
	private static final String VALID_BODY = """
		{"name":"테스트 사찰","region":"11","postalCode":"00000","address":"테스트 주소",
		 "contactNumber":"000-0000-0000"}
		""";

	private final TempleCommandService commandService = mock(TempleCommandService.class);
	private final TempleQueryService queryService = mock(TempleQueryService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new UserTempleController(queryService), new OperatorTempleController(commandService,
				queryService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void createTemple_withoutOperatorHeader_returns401() throws Exception {
		mockMvc.perform(post(TEMPLES).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
	}

	@Test
	void createTemple_withValidRequest_returns201() throws Exception {
		UUID operatorUuid = UUID.randomUUID();

		mockMvc.perform(post(TEMPLES)
				.with(InternalAuthTestSupport.loginAs(operatorUuid, AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_BODY))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.success").value(true));
		verify(commandService).createTemple(any(), eq(operatorUuid));
	}

	@Test
	void createTemple_withIdentityButNoInternalToken_returns401() throws Exception {
		mockMvc.perform(post(TEMPLES)
				.with(InternalAuthTestSupport.identityWithoutSecret(UUID.randomUUID(), AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_BODY))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.error.code").value("INVALID_INTERNAL_TOKEN"));
		verifyNoInteractions(commandService);
	}

	@Test
	void createTemple_withWrongInternalToken_returns401() throws Exception {
		mockMvc.perform(post(TEMPLES)
				.header(InternalAuthFilter.INTERNAL_TOKEN, "gateway-secret-from-another-environment-00")
				.header(InternalAuthFilter.USER_ID, UUID.randomUUID())
				.header(InternalAuthFilter.ACCOUNT_TYPE, AccountType.OPERATOR.name())
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_BODY))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.error.code").value("INVALID_INTERNAL_TOKEN"));
		verifyNoInteractions(commandService);
	}

	@Test
	void createTemple_withMalformedUserId_returns401() throws Exception {
		mockMvc.perform(post(TEMPLES)
				.header(InternalAuthFilter.INTERNAL_TOKEN, InternalAuthTestSupport.SECRET)
				.header(InternalAuthFilter.USER_ID, "operator-1024")
				.header(InternalAuthFilter.ACCOUNT_TYPE, AccountType.OPERATOR.name())
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_BODY))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.error.code").value("INVALID_INTERNAL_TOKEN"));
		verifyNoInteractions(commandService);
	}

	@Test
	void createTemple_asUser_returns403() throws Exception {
		mockMvc.perform(post(TEMPLES)
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.USER))
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_BODY))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
		verifyNoInteractions(commandService);
	}

	// 운영자 API 는 OPERATOR 만 허용한다. 관리자는 관리자 API 로 관리한다
	@Test
	void createTemple_asAdmin_returns403() throws Exception {
		mockMvc.perform(post(TEMPLES)
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_BODY))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
		verifyNoInteractions(commandService);
	}

	@Test
	void listTemples_asLoggedInUser_returns200() throws Exception {
		given(queryService.listPublicTemples(any(), any())).willReturn(CursorResponse.last(List.of()));

		mockMvc.perform(get(TEMPLES).with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.USER)))
			.andExpect(status().isOk());
	}

	// #144: cursor·size 를 받고 응답에 nextCursor·hasNext 를 준다
	@Test
	void listTemples_bindsQueryParameters() throws Exception {
		given(queryService.listPublicTemples(any(), any())).willReturn(CursorResponse.next(List.of(), "next"));

		mockMvc.perform(get(TEMPLES).param("region", "11").param("cursor", "abc").param("size", "5"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.nextCursor").value("next"))
			.andExpect(jsonPath("$.data.hasNext").value(true));

		ArgumentCaptor<TempleSearchRequest> condition = ArgumentCaptor.forClass(TempleSearchRequest.class);
		ArgumentCaptor<CursorQuery> cursorQuery = ArgumentCaptor.forClass(CursorQuery.class);
		verify(queryService).listPublicTemples(condition.capture(), cursorQuery.capture());
		assertThat(condition.getValue().region()).isEqualTo("11");
		assertThat(cursorQuery.getValue()).isEqualTo(new CursorQuery("abc", 5));
	}

	@Test
	void listTemples_rejectsTooLargePageSize() throws Exception {
		mockMvc.perform(get(TEMPLES).param("size", String.valueOf(CursorQuery.MAX_SIZE + 1)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
	}

	@Test
	void getTemple_withMalformedUuid_returns400() throws Exception {
		mockMvc.perform(get(TEMPLES + "/not-a-uuid"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
	}

	// /me 는 공개 상세 /{templeUuid} 가 아니라 운영자 내 사찰로 간다 (#42)
	@Test
	void getMyTemple_asOperator_usesOperatorLookup() throws Exception {
		UUID operatorUuid = UUID.randomUUID();

		mockMvc.perform(get(TEMPLES + "/me")
				.with(InternalAuthTestSupport.loginAs(operatorUuid, AccountType.OPERATOR)))
			.andExpect(status().isOk());
		verify(queryService).getMyTemple(operatorUuid);
	}

	@Test
	void getMyTemple_asUser_returns403() throws Exception {
		mockMvc.perform(get(TEMPLES + "/me")
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.USER)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
		verifyNoInteractions(queryService);
	}
}
