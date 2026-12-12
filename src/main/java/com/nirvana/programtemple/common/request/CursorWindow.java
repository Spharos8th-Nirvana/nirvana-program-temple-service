package com.nirvana.programtemple.common.request;

import java.util.List;

// 이번 요청에서 줄 범위. served 는 지금까지 준 건수, limit 는 이번에 줄 건수 (1만 건 상한 반영)
// 다음 묶음이 있는지는 limit + 1 건을 읽어 판단한다 (전체 건수를 세지 않는다)
public record CursorWindow(int served, int limit) {

	public static CursorWindow of(int served, int size) {
		return new CursorWindow(served, Math.max(0, Math.min(size, CursorQuery.MAX_RESULTS - served)));
	}

	// 1만 건을 이미 다 줬다
	public boolean exhausted() {
		return limit == 0;
	}

	public int fetchSize() {
		return limit + 1;
	}

	// 읽은 행에서 이번에 줄 만큼만 자른다
	public <E> List<E> trim(List<E> fetched) {
		return fetched.size() > limit ? fetched.subList(0, limit) : fetched;
	}

	public boolean hasNext(int fetchedCount) {
		return fetchedCount > limit && nextServed() < CursorQuery.MAX_RESULTS;
	}

	public int nextServed() {
		return served + limit;
	}
}
