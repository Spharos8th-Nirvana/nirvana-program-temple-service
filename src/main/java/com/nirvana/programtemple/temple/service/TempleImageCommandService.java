package com.nirvana.programtemple.temple.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.ReplaceTempleImagesRequest;
import com.nirvana.programtemple.temple.dto.request.TempleImageRequest;
import com.nirvana.programtemple.temple.dto.response.TempleImageResponse;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleMedia;
import com.nirvana.programtemple.temple.entity.TempleMediaUsage;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.TempleMediaRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

import lombok.RequiredArgsConstructor;

// 사찰 이미지 연결 교체 (#25, TEM-I). 파일 업로드는 프론트가 media 로 직접 한다 (12/1 결정)
// [권한] 사찰 정보 수정과 같은 OWNER 전용 작업이다 (TEM-U-001)
// 교체 전후를 비교해 MediaAttached·MediaDetached 를 outbox 에 저장한다. 발행은 #23
@Service
@RequiredArgsConstructor
public class TempleImageCommandService {

	// DDL sortOrder: 영역 안 순서 (1000 단위)
	private static final int SORT_ORDER_STEP = 1000;

	private final TempleRepository templeRepository;
	private final TempleMediaRepository mediaRepository;
	private final TempleImageValidator imageValidator;
	private final TempleImageReader imageReader;
	private final OperatorPermissionChecker permissionChecker;
	private final TempleEventRecorder templeEventRecorder;
	private final TempleMediaEventRecorder mediaEventRecorder;

	// 목록을 통째로 바꾼다. 보낸 순서가 탭 안 순서다
	@TempleTransactional
	public List<TempleImageResponse> replaceImages(UUID templeUuid, ReplaceTempleImagesRequest request,
		UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_UPDATE);
		imageValidator.validate(request.images());

		Temple temple = getTempleLocked(templeUuid);
		Set<String> before = new HashSet<>(mediaRepository.findMediaUuidsByTempleId(temple.getId()));
		mediaRepository.deleteAllByTempleId(temple.getId());
		mediaRepository.saveAll(toEntities(temple, request.images(), operatorUuid));
		Set<String> after = uuidsOf(request.images());

		mediaEventRecorder.recordAttached(temple, difference(after, before), operatorUuid);
		mediaEventRecorder.recordDetached(temple, difference(before, after), operatorUuid);
		// 대표 이미지가 바뀌면 카드의 thumbnailUrl 도 바뀌므로 사찰 현재 상태를 다시 알린다
		templeEventRecorder.recordUpserted(temple);
		return imageReader.listOf(temple);
	}

	// 이미지만 바뀌어도 sourceVersion 이 올라가야 하고, 동시에 두 번 교체하면 대표 유니크 키가 부딪히므로
	// 사찰 행을 쓰기 잠금으로 잡고 version 을 올린다
	private Temple getTempleLocked(UUID templeUuid) {
		return templeRepository.findByUuidForVersionIncrement(templeUuid.toString())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND));
	}

	// 탭마다 1000, 2000, ... 순서를 준다
	private List<TempleMedia> toEntities(Temple temple, List<TempleImageRequest> images, UUID operatorUuid) {
		return IntStream.range(0, images.size())
			.mapToObj(index -> {
				TempleImageRequest image = images.get(index);
				return TempleMedia.builder()
					.mediaUuid(image.mediaUuid().toString())
					.templeId(temple.getId())
					.usageType(image.usageType())
					.sortOrder(orderInUsage(images, index) * SORT_ORDER_STEP)
					.thumbnailed(image.representative())
					.mediaUrl(image.mediaUrl())
					.createdBy(operatorUuid.toString())
					.build();
			})
			.toList();
	}

	// 같은 탭에서 앞에 몇 장 있는지 + 1
	private int orderInUsage(List<TempleImageRequest> images, int index) {
		TempleMediaUsage usage = images.get(index).usageType();
		return (int)images.subList(0, index + 1).stream().filter(image -> image.usageType() == usage).count();
	}

	private Set<String> uuidsOf(List<TempleImageRequest> images) {
		Set<String> uuids = new HashSet<>();
		images.forEach(image -> uuids.add(image.mediaUuid().toString()));
		return uuids;
	}

	private Set<String> difference(Set<String> left, Set<String> right) {
		Set<String> result = new HashSet<>(left);
		result.removeAll(right);
		return result;
	}
}
