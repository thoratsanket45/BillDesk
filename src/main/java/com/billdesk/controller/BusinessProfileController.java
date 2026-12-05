package com.billdesk.controller;

import com.billdesk.dto.BusinessProfileRequest;
import com.billdesk.model.Business;
import com.billdesk.model.BusinessType;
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
@RequestMapping("/business")
public class BusinessProfileController {

    private final BusinessService businessService;

    public BusinessProfileController(BusinessService businessService) {
        this.businessService = businessService;
    }

    @GetMapping("/profile")
    public String profilePage(Model model) {
        Business business = businessService.getCurrentBusiness();
        BusinessProfileRequest req = new BusinessProfileRequest();
        req.setName(business.getName());
        req.setBusinessType(business.getBusinessType());
        req.setOwnerName(business.getOwnerName());
        req.setPhone(business.getPhone());
        req.setAddress(business.getAddress());
        req.setGstin(business.getGstin());
        req.setDefaultGstPercent(business.getDefaultGstPercent());

        model.addAttribute("businessProfileRequest", req);
        model.addAttribute("businessTypes", BusinessType.values());
        return "business/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(
            @Valid @ModelAttribute("businessProfileRequest") BusinessProfileRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("businessTypes", BusinessType.values());
            return "business/profile";
        }
        businessService.updateProfile(request);
        redirectAttributes.addFlashAttribute("successMessage", "Business profile updated.");
        return "redirect:/business/profile";
    }
}
