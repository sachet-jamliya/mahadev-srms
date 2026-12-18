package com.mahadev.srms.dashboard.controller;

import com.mahadev.srms.dashboard.dto.DashboardRange;
import com.mahadev.srms.dashboard.dto.DashboardResponse;
import com.mahadev.srms.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The home page's figures: sales, things that need attention, the year's trend and recent activity. */
@Slf4j
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public DashboardResponse dashboard(@RequestParam(defaultValue = "THIS_MONTH") DashboardRange range) {
        log.debug("GET dashboard, range {}", range);
        return dashboardService.dashboard(range);
    }
}
