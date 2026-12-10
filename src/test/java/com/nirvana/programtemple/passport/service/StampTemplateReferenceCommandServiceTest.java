package com.nirvana.programtemple.passport.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.passport.entity.StampTemplateReference;
import com.nirvana.programtemple.passport.event.StampTemplateActivatedPayload;
import com.nirvana.programtemple.passport.repository.ProcessedEventRepository;
import com.nirvana.programtemple.passport.repository.StampTemplateReferenceRepository;

@ExtendWith(MockitoExtension.class)
class StampTemplateReferenceCommandServiceTest {

	private static final String TEMPLE_UUID = UUID.randomUUID().toString();

	@Mock
	private StampTemplateReferenceRepository referenceRepository;

	@Mock
	private ProcessedEventRepository processedEventRepository;

	@InjectMocks
	private StampTemplateReferenceCommandService service;

	@Test
	void apply_createsCopyForFirstActivation() {
		given(processedEventRepository.markProcessed(eq("e-1"), any(), any())).willReturn(1);
		given(referenceRepository.findById(TEMPLE_UUID)).willReturn(Optional.empty());

		service.apply("e-1", "StampTemplateActivated", payload("연꽃 도장", 5));

		ArgumentCaptor<StampTemplateReference> captor = ArgumentCaptor.forClass(StampTemplateReference.class);
		then(referenceRepository).should().save(captor.capture());
		assertThat(captor.getValue().getTempleUuid()).isEqualTo(TEMPLE_UUID);
		assertThat(captor.getValue().getName()).isEqualTo("연꽃 도장");
		assertThat(captor.getValue().getSourceVersion()).isEqualTo(5L);
	}

	@Test
	void apply_replacesCopyWhenNewer() {
		StampTemplateReference existing = reference("옛 도장", 5);
		given(processedEventRepository.markProcessed(eq("e-2"), any(), any())).willReturn(1);
		given(referenceRepository.findById(TEMPLE_UUID)).willReturn(Optional.of(existing));

		service.apply("e-2", "StampTemplateActivated", payload("새 도장", 6));

		assertThat(existing.getName()).isEqualTo("새 도장");
		assertThat(existing.getSourceVersion()).isEqualTo(6L);
	}

	@Test
	void apply_ignoresOlderOrSameVersion() {
		StampTemplateReference existing = reference("최신 도장", 5);
		given(processedEventRepository.markProcessed(eq("e-3"), any(), any())).willReturn(1);
		given(referenceRepository.findById(TEMPLE_UUID)).willReturn(Optional.of(existing));

		service.apply("e-3", "StampTemplateActivated", payload("오래된 도장", 5));

		assertThat(existing.getName()).isEqualTo("최신 도장");
	}

	@Test
	void apply_skipsDuplicateEvent() {
		given(processedEventRepository.markProcessed(eq("e-4"), any(), any())).willReturn(0);

		service.apply("e-4", "StampTemplateActivated", payload("연꽃 도장", 5));

		then(referenceRepository).should(never()).findById(any());
		then(referenceRepository).should(never()).save(any());
	}

	private static StampTemplateActivatedPayload payload(String name, long sourceVersion) {
		return new StampTemplateActivatedPayload(TEMPLE_UUID, UUID.randomUUID().toString(), 1, name,
			UUID.randomUUID().toString(), sourceVersion);
	}

	private static StampTemplateReference reference(String name, long sourceVersion) {
		return StampTemplateReference.of(TEMPLE_UUID, UUID.randomUUID().toString(), name,
			UUID.randomUUID().toString(), sourceVersion);
	}
}
