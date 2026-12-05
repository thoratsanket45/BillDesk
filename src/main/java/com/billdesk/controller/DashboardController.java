package com.billdesk.controller;

import com.billdesk.model.Business;
import com.billdesk.model.Subscription;
import com.billdesk.repository.ItemRepository;
import com.billdesk.repository.SubscriptionRepository;
import com.billdesk.service.BusinessService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final BusinessService businessService;
    private final SubscriptionRepository subscriptionRepository;
    private final ItemRepository itemRepository;

    public DashboardController(
            BusinessService businessService,
            SubscriptionRepository subscriptionRepository,
            ItemRepository itemRepository) {
        this.businessService = businessService;
        this.subscriptionRepository = subscriptionRepository;
        this.itemRepository = itemRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Business business = businessService.getCurrentBusiness();
        Subscription subscription = subscriptionRepository.findByBusinessId(business.getId()).orElse(null);
        int starterItemCount = itemRepository.findAllByBusinessIdAndActiveTrueOrderByNameAsc(business.getId()).size();

        model.addAttribute("business", business);
        model.addAttribute("subscription", subscription);
        model.addAttribute("starterItemCount", starterItemCount);
        return "dashboard/index";
    }
}
