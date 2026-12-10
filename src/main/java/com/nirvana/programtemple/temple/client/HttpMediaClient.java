package com.nirvana.programtemple.temple.client;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

import lombok.extern.slf4j.Slf4j;

// 미디어 서비스의 POST /internal/v1/media/attachability-checks 를 부른다
// /internal 은 인증하지 않는다 (결정 34). 주소가 비어 있으면 Eureka 에서 media-service 를 찾는다
@Slf4j
@Component
class HttpMediaClient implements MediaClient {

	private static final String MEDIA_SERVICE_ID = "media-service";
	private static final String CHECK_PATH = "/internal/v1/media/attachability-checks";

	private final RestClient restClient;
	private final LoadBalancerClient loadBalancer;
	private final String baseUrl;

	HttpMediaClient(@Value("${nirvana.clients.media.base-url:}") String baseUrl, LoadBalancerClient loadBalancer) {
		this.baseUrl = baseUrl.strip().replaceFirst("/+$", "");
		this.loadBalancer = loadBalancer;
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(3));
		factory.setReadTimeout(Duration.ofSeconds(5));
		this.restClient = RestClient.builder().requestFactory(factory).build();
	}

	@Override
	public MediaAttachability checkAttachable(UUID userUuid, List<UUID> mediaUuids) {
		try {
			MediaResponse response = restClient.post()
				.uri(mediaBaseUrl() + CHECK_PATH)
				.body(new CheckRequest(userUuid, mediaUuids))
				.retrieve()
				.body(MediaResponse.class);
			if (response == null || !response.success() || response.data() == null) {
				throw new BusinessException(TempleErrorCode.MEDIA_SERVICE_UNAVAILABLE);
			}
			return response.data().toResult();
		} catch (RestClientException e) {
			log.warn("Media attachability check failed. cause={}", e.getClass().getSimpleName());
			throw new BusinessException(TempleErrorCode.MEDIA_SERVICE_UNAVAILABLE);
		}
	}

	private String mediaBaseUrl() {
		if (!baseUrl.isEmpty()) {
			return baseUrl;
		}
		ServiceInstance instance = loadBalancer.choose(MEDIA_SERVICE_ID);
		if (instance == null) {
			log.warn("Media service unavailable: no instance for {}", MEDIA_SERVICE_ID);
			throw new BusinessException(TempleErrorCode.MEDIA_SERVICE_UNAVAILABLE);
		}
		return instance.getUri().toString();
	}

	private record CheckRequest(UUID userUuid, List<UUID> mediaUuids) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record MediaResponse(boolean success, Data data) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record Data(boolean attachable, List<ItemResponse> results) {

		MediaAttachability toResult() {
			List<MediaAttachability.Item> items = results == null ? List.of() : results.stream()
				.map(item -> new MediaAttachability.Item(item.mediaUuid(), item.attachable(), item.reason()))
				.toList();
			return new MediaAttachability(attachable, items);
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record ItemResponse(UUID mediaUuid, boolean attachable, String reason) {
	}
}
