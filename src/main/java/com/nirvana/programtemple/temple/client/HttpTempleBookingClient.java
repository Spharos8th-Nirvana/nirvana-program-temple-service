package com.nirvana.programtemple.temple.client;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nirvana.programtemple.common.client.InternalServiceAddress;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

import lombok.extern.slf4j.Slf4j;

// 예약 서비스 내부 API(POST /internal/v1/bookings/usage-checks)로 사찰의 진행 중 예약을 확인한다 (#124, TEM-S-005)
// 서비스 간 호출이라 인증 헤더를 붙이지 않는다 (결정 34). 주소가 비어 있으면 Eureka 에서 booking-payment-service 를 찾는다 (#125)
// 진행 중 = 결제 대기·확정
// nirvana.booking.usage-check-enabled=true 일 때만 켜지고, 켜면 임시 구현(StubTempleBookingClient)보다 우선한다
// [임의] 예약 서비스에 닿지 못하면 확인할 수 없으므로 "예약 없음"으로 보지 않고 500 으로 답한다 (fail closed)
@Slf4j
@Primary
@Component
@ConditionalOnProperty(name = "nirvana.booking.usage-check-enabled", havingValue = "true")
public class HttpTempleBookingClient implements TempleBookingClient {

	private static final String BOOKING_SERVICE_ID = "booking-payment-service";
	private static final String USAGE_CHECK_PATH = "/internal/v1/bookings/usage-checks";
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
	private static final Duration READ_TIMEOUT = Duration.ofSeconds(3);

	private final RestClient restClient;
	private final InternalServiceAddress address;

	@Autowired
	public HttpTempleBookingClient(@Value("${nirvana.booking.base-url:}") String baseUrl,
		LoadBalancerClient loadBalancer) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
		requestFactory.setReadTimeout(READ_TIMEOUT);
		this.restClient = RestClient.builder().requestFactory(requestFactory).build();
		this.address = new InternalServiceAddress(BOOKING_SERVICE_ID, baseUrl, loadBalancer);
	}

	// 테스트에서 RestClient·주소를 바꿔 끼우기 위한 생성자
	HttpTempleBookingClient(RestClient restClient, InternalServiceAddress address) {
		this.restClient = restClient;
		this.address = address;
	}

	// 사찰에 결제 대기·확정 예약이 있는지
	@Override
	public boolean hasActiveBookings(UUID templeUuid) {
		UsageEnvelope envelope = call(templeUuid);
		if (envelope == null || envelope.data() == null || envelope.data().hasOngoingBookings() == null) {
			log.warn("예약 사용 여부 응답이 비어 있습니다. templeUuid={}", templeUuid);
			throw new BusinessException(CommonErrorCode.INTERNAL_SERVER_ERROR);
		}
		return envelope.data().hasOngoingBookings();
	}

	private UsageEnvelope call(UUID templeUuid) {
		try {
			return restClient.post()
				.uri(address.resolve() + USAGE_CHECK_PATH)
				.body(Map.of("templeUuid", templeUuid))
				.retrieve()
				.body(UsageEnvelope.class);
		} catch (RestClientException e) {
			log.warn("예약 사용 여부 조회에 실패했습니다. templeUuid={}, cause={}", templeUuid, e.getMessage());
			throw new BusinessException(CommonErrorCode.INTERNAL_SERVER_ERROR);
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record UsageEnvelope(UsageResult data) {
	}

	// 사찰 확인에는 진행 중 여부만 쓴다. 값이 빠진 응답을 false 로 읽지 않도록 Boolean 으로 받는다
	@JsonIgnoreProperties(ignoreUnknown = true)
	private record UsageResult(Boolean hasOngoingBookings) {
	}
}
