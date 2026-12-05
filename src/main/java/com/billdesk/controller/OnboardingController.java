package com.billdesk.controller;

import com.billdesk.dto.BusinessSetupRequest;
import com.billdesk.exception.BusinessValidationException;
import com.billdesk.model.BusinessType;
import com.billdesk.security.CustomUserDetails;
import com.billdesk.security.TenantContext;
import com.billdesk.service.BusinessService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/onboarding")
public class OnboardingController {

    private final BusinessService businessService;
    private final TenantContext tenantContext;

    public OnboardingController(BusinessService businessService, TenantContext tenantContext) {
        this.businessService = businessService;
        this.tenantContext = tenantContext;
    }

    @GetMapping("/business")
    public String setupPage(Model model) {
        CustomUserDetails user = tenantContext.getCurrentUser().orElseThrow();
        if (user.getBusinessId() != null) {
            return "redirect:/dashboard";
        }
        BusinessSetupRequest req = new BusinessSetupRequest();
        req.setOwnerName(user.getFullName());
        model.addAttribute("businessSetupRequest", req);
        model.addAttribute("businessTypes", BusinessType.values());
        return "onboarding/business-setup";
    }

    @PostMapping("/business")
    public String completeSetup(
            @Valid @ModelAttribute("businessSetupRequest") BusinessSetupRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("businessTypes", BusinessType.values());
            return "onboarding/business-setup";
        }
        try {
            businessService.completeOnboarding(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Business created and starter items loaded! Activate your ₹499 subscription to start billing.");
            return "redirect:/dashboard";
        } catch (BusinessValidationException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("businessTypes", BusinessType.values());
            return "onboarding/business-setup";
        }
    }
}
