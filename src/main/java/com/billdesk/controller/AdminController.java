package com.billdesk.controller;

import com.billdesk.service.AdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public String dashboard(Model model) {
        List<AdminService.BusinessOverview> businesses = adminService.listAllBusinesses();
        long activeCount = businesses.stream()
                .filter(b -> b.subscription() != null && b.subscription().isCurrentlyActive())
                .count();

        model.addAttribute("businesses", businesses);
        model.addAttribute("totalBusinesses", businesses.size());
        model.addAttribute("activeSubscriptions", activeCount);
        model.addAttribute("recentPayments", adminService.listRecentPayments());
        return "admin/dashboard";
    }

    @GetMapping("/businesses/{id}")
    public String businessDetail(@PathVariable Long id, Model model) {
        model.addAttribute("business", adminService.getBusiness(id));
        model.addAttribute("subscription", adminService.getSubscription(id));
        model.addAttribute("payments", adminService.getBusinessPayments(id));
        return "admin/business-detail";
    }

    @PostMapping("/businesses/{id}/extend")
    public String extendSubscription(
            @PathVariable Long id,
            @RequestParam(defaultValue = "30") int days,
            RedirectAttributes redirectAttributes) {
        adminService.extendSubscription(id, days);
        redirectAttributes.addFlashAttribute("successMessage",
                "Subscription extended by " + days + " days.");
        return "redirect:/admin/businesses/" + id;
    }

    @PostMapping("/businesses/{id}/deactivate")
    public String deactivateSubscription(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        adminService.deactivateSubscription(id);
        redirectAttributes.addFlashAttribute("successMessage", "Subscription deactivated.");
        return "redirect:/admin/businesses/" + id;
    }
}
