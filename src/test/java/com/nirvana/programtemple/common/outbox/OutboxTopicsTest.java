package com.nirvana.programtemple.common.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OutboxTopicsTest {

	@ParameterizedTest
	@CsvSource({
		"ScheduleCreated, nirvana.program.schedule-lifecycle",
		"ScheduleUpdated, nirvana.program.schedule-lifecycle",
		"ScheduleCapacityChanged, nirvana.program.schedule-lifecycle",
		"ScheduleSaleStatusChanged, nirvana.program.schedule-lifecycle",
		"ProgramUpserted, nirvana.program.program-upserted",
		"TempleUpserted, nirvana.temple.temple-upserted",
		"StampTemplateActivated, nirvana.temple.stamp-template-activated",
		"OwnerReviewSubmitted, nirvana.temple.owner-review-submission-result",
		"OwnerReviewSubmissionFailed, nirvana.temple.owner-review-submission-result",
		"MediaAttached, nirvana.media.media-lifecycle",
		"MediaDetached, nirvana.media.media-lifecycle"
	})
	void topicOf_followsIntegratedDefinition(String eventType, String expected) {
		assertThat(OutboxTopics.topicOf(eventType)).isEqualTo(expected);
	}

	@Test
	void allTopics_listsEachTopicOnce() {
		assertThat(OutboxTopics.allTopics()).doesNotHaveDuplicates()
			.contains("nirvana.program.schedule-lifecycle", "nirvana.program.program-upserted",
				"nirvana.temple.temple-upserted", "nirvana.media.media-lifecycle");
	}

	@Test
	void topicOf_rejectsUnknownEventType() {
		assertThatThrownBy(() -> OutboxTopics.topicOf("Unknown")).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void keyOf_usesOwnerTypeAndUuidForMedia() {
		assertThat(OutboxTopics.keyOf("MediaAttached", "PROGRAM", "p-1")).isEqualTo("PROGRAM:p-1");
		assertThat(OutboxTopics.keyOf("MediaAttached", "TEMPLE", "t-1")).isEqualTo("TEMPLE:t-1");
	}

	@Test
	void keyOf_usesAggregateUuidOtherwise() {
		assertThat(OutboxTopics.keyOf("ScheduleCreated", "SCHEDULE", "s-1")).isEqualTo("s-1");
	}
}
