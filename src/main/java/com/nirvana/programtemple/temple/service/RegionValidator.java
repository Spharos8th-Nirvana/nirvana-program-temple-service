package com.nirvana.programtemple.temple.service;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.entity.Region;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.RegionRepository;

import lombok.RequiredArgsConstructor;

// 사찰 지역 코드가 기준정보(regions)에 있고 사용 중인지 확인한다
@Component
@RequiredArgsConstructor
public class RegionValidator {

	private final RegionRepository regionRepository;

	public void validateUsable(String regionCode) {
		boolean usable = regionRepository.findById(regionCode)
			.map(Region::getActive)
			.orElse(false);
		if (!usable) {
			throw new BusinessException(TempleErrorCode.INVALID_REGION);
		}
	}
}
