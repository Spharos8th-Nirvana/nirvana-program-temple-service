package com.nirvana.programtemple.common.authorization;

import java.util.UUID;

// 운영자가 이 사찰에서 이 작업을 할 수 있는지 확인하는 창구 (TEM-S-009, MEM-37)
// 권한이 없으면 FORBIDDEN(403)을 던진다. 사찰이 없으면 TEMPLE_NOT_FOUND(404)
// 지금 구현은 사찰 등록자만 통과시킨다(TempleOwnerPermissionChecker). Member 연동 때 구현만 바꾼다 (#24)
public interface OperatorPermissionChecker {

	void check(UUID operatorUuid, UUID templeUuid, OperatorAction action);
}
