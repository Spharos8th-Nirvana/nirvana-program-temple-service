package com.nirvana.programtemple.temple.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.TempleRepository;

import lombok.RequiredArgsConstructor;

// 사찰 한 건을 찾고, 없으면 TEMPLE_NOT_FOUND 를 던진다
@Component
@RequiredArgsConstructor
public class TempleReader {

	private final TempleRepository templeRepository;

	public Temple getTemple(UUID templeUuid) {
		return templeRepository.findByUuid(templeUuid.toString())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND));
	}

	// 자식 행을 바꾸기 전에 사찰 행을 잠근다
	public Temple getTempleForUpdate(UUID templeUuid) {
		return templeRepository.findForUpdateByUuid(templeUuid.toString())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND));
	}

	// 비노출 상태면 안내 문구용 코드(TEMPLE_NOT_VISIBLE)를 던진다 (TD-06 A)
	public Temple getPublicTemple(UUID templeUuid) {
		Temple temple = getTemple(templeUuid);
		if (!temple.getStatus().isPublic()) {
			throw new BusinessException(TempleErrorCode.TEMPLE_NOT_VISIBLE);
		}
		return temple;
	}
}
