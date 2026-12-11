package com.nirvana.programtemple.common.client;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

import lombok.extern.slf4j.Slf4j;

// 다른 서비스 내부 API(/internal/**) 주소를 정한다 (#125)
// 게이트웨이는 /internal/** 을 라우팅하지 않으므로 서비스끼리 직접 부른다 (내부 인증 필터 README, 결정 34)
// 주소를 설정하면 그 주소를 쓰고, 비어 있으면 Eureka 에서 서비스 이름으로 찾는다 (팀 방식, Booking·HttpMediaClient 와 같음)
@Slf4j
public class InternalServiceAddress {

	private final String serviceId;
	private final String fixedBaseUrl;
	private final LoadBalancerClient loadBalancer;

	public InternalServiceAddress(String serviceId, String baseUrl, LoadBalancerClient loadBalancer) {
		this.serviceId = serviceId;
		this.fixedBaseUrl = baseUrl == null ? "" : baseUrl.strip().replaceFirst("/+$", "");
		this.loadBalancer = loadBalancer;
	}

	// 호출할 주소. Eureka 에 인스턴스가 없으면 호출할 수 없으므로 500 으로 막는다
	public String resolve() {
		if (!fixedBaseUrl.isEmpty()) {
			return fixedBaseUrl;
		}
		ServiceInstance instance = loadBalancer.choose(serviceId);
		if (instance == null) {
			log.warn("Eureka 에서 서비스를 찾지 못했습니다. service={}", serviceId);
			throw new BusinessException(CommonErrorCode.INTERNAL_SERVER_ERROR);
		}
		return instance.getUri().toString().replaceFirst("/+$", "");
	}
}
