package com.mahadev.srms.dashboard.dto;

/** The period the dashboard's sales figures cover; each is compared with the period just before it. */
public enum DashboardRange {
    /** 1st of this month to today, compared with the whole of last month. */
    THIS_MONTH,
    /** The whole of last month, compared with the month before it. */
    LAST_MONTH,
    /** 1 April to today, compared with the whole previous financial year. */
    THIS_FY
}
