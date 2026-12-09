package com.nirvana.programtemple.temple.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.repository.StampDesignRepository;

import lombok.RequiredArgsConstructor;

// 스탬프 도안 버전 목록. 사찰 운영자가 활성·초안·지난 버전을 함께 본다
// [권한] 조회는 모든 역할이 가진다. 지금은 OWNER 만 통과하는 임시 확인기를 따른다 (#24)
@Service
@RequiredArgsConstructor
public class StampDesignQueryService {

	private final StampDesignRepository stampDesignRepository;
	private final TempleReader templeReader;
	private final OperatorPermissionChecker permissionChecker;

	// 최신 버전부터
	@TempleTransactional(readOnly = true)
	public List<StampDesignResponse> listDesigns(UUID templeUuid, UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_READ);
		Temple temple = templeReader.getTemple(templeUuid);
		return StampDesignResponse.listOf(
			stampDesignRepository.findByTempleIdOrderByVersionNoDesc(temple.getId()), temple.getUuid());
	}
}
