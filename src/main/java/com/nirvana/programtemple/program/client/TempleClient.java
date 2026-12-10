package com.nirvana.programtemple.program.client;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// 프로그램 도메인이 사찰 도메인에 묻는 것
// 지금은 같은 앱 안에서 바로 부르고(LocalTempleClient), 서비스를 나누면 HTTP 구현으로 바꾼다 (12/02 결정)
public interface TempleClient {

	// 사찰이 있고 프로그램을 등록할 수 있는 상태인지
	boolean canHostPrograms(UUID templeUuid);

	// 사용자에게 이 사찰의 프로그램을 보여도 되는지 (사찰 ACTIVE). 없는 사찰은 false
	boolean sellsPrograms(UUID templeUuid);

	// 프로그램을 보여도 되는 사찰 UUID 목록
	List<String> findProgramSellingTempleUuids();

	// 운영자의 내 사찰 UUID. 없으면 TEMPLE_NOT_FOUND
	UUID getMyTempleUuid(UUID operatorUuid);

	// 사찰 요약. key 는 사찰 UUID 문자열. 없는 사찰은 빠진다
	Map<String, TempleBrief> getTempleBriefs(Collection<String> templeUuids);

	// 사찰의 활성 취소·환불 정책. 사찰이 없거나 정책을 등록한 적이 없으면 empty
	Optional<ActiveCancellationPolicy> getActiveCancellationPolicy(UUID templeUuid);

	// 지역·사찰명(LIKE 패턴) 조건에 맞는 사찰 UUID. 둘 다 null 이면 쓰지 않는다
	List<String> findTempleUuids(String region, String keywordPattern);
}
