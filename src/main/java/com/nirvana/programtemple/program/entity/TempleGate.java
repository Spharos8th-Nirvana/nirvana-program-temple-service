package com.nirvana.programtemple.program.entity;

import com.nirvana.programtemple.common.persistence.ColumnTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 사찰 정보의 명령 사본 (DDL templeGates). 회차 개설을 거절할지 판단할 때만 쓴다
// 사찰 이벤트로만 채운다. sourceVersion 이 더 큰 변경만 반영해 순서가 뒤바뀐 이벤트를 무시한다
// 같은 사찰의 회차 개설은 이 행을 잠가 한 줄로 세운다 (정책: 동시 개설은 사찰 단위로 직렬화)
// updatedAt 은 DB 가 채운다
@Entity
@Table(name = "templeGates", schema = "nirvana_program")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TempleGate {

	@Id
	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String templeUuid;

	private String templeName;

	@Enumerated(EnumType.STRING)
	private TempleGateStatus status;

	private Boolean statusChanging;

	// null 이면 회차를 열 수 없다 (TD-04 B)
	private Integer maxConcurrentCapacity;

	private Long sourceVersion;

	private TempleGate(String templeUuid) {
		this.templeUuid = templeUuid;
	}

	public static TempleGate of(String templeUuid, String templeName, TempleGateStatus status, boolean statusChanging,
		Integer maxConcurrentCapacity, long sourceVersion) {
		TempleGate gate = new TempleGate(templeUuid);
		gate.copy(templeName, status, statusChanging, maxConcurrentCapacity, sourceVersion);
		return gate;
	}

	// 이미 반영한 것보다 새 변경일 때만 덮어쓴다. 반영했으면 true
	public boolean applyIfNewer(String templeName, TempleGateStatus status, boolean statusChanging,
		Integer maxConcurrentCapacity, long sourceVersion) {
		if (sourceVersion <= this.sourceVersion) {
			return false;
		}
		copy(templeName, status, statusChanging, maxConcurrentCapacity, sourceVersion);
		return true;
	}

	public boolean hasCapacityLimit() {
		return maxConcurrentCapacity != null;
	}

	// 사찰 상태를 바꾸는 중이면 그 사찰 회차는 모두 판매 불가로 계산한다 (TEM-S-012)
	public boolean isStatusChanging() {
		return Boolean.TRUE.equals(statusChanging);
	}

	private void copy(String templeName, TempleGateStatus status, boolean statusChanging,
		Integer maxConcurrentCapacity, long sourceVersion) {
		this.templeName = templeName;
		this.status = status;
		this.statusChanging = statusChanging;
		this.maxConcurrentCapacity = maxConcurrentCapacity;
		this.sourceVersion = sourceVersion;
	}
}
