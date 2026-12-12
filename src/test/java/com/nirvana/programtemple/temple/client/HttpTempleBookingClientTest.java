package com.nirvana.programtemple.temple.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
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
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.nirvana.programtemple.common.client.InternalServiceAddress;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

class HttpTempleBookingClientTest {

	private static final String URL = "http://booking/internal/v1/bookings/usage-checks";

	private final UUID templeUuid = UUID.randomUUID();
	private MockRestServiceServer server;
	private HttpTempleBookingClient client;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		client = new HttpTempleBookingClient(builder.build(),
			new InternalServiceAddress("booking-payment-service", "http://booking", mock(LoadBalancerClient.class)));
	}

	@Test
	void 진행_중_예약이_있으면_true() {
		expectUsage("{\"hasOngoingBookings\":true,\"hasBookingHistory\":true,\"ongoingBookingCount\":2}");

		assertThat(client.hasActiveBookings(templeUuid)).isTrue();
		server.verify();
	}

	@Test
	void 취소된_예약만_있으면_false() {
		expectUsage("{\"hasOngoingBookings\":false,\"hasBookingHistory\":true,\"ongoingBookingCount\":0}");

		assertThat(client.hasActiveBookings(templeUuid)).isFalse();
		server.verify();
	}

	@Test
	void 예약_서비스_오류는_500으로_막는다() {
		server.expect(requestTo(URL)).andRespond(withServerError());

		assertInternalError();
	}

	@Test
	void 진행_중_여부가_빠진_응답은_500으로_막는다() {
		expectUsage("{}");

		assertInternalError();
	}

	private void assertInternalError() {
		assertThatThrownBy(() -> client.hasActiveBookings(templeUuid))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_SERVER_ERROR));
	}

	// 요청 본문은 templeUuid 하나만이어야 한다
	private void expectUsage(String data) {
		server.expect(requestTo(URL))
			.andExpect(method(HttpMethod.POST))
			.andExpect(content().json("{\"templeUuid\":\"" + templeUuid + "\"}", JsonCompareMode.STRICT))
			.andRespond(withSuccess("{\"success\":true,\"data\":" + data + "}", MediaType.APPLICATION_JSON));
	}
}
