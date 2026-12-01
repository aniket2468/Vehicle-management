package com.example.vehicles.billing;

/** How well a single billing week has been paid. */
public enum WeekStatus {
    /** Paid in full (or more). */
    PAID,
    /** Something paid, but less than due. */
    PARTIAL,
    /** Nothing paid. */
    MISSED
}
