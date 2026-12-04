package com.nirvana.programtemple.common.auth;

import java.util.UUID;

import org.springframework.core.MethodParameter;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

// 운영자 UUID 를 읽는 곳은 여기 한 군데다. 인증·인가를 붙일 때도 여기서 시작한다
// [권한] Gateway 의 X-Internal-Token 서명 확인 필터가 아직 없다 (auth 공유 규칙 4번)
// [권한] 역할(OWNER/MANAGER/STAFF)과 사찰별 권한은 Member 인가 API 로 확인해야 한다 (auth 공유 규칙 8번)
public class CurrentOperatorArgumentResolver implements HandlerMethodArgumentResolver {

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return parameter.hasParameterAnnotation(CurrentOperator.class)
			&& UUID.class.equals(parameter.getParameterType());
	}

	@Override
	public UUID resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
		NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
		String userId = webRequest.getHeader(GatewayHeaders.USER_ID);
		if (!StringUtils.hasText(userId)) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
		try {
			return UUID.fromString(userId);
		} catch (IllegalArgumentException e) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
	}
}
