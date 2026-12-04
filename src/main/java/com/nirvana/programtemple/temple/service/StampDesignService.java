package com.nirvana.programtemple.temple.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.ReplaceStampDesignRequest;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.StampDesignStatus;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.StampDesignRepository;

import lombok.RequiredArgsConstructor;

// 사찰 스탬프 도안 등록·교체·조회
// [권한] 운영자가 이 사찰의 OWNER 인지 아직 확인하지 않는다
// [미구현] 교체마다 outboxEvents 에 StampTemplateActivated 저장 (Kafka 연결 후, passport 가 사본을 받는다)
@Service
@RequiredArgsConstructor
public class StampDesignService {

	private final StampDesignRepository stampDesignRepository;
	private final TempleReader templeReader;

	// 새 버전을 ACTIVE 로 만들고, 있던 ACTIVE 는 DISABLED 로 바꾼다
	@TempleTransactional
	public StampDesignResponse replace(UUID templeUuid, ReplaceStampDesignRequest request, UUID operatorUuid) {
		// 동시 교체로 버전 번호가 겹치지 않게 사찰 행을 잠근다
		Temple temple = templeReader.getTempleForUpdate(templeUuid);
		validateMediaUnused(request.mediaUuid());
		disableActive(temple.getId(), operatorUuid.toString());

		int nextVersionNo = stampDesignRepository.findLastVersionNo(temple.getId()) + 1;
		StampDesign saved = stampDesignRepository.save(
			request.toEntity(temple.getId(), nextVersionNo, operatorUuid.toString()));
		return StampDesignResponse.of(saved, temple.getUuid());
	}

	@TempleTransactional(readOnly = true)
	public StampDesignResponse getActive(UUID templeUuid) {
		Temple temple = templeReader.getTemple(templeUuid);
		StampDesign active = stampDesignRepository.findByTempleIdAndStatus(temple.getId(), StampDesignStatus.ACTIVE)
			.orElseThrow(() -> new BusinessException(TempleErrorCode.STAMP_DESIGN_NOT_FOUND));
		return StampDesignResponse.of(active, temple.getUuid());
	}

	// 한 번 도안에 쓴 이미지는 다른 버전에 다시 쓰지 않는다 (DDL 유니크 키)
	private void validateMediaUnused(UUID mediaUuid) {
		if (stampDesignRepository.existsByMediaUuid(mediaUuid.toString())) {
			throw new BusinessException(TempleErrorCode.STAMP_DESIGN_MEDIA_ALREADY_USED);
		}
	}

	// 새 ACTIVE 를 넣기 전에 먼저 반영해야 "사찰당 ACTIVE 1개" 유니크 키에 걸리지 않는다
	// 💡 JPA flush 시점
	private void disableActive(Long templeId, String operatorUuid) {
		stampDesignRepository.findByTempleIdAndStatus(templeId, StampDesignStatus.ACTIVE)
			.ifPresent(active -> {
				active.disable(operatorUuid);
				stampDesignRepository.flush();
			});
	}
}
