package com.nirvana.programtemple.temple.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

import lombok.RequiredArgsConstructor;

// 임시 구현: 사찰 등록자(OWNER) 본인만 모든 작업을 통과시킨다
// OWNER 는 사찰 등록자이고 1인 1사찰이며 OWNER 변경은 범위 밖이라, OWNER 전용 작업은 이것으로 충분하다
// [미구현] 직원(MANAGER·STAFF·TRAINEE)의 작업별 권한은 Member 인가 API 로 확인해야 한다 (#24, MEM-21·27)
//   Member 에 OWNER 소속이 생기려면 사찰 등록 이벤트(TempleUpserted)가 먼저 필요하다 (TEM-R-007)
@Component
@RequiredArgsConstructor
public class TempleOwnerPermissionChecker implements OperatorPermissionChecker {

	private final TempleInternalService templeInternalService;

	@Override
	public void check(UUID operatorUuid, UUID templeUuid, OperatorAction action) {
		String ownerUuid = templeInternalService.getOwnerUuid(templeUuid);
		if (!ownerUuid.equalsIgnoreCase(operatorUuid.toString())) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
	}
}
