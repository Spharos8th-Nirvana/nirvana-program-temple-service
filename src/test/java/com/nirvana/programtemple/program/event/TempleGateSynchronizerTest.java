package com.nirvana.programtemple.program.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.program.entity.TempleGate;
import com.nirvana.programtemple.program.entity.TempleGateStatus;
import com.nirvana.programtemple.program.repository.TempleGateRepository;
import com.nirvana.programtemple.program.service.ScheduleSaleTracker;
import com.nirvana.programtemple.temple.event.TempleChanged;

@ExtendWith(MockitoExtension.class)
class TempleGateSynchronizerTest {

	private static final String TEMPLE_UUID = UUID.randomUUID().toString();

	@Mock
	private TempleGateRepository gateRepository;

	@Mock
	private ScheduleSaleTracker saleTracker;

	@InjectMocks
	private TempleGateSynchronizer synchronizer;

	@Test
	void createsGateForNewTemple() {
		given(gateRepository.findById(TEMPLE_UUID)).willReturn(Optional.empty());

		synchronizer.apply(new TempleChanged(TEMPLE_UUID, "사찰", "PREPARING", false, null, 0));

		ArgumentCaptor<TempleGate> saved = ArgumentCaptor.forClass(TempleGate.class);
		verify(gateRepository).save(saved.capture());
		assertThat(saved.getValue().getStatus()).isEqualTo(TempleGateStatus.PREPARING);
		assertThat(saved.getValue().hasCapacityLimit()).isFalse();
	}

	@Test
	void appliesNewerChange() {
		TempleGate gate = TempleGate.of(TEMPLE_UUID, "사찰", TempleGateStatus.PREPARING, false, null, 0);
		given(gateRepository.findById(TEMPLE_UUID)).willReturn(Optional.of(gate));

		synchronizer.apply(new TempleChanged(TEMPLE_UUID, "새 이름", "ACTIVE", false, 40, 1));

		assertThat(gate.getStatus()).isEqualTo(TempleGateStatus.ACTIVE);
		assertThat(gate.getMaxConcurrentCapacity()).isEqualTo(40);
		assertThat(gate.getTempleName()).isEqualTo("새 이름");
		verify(gateRepository, never()).save(any());
	}

	// 늦게 도착한 예전 변경은 무시한다
	@Test
	void ignoresStaleChange() {
		TempleGate gate = TempleGate.of(TEMPLE_UUID, "사찰", TempleGateStatus.ACTIVE, false, 40, 3);
		given(gateRepository.findById(TEMPLE_UUID)).willReturn(Optional.of(gate));

		synchronizer.apply(new TempleChanged(TEMPLE_UUID, "사찰", "PREPARING", false, null, 2));

		assertThat(gate.getStatus()).isEqualTo(TempleGateStatus.ACTIVE);
		assertThat(gate.getMaxConcurrentCapacity()).isEqualTo(40);
	}
}
