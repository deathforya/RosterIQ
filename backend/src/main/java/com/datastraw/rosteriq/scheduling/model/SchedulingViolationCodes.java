package com.datastraw.rosteriq.scheduling.model;

public final class SchedulingViolationCodes {

    private SchedulingViolationCodes() {
    }

    public static final String EMPLOYEE_MISSING = "EMPLOYEE_MISSING";
    public static final String EMPLOYEE_INACTIVE = "EMPLOYEE_INACTIVE";
    public static final String EMPLOYEE_NOT_EMPLOYED = "EMPLOYEE_NOT_EMPLOYED";
    public static final String BRAND_INACTIVE = "BRAND_INACTIVE";
    public static final String PROCESS_INACTIVE = "PROCESS_INACTIVE";
    public static final String ASSIGNMENT_MISSING = "ASSIGNMENT_MISSING";
    public static final String DUPLICATE_ASSIGNMENT = "DUPLICATE_ASSIGNMENT";
    public static final String WEEKLY_OFF_CONFLICT = "WEEKLY_OFF_CONFLICT";
    public static final String PREFERRED_WEEKLY_OFF = "PREFERRED_WEEKLY_OFF";
    public static final String DAILY_CAPACITY_EXCEEDED = "DAILY_CAPACITY_EXCEEDED";
    public static final String SHIFT_OVERLAP = "SHIFT_OVERLAP";
    public static final String AVAILABILITY_UNAVAILABLE = "AVAILABILITY_UNAVAILABLE";
    public static final String LEAVE_CONFLICT = "LEAVE_CONFLICT";
    public static final String RULE_MISSING = "RULE_MISSING";
    public static final String RULE_INACTIVE = "RULE_INACTIVE";
    public static final String RULE_EXPIRED = "RULE_EXPIRED";
    public static final String NON_OPERATING_DAY = "NON_OPERATING_DAY";
    public static final String HOLIDAY_CONFLICT = "HOLIDAY_CONFLICT";
    public static final String INSUFFICIENT_COVERAGE = "INSUFFICIENT_COVERAGE";
}
