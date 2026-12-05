package com.billdesk.controller;

import com.billdesk.dto.ItemRequest;
import com.billdesk.model.Item;
import com.billdesk.service.ItemService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping
    public String listItems(Model model) {
        model.addAttribute("items", itemService.listActiveItems());
        if (!model.containsAttribute("itemRequest")) {
            model.addAttribute("itemRequest", new ItemRequest());
        }
        return "items/list";
    }

    @PostMapping
    public String createItem(
            @Valid @ModelAttribute("itemRequest") ItemRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("items", itemService.listActiveItems());
            return "items/list";
        }
        itemService.createItem(request);
        redirectAttributes.addFlashAttribute("successMessage", "Item added successfully.");
        return "redirect:/items";
    }

    @PostMapping("/{id}/edit")
    public String updateItem(
            @PathVariable Long id,
            @Valid @ModelAttribute("editItemRequest") ItemRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid item details.");
            return "redirect:/items";
        }
        itemService.updateItem(id, request);
        redirectAttributes.addFlashAttribute("successMessage", "Item updated successfully.");
        return "redirect:/items";
    }

    @PostMapping("/{id}/delete")
    public String deleteItem(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        itemService.deleteItem(id);
        redirectAttributes.addFlashAttribute("successMessage", "Item deleted.");
        return "redirect:/items";
    }
}
