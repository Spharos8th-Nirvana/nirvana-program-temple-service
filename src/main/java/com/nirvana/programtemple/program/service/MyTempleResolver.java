package com.nirvana.programtemple.program.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.program.client.TempleClient;

import lombok.RequiredArgsConstructor;

// 운영자의 내 사찰을 찾고 그 사찰에 대한 작업 권한을 확인한다 (#42)
@Component
@RequiredArgsConstructor
public class MyTempleResolver {

	private final TempleClient templeClient;
	private final OperatorPermissionChecker permissionChecker;

	public UUID resolve(UUID operatorUuid, OperatorAction action) {
		UUID templeUuid = templeClient.getMyTempleUuid(operatorUuid);
		permissionChecker.check(operatorUuid, templeUuid, action);
		return templeUuid;
	}
}
