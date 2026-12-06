package com.nirvana.programtemple.temple.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.response.RegionResponse;
import com.nirvana.programtemple.temple.repository.RegionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RegionService {

	private final RegionRepository regionRepository;

	@TempleTransactional(readOnly = true)
	public List<RegionResponse> listRegions() {
		return regionRepository.findByActiveTrueOrderBySortOrderAsc().stream()
			.map(RegionResponse::from)
			.toList();
	}
}
