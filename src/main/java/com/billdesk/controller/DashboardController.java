package com.billdesk.controller;

import com.billdesk.dto.DashboardSummary;
import com.billdesk.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        DashboardSummary summary = dashboardService.getSummary();
        model.addAttribute("summary", summary);
        model.addAttribute("business", summary.business());
        model.addAttribute("subscription", summary.subscription());
        return "dashboard/index";
    }
}
