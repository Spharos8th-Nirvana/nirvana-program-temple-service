package com.nirvana.programtemple.program.client;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.temple.dto.response.TempleBriefResponse;
import com.nirvana.programtemple.temple.service.TempleInternalService;

import lombok.RequiredArgsConstructor;

// 같은 앱 안의 사찰 도메인을 바로 부르는 구현. 사찰이 다른 서비스로 나가면 HTTP 구현으로 바꾼다
@Component
@RequiredArgsConstructor
public class LocalTempleClient implements TempleClient {

	private final TempleInternalService templeInternalService;

	@Override
	public boolean canHostPrograms(UUID templeUuid) {
		return templeInternalService.canHostPrograms(templeUuid);
	}

	@Override
	public boolean sellsPrograms(UUID templeUuid) {
		return templeInternalService.sellsPrograms(templeUuid);
	}

	@Override
	public List<String> findProgramSellingTempleUuids() {
		return templeInternalService.findProgramSellingTempleUuids();
	}

	@Override
	public UUID getMyTempleUuid(UUID operatorUuid) {
		return templeInternalService.getMyTempleUuid(operatorUuid);
	}

	@Override
	public Map<String, TempleBrief> getTempleBriefs(Collection<String> templeUuids) {
		return templeInternalService.getTempleBriefs(templeUuids).stream()
			.collect(Collectors.toMap(
				TempleBriefResponse::templeUuid,
				temple -> new TempleBrief(temple.templeUuid(), temple.name(), temple.region(), temple.address(),
					temple.contactNumber())));
	}

	@Override
	public Optional<ActiveCancellationPolicy> getActiveCancellationPolicy(UUID templeUuid) {
		return templeInternalService.getActiveCancellationPolicy(templeUuid)
			.map(policy -> new ActiveCancellationPolicy(policy.policyUuid(), policy.version(),
				policy.rules().stream()
					.map(rule -> new ActiveCancellationPolicy.Rule(rule.deadlineDaysBefore(), rule.refundRate()))
					.toList()));
	}

	@Override
	public List<String> findTempleUuids(String region, String keywordPattern) {
		return templeInternalService.findTempleUuids(region, keywordPattern);
	}
}
