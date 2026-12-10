package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.temple.dto.response.ActiveCancellationPolicyResponse;
import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;
import com.nirvana.programtemple.temple.entity.CancellationPolicySet;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.repository.CancellationPolicyRuleRepository;
import com.nirvana.programtemple.temple.repository.CancellationPolicySetRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

@ExtendWith(MockitoExtension.class)
class TempleInternalServiceTest {

	private static final long TEMPLE_ID = 7L;
	private static final long SET_ID = 70L;

	@Mock
	private TempleRepository templeRepository;

	@Mock
	private CancellationPolicySetRepository policySetRepository;

	@Mock
	private CancellationPolicyRuleRepository policyRuleRepository;

	@InjectMocks
	private TempleInternalService internalService;

	@Test
	void getActiveCancellationPolicy_returnsActiveSetWithRules() {
		Temple temple = temple();
		UUID templeUuid = UUID.fromString(temple.getUuid());
		CancellationPolicySet set = CancellationPolicySet.builder().templeId(TEMPLE_ID).versionNo(3)
			.createdBy(UUID.randomUUID().toString()).build();
		ReflectionTestUtils.setField(set, "id", SET_ID);
		given(templeRepository.findByUuid(temple.getUuid())).willReturn(Optional.of(temple));
		given(policySetRepository.findByTempleIdAndActiveTrue(TEMPLE_ID)).willReturn(Optional.of(set));
		given(policyRuleRepository.findAllByPolicySetIdOrderByDeadlineDaysBeforeDesc(SET_ID)).willReturn(List.of(
			CancellationPolicyRule.builder().policySetId(SET_ID).deadlineDaysBefore(7).refundRate(100).build(),
			CancellationPolicyRule.builder().policySetId(SET_ID).deadlineDaysBefore(0).refundRate(0).build()));

		Optional<ActiveCancellationPolicyResponse> result = internalService.getActiveCancellationPolicy(templeUuid);

		assertThat(result).isPresent();
		assertThat(result.get().policyUuid()).isEqualTo(set.getUuid());
		assertThat(result.get().version()).isEqualTo(3);
		assertThat(result.get().rules()).extracting("deadlineDaysBefore", "refundRate")
			.containsExactly(tuple(7, 100), tuple(0, 0));
	}

	@Test
	void getActiveCancellationPolicy_withoutPolicy_returnsEmpty() {
		Temple temple = temple();
		given(templeRepository.findByUuid(temple.getUuid())).willReturn(Optional.of(temple));
		given(policySetRepository.findByTempleIdAndActiveTrue(TEMPLE_ID)).willReturn(Optional.empty());

		assertThat(internalService.getActiveCancellationPolicy(UUID.fromString(temple.getUuid()))).isEmpty();
		verifyNoInteractions(policyRuleRepository);
	}

	@Test
	void getActiveCancellationPolicy_withUnknownTemple_returnsEmpty() {
		UUID templeUuid = UUID.randomUUID();
		given(templeRepository.findByUuid(templeUuid.toString())).willReturn(Optional.empty());

		assertThat(internalService.getActiveCancellationPolicy(templeUuid)).isEmpty();
		verifyNoInteractions(policySetRepository, policyRuleRepository);
	}

	private static Temple temple() {
		Temple temple = Temple.builder()
			.name("테스트 사찰")
			.region("11")
			.postalCode("00000")
			.address("테스트 주소")
			.contactNumber("000-0000-0000")
			.createdBy(UUID.randomUUID().toString())
			.build();
		ReflectionTestUtils.setField(temple, "id", TEMPLE_ID);
		return temple;
	}
}
