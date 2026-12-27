package com.civicfix.report;

public enum ReportTeam {
	ROADS("roads"),
	SANITATION("sanitation"),
	ELECTRICAL("electrical"),
	WATER("water");

	private final String value;

	ReportTeam(String value) {
		this.value = value;
	}

	public String getValue() {
		return value;
	}

	public static ReportTeam fromApiValue(String value) {
		for (ReportTeam team : values()) {
			if (team.value.equals(value)) {
				return team;
			}
		}
		return null;
	}
}
