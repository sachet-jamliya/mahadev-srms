package com.mahadev.srms.dashboard.service;

import com.mahadev.srms.dashboard.dto.DashboardRange;
import com.mahadev.srms.dashboard.dto.DashboardResponse.Period;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class DashboardPeriodTest {

    private static final LocalDate DEC_8 = LocalDate.of(2026, 12, 8);
    private static final LocalDate FEB_10 = LocalDate.of(2027, 2, 10);

    @Test
    void thisMonthRunsToTodayAndComparesWithAllOfLastMonth() {
        assertThat(DashboardService.period(DashboardRange.THIS_MONTH, DEC_8))
                .isEqualTo(new Period(LocalDate.of(2026, 12, 1), DEC_8));
        assertThat(DashboardService.previousPeriod(DashboardRange.THIS_MONTH, DEC_8))
                .isEqualTo(new Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
    }

    @Test
    void lastMonthCrossesTheYearEnd() {
        LocalDate jan5 = LocalDate.of(2027, 1, 5);
        assertThat(DashboardService.period(DashboardRange.LAST_MONTH, jan5))
                .isEqualTo(new Period(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));
        assertThat(DashboardService.previousPeriod(DashboardRange.LAST_MONTH, jan5))
                .isEqualTo(new Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
    }

    @Test
    void financialYearStartsOnFirstApril() {
        assertThat(DashboardService.financialYearStart(DEC_8)).isEqualTo(LocalDate.of(2026, 4, 1));
        assertThat(DashboardService.financialYearStart(FEB_10)).isEqualTo(LocalDate.of(2026, 4, 1));
        assertThat(DashboardService.financialYearStart(LocalDate.of(2027, 4, 1))).isEqualTo(LocalDate.of(2027, 4, 1));
        assertThat(DashboardService.period(DashboardRange.THIS_FY, FEB_10))
                .isEqualTo(new Period(LocalDate.of(2026, 4, 1), FEB_10));
        assertThat(DashboardService.previousPeriod(DashboardRange.THIS_FY, FEB_10))
                .isEqualTo(new Period(LocalDate.of(2025, 4, 1), LocalDate.of(2026, 3, 31)));
    }
}
