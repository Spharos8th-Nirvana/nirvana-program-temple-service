package com.nirvana.programtemple.passport.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.passport.entity.Stamp;
import com.nirvana.programtemple.passport.entity.StampTemplateReference;
import com.nirvana.programtemple.passport.entity.UserPassport;
import com.nirvana.programtemple.passport.repository.ProcessedEventRepository;
import com.nirvana.programtemple.passport.repository.StampRepository;

@ExtendWith(MockitoExtension.class)
class StampIssuerTest {

	private static final Long PASSPORT_ID = 10L;
	private static final String TEMPLE_UUID = UUID.randomUUID().toString();
	private static final String BOOKING_UUID = UUID.randomUUID().toString();

	@Mock
	private StampRepository stampRepository;

	@Mock
	private ProcessedEventRepository processedEventRepository;

	@InjectMocks
	private StampIssuer stampIssuer;

	@Test
	void issue_savesStampCopiedFromTemplate() {
		UserPassport passport = passport();
		StampTemplateReference template = template();
		given(processedEventRepository.markProcessed(eq("e-1"), eq("BookingCompleted"), any(LocalDateTime.class)))
			.willReturn(1);

		boolean issued = stampIssuer.issue("e-1", "BookingCompleted", passport, template, BOOKING_UUID);

		assertThat(issued).isTrue();
		ArgumentCaptor<Stamp> captor = ArgumentCaptor.forClass(Stamp.class);
		then(stampRepository).should().save(captor.capture());
		Stamp stamp = captor.getValue();
		assertThat(stamp.getPassportId()).isEqualTo(PASSPORT_ID);
		assertThat(stamp.getUserUuid()).isEqualTo(passport.getUserUuid());
		assertThat(stamp.getTempleUuid()).isEqualTo(TEMPLE_UUID);
		assertThat(stamp.getStampTemplateVersionUuid()).isEqualTo(template.getTemplateUuid());
		assertThat(stamp.getTemplateName()).isEqualTo("연꽃 도장");
		assertThat(stamp.getMediaUuid()).isEqualTo(template.getMediaUuid());
		assertThat(stamp.getBookingUuid()).isEqualTo(BOOKING_UUID);
		assertThat(stamp.getSourceEventId()).isEqualTo("e-1");
		assertThat(stamp.getIssuedAt()).isNotNull();
	}

	@Test
	void issue_skipsDuplicateEvent() {
		given(processedEventRepository.markProcessed(eq("e-1"), any(), any())).willReturn(0);

		boolean issued = stampIssuer.issue("e-1", "BookingCompleted", passport(), template(), BOOKING_UUID);

		assertThat(issued).isFalse();
		then(stampRepository).should(never()).save(any());
	}

	@Test
	void issue_skipsWhenPersonAlreadyHasStampOfTemple() {
		given(processedEventRepository.markProcessed(eq("e-2"), any(), any())).willReturn(1);
		given(stampRepository.existsByPassportIdAndTempleUuid(PASSPORT_ID, TEMPLE_UUID)).willReturn(true);

		boolean issued = stampIssuer.issue("e-2", "BookingCompleted", passport(), template(), BOOKING_UUID);

		assertThat(issued).isFalse();
		then(stampRepository).should(never()).save(any());
	}

	@Test
	void issue_skipsWhenBookingAlreadyIssuedStamp() {
		given(processedEventRepository.markProcessed(eq("e-3"), any(), any())).willReturn(1);
		given(stampRepository.existsByBookingUuid(BOOKING_UUID)).willReturn(true);

		boolean issued = stampIssuer.issue("e-3", "BookingCompleted", passport(), template(), BOOKING_UUID);

		assertThat(issued).isFalse();
		then(stampRepository).should(never()).save(any());
	}

	private static UserPassport passport() {
		UserPassport passport = UserPassport.of(UUID.randomUUID());
		ReflectionTestUtils.setField(passport, "id", PASSPORT_ID);
		return passport;
	}

	private static StampTemplateReference template() {
		return StampTemplateReference.of(TEMPLE_UUID, UUID.randomUUID().toString(), "연꽃 도장",
			UUID.randomUUID().toString(), 1L);
	}
}
