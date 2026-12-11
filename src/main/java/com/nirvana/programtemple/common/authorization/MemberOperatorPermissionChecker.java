package com.nirvana.programtemple.common.authorization;

import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nirvana.programtemple.common.client.InternalServiceAddress;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

import lombok.extern.slf4j.Slf4j;

// Member 인가 API(POST /internal/operator-authorizations/check)로 운영자 권한을 확인한다 (#59, MEM-21·27)
// 서비스 간 호출이라 인증 헤더를 붙이지 않는다 (결정 34). 주소가 비어 있으면 Eureka 에서 member-service 를 찾는다 (#125).
// nirvana.member.authorization-enabled=true 일 때만 켜지고,
// 켜면 임시 구현(TempleOwnerPermissionChecker)보다 우선한다
// [임의] Member 에 닿지 못하면 권한을 확인할 수 없으므로 허용하지 않고 500 으로 답한다 (fail closed)
@Slf4j
@Primary
@Component
@ConditionalOnProperty(name = "nirvana.member.authorization-enabled", havingValue = "true")
public class MemberOperatorPermissionChecker implements OperatorPermissionChecker {

	private static final String MEMBER_SERVICE_ID = "member-service";
	private static final String CHECK_PATH = "/internal/operator-authorizations/check";

	private final RestClient memberRestClient;
	private final InternalServiceAddress address;

	@Autowired
	public MemberOperatorPermissionChecker(@Qualifier("memberRestClient") RestClient memberRestClient,
		@Value("${nirvana.member.base-url:}") String baseUrl, LoadBalancerClient loadBalancer) {
		this(memberRestClient, new InternalServiceAddress(MEMBER_SERVICE_ID, baseUrl, loadBalancer));
	}

	// 테스트에서 주소를 바꿔 끼우기 위한 생성자
	MemberOperatorPermissionChecker(RestClient memberRestClient, InternalServiceAddress address) {
		this.memberRestClient = memberRestClient;
		this.address = address;
	}

	@Override
	public void check(UUID operatorUuid, UUID templeUuid, OperatorAction action) {
		AuthorizationEnvelope envelope = call(operatorUuid, templeUuid, action);
		if (envelope == null || envelope.data() == null) {
			log.warn("Member 인가 응답이 비어 있습니다. action={}", action.code());
			throw new BusinessException(CommonErrorCode.INTERNAL_SERVER_ERROR);
		}
		if (!envelope.data().allowed()) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
	}

	private AuthorizationEnvelope call(UUID operatorUuid, UUID templeUuid, OperatorAction action) {
		try {
			return memberRestClient.post()
				.uri(address.resolve() + CHECK_PATH)
				.body(new CheckRequest(operatorUuid, templeUuid, action.code()))
				.retrieve()
				.body(AuthorizationEnvelope.class);
		} catch (RestClientException e) {
			log.warn("Member 인가 API 호출에 실패했습니다. action={}, cause={}", action.code(), e.getMessage());
			throw new BusinessException(CommonErrorCode.INTERNAL_SERVER_ERROR);
		}
	}

	private record CheckRequest(UUID operatorUuid, UUID templeUuid, String action) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record AuthorizationEnvelope(AuthorizationResult data) {
	}

	// reason(거부 사유)은 지금 쓰지 않는다. 거부는 모두 FORBIDDEN 으로 답한다
	@JsonIgnoreProperties(ignoreUnknown = true)
	private record AuthorizationResult(boolean allowed) {
	}
}
