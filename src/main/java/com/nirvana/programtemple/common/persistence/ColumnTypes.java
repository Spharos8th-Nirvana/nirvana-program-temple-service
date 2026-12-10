package com.nirvana.programtemple.common.persistence;

// DDL 의 칸 타입. ddl-auto: validate 로 시험할 때 타입이 맞도록 엔티티에 적는다
public final class ColumnTypes {

	public static final String UUID = "CHAR(36)";
	public static final String TEXT = "TEXT";
	public static final String SLOT_LOCK = "CHAR(19)";
	public static final String JSON = "JSON";

	private ColumnTypes() {
	}
}
