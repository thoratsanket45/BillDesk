package com.billdesk.service;

import com.billdesk.dto.ItemRequest;
import com.billdesk.exception.ResourceNotFoundException;
import com.billdesk.model.Item;
import com.billdesk.repository.ItemRepository;
import com.billdesk.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ItemService {

    private final ItemRepository itemRepository;
    private final TenantContext tenantContext;

    public ItemService(ItemRepository itemRepository, TenantContext tenantContext) {
        this.itemRepository = itemRepository;
        this.tenantContext = tenantContext;
    }

    @Transactional(readOnly = true)
    public List<Item> listActiveItems() {
        Long businessId = tenantContext.requireBusinessId();
        return itemRepository.findAllByBusinessIdAndActiveTrueOrderByNameAsc(businessId);
    }

    @Transactional(readOnly = true)
    public Item getItem(Long id) {
        Long businessId = tenantContext.requireBusinessId();
        return itemRepository.findByIdAndBusinessId(id, businessId)
                .filter(Item::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
    }

    @Transactional
    public Item createItem(ItemRequest request) {
        Long businessId = tenantContext.requireBusinessId();
        Item item = new Item();
        item.setBusinessId(businessId);
        item.setName(request.getName().trim());
        item.setPrice(request.getPrice());
        item.setGstPercent(request.getGstPercent());
        item.setActive(true);
        return itemRepository.save(item);
    }

    @Transactional
    public Item updateItem(Long id, ItemRequest request) {
        Item item = getItem(id);
        item.setName(request.getName().trim());
        item.setPrice(request.getPrice());
        item.setGstPercent(request.getGstPercent());
        return itemRepository.save(item);
    }

    @Transactional
    public void deleteItem(Long id) {
        Item item = getItem(id);
        item.setActive(false);
        itemRepository.save(item);
    }
}
