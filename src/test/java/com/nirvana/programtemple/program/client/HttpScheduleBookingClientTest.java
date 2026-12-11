package com.nirvana.programtemple.program.client;

import static org.assertj.core.api.Assertions.assertThat;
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

class HttpScheduleBookingClientTest {

	private static final String URL = "http://booking/internal/v1/bookings/usage-checks";

	private final UUID uuid = UUID.randomUUID();
	private MockRestServiceServer server;
	private HttpScheduleBookingClient client;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		client = new HttpScheduleBookingClient(builder.build(),
			new InternalServiceAddress("booking-payment-service", "http://booking", mock(LoadBalancerClient.class)));
	}

	@Test
	void 회차_진행_중_예약_여부는_scheduleUuid_하나만_보내_확인한다() {
		expectUsage("scheduleUuid", "{\"hasOngoingBookings\":true,\"hasBookingHistory\":true,\"ongoingBookingCount\":2}");

		assertThat(client.hasBookings(uuid)).isTrue();
		server.verify();
	}

	@Test
	void 프로그램_진행_중_예약_여부는_programUuid_하나만_보내_확인한다() {
		expectUsage("programUuid", "{\"hasOngoingBookings\":false,\"hasBookingHistory\":true,\"ongoingBookingCount\":0}");

		assertThat(client.hasOngoingBookings(uuid)).isFalse();
		server.verify();
	}

	@Test
	void 취소만_있는_회차는_진행_중은_없고_이력은_있다() {
		String body = "{\"hasOngoingBookings\":false,\"hasBookingHistory\":true,\"ongoingBookingCount\":0}";
		expectUsage("scheduleUuid", body);
		expectUsage("scheduleUuid", body);

		assertThat(client.hasBookings(uuid)).isFalse();
		assertThat(client.hasBookingHistory(uuid)).isTrue();
		server.verify();
	}

	@Test
	void 프로그램_예약_이력을_확인한다() {
		expectUsage("programUuid", "{\"hasOngoingBookings\":false,\"hasBookingHistory\":false,\"ongoingBookingCount\":0}");

		assertThat(client.hasProgramBookingHistory(uuid)).isFalse();
		server.verify();
	}

	@Test
	void 예약_서비스_오류는_예약_없음으로_보지_않고_500으로_막는다() {
		server.expect(requestTo(URL)).andRespond(withServerError());

		assertThatThrownBy(() -> client.hasBookings(uuid))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_SERVER_ERROR));
	}

	@Test
	void 응답이_비어_있으면_500으로_막는다() {
		server.expect(requestTo(URL)).andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.hasOngoingBookings(uuid))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_SERVER_ERROR));
	}

	private void expectUsage(String field, String dataJson) {
		server.expect(requestTo(URL))
			.andExpect(method(HttpMethod.POST))
			.andExpect(jsonPath("$." + field).value(uuid.toString()))
			.andExpect(jsonPath("$.length()").value(1))
			.andRespond(withSuccess("{\"success\":true,\"data\":" + dataJson + "}", MediaType.APPLICATION_JSON));
	}
}
