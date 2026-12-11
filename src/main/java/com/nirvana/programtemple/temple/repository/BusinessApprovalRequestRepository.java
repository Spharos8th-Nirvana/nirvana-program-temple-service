package com.nirvana.programtemple.temple.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.temple.entity.ApprovalStatus;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;

import jakarta.persistence.LockModeType;

public interface BusinessApprovalRequestRepository extends JpaRepository<BusinessApprovalRequest, Long> {

	Optional<BusinessApprovalRequest> findByUuid(String uuid);

	// 관리자 두 명이 같은 신청을 동시에 처리하지 못하도록 행을 잠그고 읽는다
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM BusinessApprovalRequest r WHERE r.uuid = :uuid")
	Optional<BusinessApprovalRequest> findForReviewByUuid(@Param("uuid") String uuid);

	// 같은 가입 신청이 다시 오면 처음 접수한 건을 찾는다
	Optional<BusinessApprovalRequest> findByApplicationUuid(String applicationUuid);

	boolean existsByOperatorUuidAndStatus(String operatorUuid, ApprovalStatus status);

	boolean existsByRegistrationTypeAndRegistrationNumberAndStatus(RegistrationType registrationType,
		String registrationNumber, ApprovalStatus status);

	Optional<BusinessApprovalRequest> findFirstByOperatorUuidOrderByIdDesc(String operatorUuid);

	Optional<BusinessApprovalRequest> findFirstByOperatorUuidAndStatusOrderByIdDesc(String operatorUuid,
		ApprovalStatus status);

	// 관리자 목록 검색. 값이 null 이면 그 조건은 걸지 않는다
	// keywordPattern 은 SearchKeywords.containsPattern 값 ('%123%')
	@Query("""
		SELECT r FROM BusinessApprovalRequest r
		WHERE (:status IS NULL OR r.status = :status)
		  AND (:createdFrom IS NULL OR r.createdAt >= :createdFrom)
		  AND (:createdBefore IS NULL OR r.createdAt < :createdBefore)
		  AND (:keywordPattern IS NULL
		       OR r.registrationNumber LIKE :keywordPattern ESCAPE '!'
		       OR r.businessName LIKE :keywordPattern ESCAPE '!')
		""")
	Page<BusinessApprovalRequest> search(@Param("status") ApprovalStatus status,
		@Param("createdFrom") LocalDateTime createdFrom, @Param("createdBefore") LocalDateTime createdBefore,
		@Param("keywordPattern") String keywordPattern, Pageable pageable);
}
