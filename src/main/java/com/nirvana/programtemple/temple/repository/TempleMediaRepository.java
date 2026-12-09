package com.nirvana.programtemple.temple.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.temple.entity.TempleMedia;
import com.nirvana.programtemple.temple.entity.TempleMediaId;

public interface TempleMediaRepository extends JpaRepository<TempleMedia, TempleMediaId> {

	List<TempleMedia> findAllByTempleIdOrderByUsageTypeAscSortOrderAsc(Long templeId);

	// 교체 전후 비교용. 엔티티를 영속성 컨텍스트에 올리지 않으려고 uuid 만 읽는다
	@Query("SELECT m.mediaUuid FROM TempleMedia m WHERE m.templeId = :templeId")
	List<String> findMediaUuidsByTempleId(@Param("templeId") Long templeId);

	// 목록 카드용: 사찰들의 대표 이미지만 한 번에
	@Query("SELECT m FROM TempleMedia m WHERE m.templeId IN :templeIds AND m.thumbnailed = true")
	List<TempleMedia> findThumbnailsOf(@Param("templeIds") Collection<Long> templeIds);

	// 통째 교체용 벌크 삭제. 앞서 쌓인 변경을 먼저 DB 에 내보낸 뒤 지운다 (대표 유니크 키 충돌 방지)
	@Modifying(flushAutomatically = true)
	@Query("DELETE FROM TempleMedia m WHERE m.templeId = :templeId")
	int deleteAllByTempleId(@Param("templeId") Long templeId);
}
