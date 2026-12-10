package com.nirvana.programtemple.temple.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.temple.dto.response.TempleImageResponse;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleMedia;
import com.nirvana.programtemple.temple.repository.TempleMediaRepository;

import lombok.RequiredArgsConstructor;

// 사찰 이미지를 읽어 응답·이벤트에 쓸 값으로 돌려준다
@Component
@RequiredArgsConstructor
public class TempleImageReader {

	private final TempleMediaRepository mediaRepository;

	// 탭별 순서대로. 이미지가 없으면 빈 목록
	public List<TempleImageResponse> listOf(Temple temple) {
		return mediaRepository.findAllByTempleIdOrderByUsageTypeAscSortOrderAsc(temple.getId()).stream()
			.map(TempleImageResponse::from)
			.toList();
	}

	// 사찰 id → 대표 이미지 주소. 대표가 없는 사찰은 키가 없다 (목록 카드용, 한 번에 조회)
	public Map<Long, String> thumbnailUrlsOf(Collection<Temple> temples) {
		if (temples.isEmpty()) {
			return Map.of();
		}
		Map<Long, String> urls = new HashMap<>();
		for (TempleMedia media : mediaRepository.findThumbnailsOf(temples.stream().map(Temple::getId).toList())) {
			urls.put(media.getTempleId(), media.getMediaUrl());
		}
		return urls;
	}

	// 대표 이미지가 없으면 null
	public String thumbnailUrlOf(Temple temple) {
		return thumbnailUrlsOf(List.of(temple)).get(temple.getId());
	}
}
