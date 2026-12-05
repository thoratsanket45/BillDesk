package com.billdesk.controller;

import com.billdesk.dto.BillCreateRequest;
import com.billdesk.dto.BillLineRequest;
import com.billdesk.exception.BusinessValidationException;
import com.billdesk.model.Bill;
import com.billdesk.model.Business;
import com.billdesk.service.BillService;
import com.billdesk.service.BusinessService;
import com.billdesk.service.CustomerService;
import com.billdesk.service.ItemService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/bills")
public class BillController {

    private final BillService billService;
    private final BusinessService businessService;
    private final CustomerService customerService;
    private final ItemService itemService;

    public BillController(
            BillService billService,
            BusinessService businessService,
            CustomerService customerService,
            ItemService itemService) {
        this.billService = billService;
        this.businessService = businessService;
        this.customerService = customerService;
        this.itemService = itemService;
    }

    @GetMapping
    public String listBills(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) Long customerId,
            Model model) {
        List<Bill> bills = billService.searchBills(fromDate, toDate, customerId);
        BigDecimal filteredTotal = bills.stream()
                .map(Bill::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("bills", bills);
        model.addAttribute("filteredTotal", filteredTotal);
        model.addAttribute("monthlyTotal", billService.getCurrentMonthTotal());
        model.addAttribute("customers", customerService.listCustomers());
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("selectedCustomerId", customerId);
        return "bills/list";
    }

    @GetMapping("/new")
    public String newBillPage(Model model) {
        BillCreateRequest req = new BillCreateRequest();
        req.getLines().add(new BillLineRequest());
        populateCreateModel(model, req);
        return "bills/create";
    }

    @PostMapping
    public String createBill(
            @Valid @ModelAttribute("billCreateRequest") BillCreateRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateCreateModel(model, request);
            return "bills/create";
        }
        try {
            Bill saved = billService.createBill(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Bill #" + saved.getBillNumber() + " created successfully.");
            return "redirect:/bills/" + saved.getId();
        } catch (BusinessValidationException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateCreateModel(model, request);
            return "bills/create";
        }
    }

    @GetMapping("/{id}")
    public String viewBill(@PathVariable Long id, Model model) {
        Bill bill = billService.getBill(id);
        Business business = businessService.getCurrentBusiness();
        model.addAttribute("bill", bill);
        model.addAttribute("business", business);
        return "bills/view";
    }

    private void populateCreateModel(Model model, BillCreateRequest req) {
        model.addAttribute("billCreateRequest", req);
        model.addAttribute("customers", customerService.listCustomers());
        model.addAttribute("items", itemService.listActiveItems());
        model.addAttribute("business", businessService.getCurrentBusiness());
    }
}
