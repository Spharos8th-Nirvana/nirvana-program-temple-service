package com.nirvana.programtemple.temple.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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

import com.nirvana.programtemple.common.auth.CurrentOperatorArgumentResolver;
import com.nirvana.programtemple.common.auth.GatewayHeaders;
import com.nirvana.programtemple.common.exception.GlobalExceptionHandler;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.dto.request.TempleSearchRequest;
import com.nirvana.programtemple.temple.service.TempleCommandService;
import com.nirvana.programtemple.temple.service.TempleQueryService;

class TempleControllerWebTest {

	private static final String TEMPLES = "/api/v1/temples";
	private static final String VALID_BODY = """
		{"name":"테스트 사찰","region":"11","postalCode":"00000","address":"테스트 주소",
		 "contactNumber":"000-0000-0000","businessVerificationUuid":"%s"}
		""".formatted(UUID.randomUUID());

	private final TempleCommandService commandService = mock(TempleCommandService.class);
	private final TempleQueryService queryService = mock(TempleQueryService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new UserTempleController(queryService), new OperatorTempleController(commandService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.setCustomArgumentResolvers(new CurrentOperatorArgumentResolver())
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
	void createTemple_withBothBusinessSources_returns400() throws Exception {
		String body = """
			{"name":"테스트 사찰","region":"11","postalCode":"00000","address":"테스트 주소",
			 "contactNumber":"000-0000-0000","businessVerificationUuid":"%s","businessApprovalRequestUuid":"%s"}
			""".formatted(UUID.randomUUID(), UUID.randomUUID());

		mockMvc.perform(post(TEMPLES)
				.header(GatewayHeaders.USER_ID, UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.error.details[0].field").value("singleBusinessSource"));
	}

	@Test
	void createTemple_withValidRequest_returns201() throws Exception {
		UUID operatorUuid = UUID.randomUUID();

		mockMvc.perform(post(TEMPLES)
				.header(GatewayHeaders.USER_ID, operatorUuid)
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_BODY))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.success").value(true));
		verify(commandService).createTemple(any(), eq(operatorUuid));
	}

	@Test
	void listTemples_bindsQueryParameters() throws Exception {
		given(queryService.listPublicTemples(any(), any())).willReturn(new PageResponse<>(List.of(), 2, 5, 0, 0));

		mockMvc.perform(get(TEMPLES).param("region", "11").param("page", "2").param("size", "5"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.page").value(2));

		ArgumentCaptor<TempleSearchRequest> condition = ArgumentCaptor.forClass(TempleSearchRequest.class);
		ArgumentCaptor<PageQuery> pageQuery = ArgumentCaptor.forClass(PageQuery.class);
		verify(queryService).listPublicTemples(condition.capture(), pageQuery.capture());
		assertThat(condition.getValue().region()).isEqualTo("11");
		assertThat(pageQuery.getValue()).isEqualTo(new PageQuery(2, 5));
	}

	@Test
	void listTemples_rejectsTooLargePageSize() throws Exception {
		mockMvc.perform(get(TEMPLES).param("size", String.valueOf(PageQuery.MAX_SIZE + 1)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
	}

	@Test
	void getTemple_withMalformedUuid_returns400() throws Exception {
		mockMvc.perform(get(TEMPLES + "/not-a-uuid"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
	}
}
