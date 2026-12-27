package com.civicfix.report;

public enum ReportCategory {
	ROADS("roads"),
	WASTE("waste"),
	LIGHT("light"),
	WATER("water");

	private final String value;

	ReportCategory(String value) {
		this.value = value;
	}

	public String getValue() {
		return value;
	}

	public static ReportCategory fromValue(String value) {
		for (ReportCategory category : values()) {
			if (category.value.equals(value)) {
				return category;
			}
		}
		return null;
	}
}
