package com.nirvana.programtemple.temple.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.programtemple.temple.dto.RegionResponse;
import com.nirvana.programtemple.temple.repository.RegionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RegionService {

	private final RegionRepository regionRepository;

	@Transactional(readOnly = true)
	public List<RegionResponse> listRegions() {
		return regionRepository.findByActiveTrueOrderBySortOrderAsc().stream()
			.map(RegionResponse::from)
			.toList();
	}
}
