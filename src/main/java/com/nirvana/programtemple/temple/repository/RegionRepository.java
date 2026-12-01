package com.nirvana.programtemple.temple.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.temple.entity.Region;

public interface RegionRepository extends JpaRepository<Region, String> {

	List<Region> findByActiveTrueOrderBySortOrderAsc();
}
