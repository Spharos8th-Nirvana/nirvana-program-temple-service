package com.nirvana.programtemple.temple.service;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.dto.request.TempleImageRequest;
import com.nirvana.programtemple.temple.dto.request.TempleInputLimits;
import com.nirvana.programtemple.temple.entity.TempleMediaUsage;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

// 사찰 이미지 목록 규칙 확인. 탭마다 최대 10장, 이미지가 있으면 대표 정확히 1장, 같은 이미지 중복 불가
// mediaUrl 은 media/{mediaUuid}.(jpg|png|webp) 로 끝나야 한다 (12/8 결정). media 쪽에 연결 가능 여부는 묻지 않는다
@Component
public class TempleImageValidator {

	public void validate(List<TempleImageRequest> images) {
		validateUsageCounts(images);
		validateRepresentative(images);
		validateNoDuplicates(images);
		images.forEach(this::validateMediaUrl);
	}

	private void validateUsageCounts(List<TempleImageRequest> images) {
		Map<TempleMediaUsage, Integer> counts = new EnumMap<>(TempleMediaUsage.class);
		for (TempleImageRequest image : images) {
			int count = counts.merge(image.usageType(), 1, Integer::sum);
			if (count > TempleInputLimits.IMAGES_PER_USAGE_MAX) {
				throw new BusinessException(TempleErrorCode.TOO_MANY_TEMPLE_IMAGES);
			}
		}
	}

	// 이미지가 하나도 없으면 대표도 없다
	private void validateRepresentative(List<TempleImageRequest> images) {
		if (images.isEmpty()) {
			return;
		}
		long representatives = images.stream().filter(TempleImageRequest::representative).count();
		if (representatives != 1) {
			throw new BusinessException(TempleErrorCode.INVALID_REPRESENTATIVE_IMAGE);
		}
	}

	// templeMedia 의 키는 (mediaUuid, templeId) 라 탭이 달라도 같은 이미지는 한 번만 쓴다
	private void validateNoDuplicates(List<TempleImageRequest> images) {
		Set<UUID> seen = new HashSet<>();
		for (TempleImageRequest image : images) {
			if (!seen.add(image.mediaUuid())) {
				throw new BusinessException(TempleErrorCode.DUPLICATE_TEMPLE_IMAGE);
			}
		}
	}

	private void validateMediaUrl(TempleImageRequest image) {
		Pattern pattern = Pattern.compile(
			"(^|.*/)media/" + Pattern.quote(image.mediaUuid().toString()) + "\\.(jpg|png|webp)",
			Pattern.CASE_INSENSITIVE);
		if (!pattern.matcher(image.mediaUrl()).matches()) {
			throw new BusinessException(TempleErrorCode.INVALID_MEDIA_URL);
		}
	}
}
