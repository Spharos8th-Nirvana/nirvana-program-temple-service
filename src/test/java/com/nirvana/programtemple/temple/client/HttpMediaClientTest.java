package com.nirvana.programtemple.temple.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.sun.net.httpserver.HttpServer;

class HttpMediaClientTest {

	private static final UUID USER_UUID = UUID.randomUUID();
	private static final UUID MEDIA_UUID = UUID.randomUUID();

	private HttpServer server;
	private final AtomicReference<String> requestBody = new AtomicReference<>();
	private final AtomicReference<String> requestPath = new AtomicReference<>();
	private volatile int status = 200;
	private volatile String responseBody = "";

	@BeforeEach
	void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", exchange -> {
			requestPath.set(exchange.getRequestURI().getPath());
			requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
			if (body.length > 0) {
				exchange.getResponseBody().write(body);
			}
			exchange.close();
		});
		server.start();
	}

	@AfterEach
	void stopServer() {
		server.stop(0);
	}

	@Test
	void checkAttachable_parsesAttachableResponse() {
		responseBody = """
			{"success":true,"data":{"attachable":true,"results":[
			{"mediaUuid":"%s","attachable":true,"reason":null}]},"error":null}
			""".formatted(MEDIA_UUID);

		MediaAttachability result = client().checkAttachable(USER_UUID, List.of(MEDIA_UUID));

		assertThat(result.attachable()).isTrue();
		assertThat(result.results()).hasSize(1);
		assertThat(requestPath.get()).isEqualTo("/internal/v1/media/attachability-checks");
		assertThat(requestBody.get()).contains(USER_UUID.toString()).contains(MEDIA_UUID.toString());
	}

	@Test
	void checkAttachable_parsesRejectionReason() {
		responseBody = """
			{"success":true,"data":{"attachable":false,"results":[
			{"mediaUuid":"%s","attachable":false,"reason":"MEDIA_NOT_OWNED"}]},"error":null}
			""".formatted(MEDIA_UUID);

		MediaAttachability result = client().checkAttachable(USER_UUID, List.of(MEDIA_UUID));

		assertThat(result.attachable()).isFalse();
		assertThat(result.results().getFirst().reason()).isEqualTo("MEDIA_NOT_OWNED");
	}

	@Test
	void checkAttachable_whenMediaReturnsServerError_throwsUnavailable() {
		status = 500;
		responseBody = "{\"success\":false}";

		assertThatThrownBy(() -> client().checkAttachable(USER_UUID, List.of(MEDIA_UUID)))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(TempleErrorCode.MEDIA_SERVICE_UNAVAILABLE);
	}

	@Test
	void checkAttachable_whenNoInstanceFound_throwsUnavailable() {
		HttpMediaClient noInstance = new HttpMediaClient("", mock(LoadBalancerClient.class));

		assertThatThrownBy(() -> noInstance.checkAttachable(USER_UUID, List.of(MEDIA_UUID)))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(TempleErrorCode.MEDIA_SERVICE_UNAVAILABLE);
	}

	private HttpMediaClient client() {
		return new HttpMediaClient("http://127.0.0.1:" + server.getAddress().getPort(), mock(LoadBalancerClient.class));
	}
}
