package com.billdesk.controller;

import com.billdesk.dto.CustomerRequest;
import com.billdesk.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    public String listCustomers(Model model) {
        model.addAttribute("customers", customerService.listCustomers());
        if (!model.containsAttribute("customerRequest")) {
            model.addAttribute("customerRequest", new CustomerRequest());
        }
        return "customers/list";
    }

    @PostMapping
    public String createCustomer(
            @Valid @ModelAttribute("customerRequest") CustomerRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("customers", customerService.listCustomers());
            return "customers/list";
        }
        customerService.createCustomer(request);
        redirectAttributes.addFlashAttribute("successMessage", "Customer added successfully.");
        return "redirect:/customers";
    }

    @PostMapping("/{id}/edit")
    public String updateCustomer(
            @PathVariable Long id,
            @Valid @ModelAttribute("editCustomerRequest") CustomerRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid customer details.");
            return "redirect:/customers";
        }
        customerService.updateCustomer(id, request);
        redirectAttributes.addFlashAttribute("successMessage", "Customer updated successfully.");
        return "redirect:/customers";
    }

    @PostMapping("/{id}/delete")
    public String deleteCustomer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        customerService.deleteCustomer(id);
        redirectAttributes.addFlashAttribute("successMessage", "Customer deleted.");
        return "redirect:/customers";
    }
}
