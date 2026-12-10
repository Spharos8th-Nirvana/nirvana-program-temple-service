package com.nirvana.programtemple.passport.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.passport.entity.Stamp;

public interface StampRepository extends JpaRepository<Stamp, Long> {

	// 최근에 받은 순. 사찰당 1개라 한 사람의 도장 수는 사찰 수를 넘지 않는다
	List<Stamp> findByUserUuidOrderByIssuedAtDesc(String userUuid);

	// 본인 도장만 찾는다 (정책: 이용자는 본인이 받은 도장만 본다)
	Optional<Stamp> findByUuidAndUserUuid(String uuid, String userUuid);

	long countByUserUuid(String userUuid);

	// 사람·사찰당 1개 (정책). 발급 전에 이미 받았는지 확인한다
	boolean existsByPassportIdAndTempleUuid(Long passportId, String templeUuid);

	// 같은 예약으로 두 번 발급하지 않는다
	boolean existsByBookingUuid(String bookingUuid);
}
