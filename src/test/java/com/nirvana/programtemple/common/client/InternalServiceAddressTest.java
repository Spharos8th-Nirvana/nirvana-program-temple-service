package com.nirvana.programtemple.common.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

class InternalServiceAddressTest {

	private final LoadBalancerClient loadBalancer = mock(LoadBalancerClient.class);

	@Test
	void 주소를_설정하면_Eureka_를_보지_않고_그_주소를_쓴다() {
		InternalServiceAddress address = new InternalServiceAddress("member-service", "http://member:8082/", loadBalancer);

		assertThat(address.resolve()).isEqualTo("http://member:8082");
		then(loadBalancer).should(never()).choose("member-service");
	}

	@Test
	void 주소가_비어_있으면_Eureka_에서_서비스_이름으로_찾는다() {
		ServiceInstance instance = mock(ServiceInstance.class);
		given(instance.getUri()).willReturn(URI.create("http://10.0.1.5:8082"));
		given(loadBalancer.choose("member-service")).willReturn(instance);
		InternalServiceAddress address = new InternalServiceAddress("member-service", "", loadBalancer);

		assertThat(address.resolve()).isEqualTo("http://10.0.1.5:8082");
	}

	@Test
	void Eureka_에_인스턴스가_없으면_500으로_막는다() {
		InternalServiceAddress address = new InternalServiceAddress("booking-payment-service", " ", loadBalancer);

		assertThatThrownBy(address::resolve)
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_SERVER_ERROR));
	}
}
