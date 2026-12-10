package com.nirvana.programtemple.temple.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.StampDesignStatus;

public interface StampDesignRepository extends JpaRepository<StampDesign, Long> {

	Optional<StampDesign> findByUuidAndTempleId(String uuid, Long templeId);

	Optional<StampDesign> findByTempleIdAndStatus(Long templeId, StampDesignStatus status);

	// 지난 버전까지 최신 버전부터
	List<StampDesign> findByTempleIdOrderByVersionNoDesc(Long templeId);

	// 💡 COALESCE: NULL 이면 대체값
	@Query("SELECT COALESCE(MAX(d.versionNo), 0) FROM StampDesign d WHERE d.templeId = :templeId")
	int findLastVersionNo(@Param("templeId") Long templeId);

	boolean existsByMediaUuid(String mediaUuid);
}
