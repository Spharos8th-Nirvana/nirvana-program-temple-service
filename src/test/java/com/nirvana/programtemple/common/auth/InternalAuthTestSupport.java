package com.nirvana.programtemple.common.auth;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.InternalAuthConfiguration;
import com.nirvana.internalauth.InternalAuthFilter;

import java.util.List;
import java.util.ArrayList;
import java.util.UUID;

import org.springframework.context.support.StaticApplicationContext;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.mvc.method.annotation.ExceptionHandlerExceptionResolver;

// standalone MockMvc 는 Spring 설정(InternalAuthConfiguration)을 읽지 않는다.
// 그래서 운영 환경과 같은 필터·계정 유형 검사·@LoginAccount 처리기를 여기서 만들어 테스트에 붙인다
public final class InternalAuthTestSupport {

	// 테스트 전용 가짜 시크릿. 실제 INTERNAL_TOKEN_SECRET 값이 아니다
	public static final String SECRET = "program-temple-web-test-secret-0123456789";

	private InternalAuthTestSupport() {
	}

	// 필터에서 막힌 요청도 서비스 오류 형식으로 나가도록, 컨트롤러 테스트와 같은 ControllerAdvice 로 응답을 만든다
	public static InternalAuthFilter filter(Class<?> controllerAdviceType) {
		StaticApplicationContext context = new StaticApplicationContext();
		context.registerSingleton("controllerAdvice", controllerAdviceType);
		context.refresh();
		ExceptionHandlerExceptionResolver exceptionResolver = new ExceptionHandlerExceptionResolver();
		exceptionResolver.setApplicationContext(context);
		// 기본 변환기에는 JSON 이 없어서, 지정하지 않으면 오류 본문 없이 401 만 나간다
		exceptionResolver.setMessageConverters(List.of(new JacksonJsonHttpMessageConverter()));
		exceptionResolver.afterPropertiesSet();
		return new InternalAuthFilter(SECRET, exceptionResolver);
	}

	public static HandlerInterceptor accountTypeInterceptor() {
		return new AuthenticationInterceptors().first();
	}

	public static HandlerMethodArgumentResolver loginAccountResolver() {
		List<HandlerMethodArgumentResolver> resolvers = new ArrayList<>();
		new InternalAuthConfiguration().addArgumentResolvers(resolvers);
		return resolvers.getFirst();
	}

	private static class AuthenticationInterceptors extends InterceptorRegistry {
		HandlerInterceptor first() {
			new InternalAuthConfiguration().addInterceptors(this);
			return (HandlerInterceptor) getInterceptors().getFirst();
		}
	}

	// Gateway 를 거쳐 로그인한 요청: 시크릿 + 계정 UUID + 계정 유형
	public static RequestPostProcessor loginAs(UUID accountId, AccountType accountType) {
		return request -> {
			request.addHeader(InternalAuthFilter.INTERNAL_TOKEN, SECRET);
			request.addHeader(InternalAuthFilter.USER_ID, accountId.toString());
			request.addHeader(InternalAuthFilter.ACCOUNT_TYPE, accountType.name());
			return request;
		};
	}

	// Gateway 를 거치지 않고 신원 헤더만 직접 적은 요청
	public static RequestPostProcessor identityWithoutSecret(UUID accountId, AccountType accountType) {
		return request -> {
			request.addHeader(InternalAuthFilter.USER_ID, accountId.toString());
			request.addHeader(InternalAuthFilter.ACCOUNT_TYPE, accountType.name());
			return request;
		};
	}
}
