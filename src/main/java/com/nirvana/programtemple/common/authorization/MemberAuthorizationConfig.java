package com.nirvana.programtemple.common.authorization;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

// Member 서비스 호출용 RestClient (#59). nirvana.member.authorization-enabled=true 일 때만 만든다
// 주소는 MEMBER_SERVICE_URL. 서버에서는 Member 서비스 주소를 넣는다
@Configuration
@ConditionalOnProperty(name = "nirvana.member.authorization-enabled", havingValue = "true")
class MemberAuthorizationConfig {

	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
	private static final Duration READ_TIMEOUT = Duration.ofSeconds(3);

	@Bean
	RestClient memberRestClient(@Value("${nirvana.member.base-url}") String baseUrl) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
		requestFactory.setReadTimeout(READ_TIMEOUT);
		return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
	}
}
