package com.nirvana.programtemple.common.authorization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.nirvana.programtemple.common.client.InternalServiceAddress;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

class MemberOperatorPermissionCheckerTest {

	private static final String CHECK_URL = "http://member/internal/operator-authorizations/check";

	private final UUID operatorUuid = UUID.randomUUID();
	private final UUID templeUuid = UUID.randomUUID();
	private MockRestServiceServer server;
	private MemberOperatorPermissionChecker checker;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		checker = new MemberOperatorPermissionChecker(builder.build(),
			new InternalServiceAddress("member-service", "http://member", mock(LoadBalancerClient.class)));
	}

	@Test
	void check_sendsOperatorTempleAndActionCode() {
		server.expect(requestTo(CHECK_URL))
			.andExpect(method(HttpMethod.POST))
			.andExpect(jsonPath("$.operatorUuid").value(operatorUuid.toString()))
			.andExpect(jsonPath("$.templeUuid").value(templeUuid.toString()))
			.andExpect(jsonPath("$.action").value("programCreate"))
			.andRespond(withSuccess("{\"success\":true,\"data\":{\"allowed\":true,\"role\":\"OWNER\",\"reason\":null}}",
				MediaType.APPLICATION_JSON));

		assertThatCode(() -> checker.check(operatorUuid, templeUuid, OperatorAction.PROGRAM_CREATE))
			.doesNotThrowAnyException();
		server.verify();
	}

	@Test
	void check_whenDenied_throwsForbidden() {
		server.expect(requestTo(CHECK_URL)).andRespond(withSuccess(
			"{\"success\":true,\"data\":{\"allowed\":false,\"role\":\"STAFF\",\"reason\":\"PERMISSION_DENIED\"}}",
			MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> checker.check(operatorUuid, templeUuid, OperatorAction.PROGRAM_UPDATE))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.FORBIDDEN));
	}

	@Test
	void check_whenMemberFails_deniesWithServerError() {
		server.expect(requestTo(CHECK_URL)).andRespond(withServerError());

		assertThatThrownBy(() -> checker.check(operatorUuid, templeUuid, OperatorAction.PROGRAM_UPDATE))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_SERVER_ERROR));
	}

	@Test
	void check_whenBodyEmpty_deniesWithServerError() {
		server.expect(requestTo(CHECK_URL)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> checker.check(operatorUuid, templeUuid, OperatorAction.PROGRAM_UPDATE))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_SERVER_ERROR));
	}
}
