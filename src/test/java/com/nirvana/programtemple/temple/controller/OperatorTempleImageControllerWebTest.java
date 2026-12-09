package com.nirvana.programtemple.temple.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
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
import com.nirvana.programtemple.temple.dto.response.TempleImageResponse;
import com.nirvana.programtemple.temple.entity.TempleMediaUsage;
import com.nirvana.programtemple.temple.service.TempleImageCommandService;

class OperatorTempleImageControllerWebTest {

	private final UUID templeUuid = UUID.randomUUID();
	private final UUID mediaUuid = UUID.randomUUID();
	private final TempleImageCommandService commandService = mock(TempleImageCommandService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new OperatorTempleImageController(commandService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void replaceImages_withoutOperatorHeader_returns401() throws Exception {
		mockMvc.perform(put(path()).contentType(MediaType.APPLICATION_JSON).content("{\"images\":[]}"))
			.andExpect(status().isUnauthorized());

		verifyNoInteractions(commandService);
	}

	@Test
	void replaceImages_withValidRequest_returnsImages() throws Exception {
		UUID operatorUuid = UUID.randomUUID();
		given(commandService.replaceImages(eq(templeUuid), any(), eq(operatorUuid))).willReturn(List.of(
			new TempleImageResponse(mediaUuid.toString(), TempleMediaUsage.INTRODUCTION,
				"https://cdn.example.com/media/" + mediaUuid + ".jpg", 1000, true)));

		mockMvc.perform(put(path())
				.with(InternalAuthTestSupport.loginAs(operatorUuid, AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"images":[{"mediaUuid":"%s","usageType":"INTRODUCTION",
					"mediaUrl":"https://cdn.example.com/media/%s.jpg","representative":true}]}
					""".formatted(mediaUuid, mediaUuid)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].mediaUuid").value(mediaUuid.toString()))
			.andExpect(jsonPath("$.data[0].representative").value(true));

		verify(commandService).replaceImages(eq(templeUuid), any(), eq(operatorUuid));
	}

	@Test
	void replaceImages_withMissingFields_returns400() throws Exception {
		mockMvc.perform(put(path())
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"images\":[{\"representative\":true}]}"))
			.andExpect(status().isBadRequest());

		verifyNoInteractions(commandService);
	}

	@Test
	void replaceImages_withoutImagesField_returns400() throws Exception {
		mockMvc.perform(put(path())
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.OPERATOR))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
			.andExpect(status().isBadRequest());
	}

	private String path() {
		return "/api/v1/temples/" + templeUuid + "/images";
	}
}
