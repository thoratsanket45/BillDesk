package com.billdesk.service;

import com.billdesk.model.BusinessType;
import com.billdesk.model.Item;
import com.billdesk.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class StarterItemService {

    private final ItemRepository itemRepository;

    public StarterItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @Transactional
    public void preloadStarterItems(Long businessId, BusinessType businessType, BigDecimal defaultGst) {
        List<Item> starters = switch (businessType) {
            case HOTEL -> List.of(
                    buildItem(businessId, "Room per night (Standard)", "2000.00", "12.00"),
                    buildItem(businessId, "Breakfast", "180.00", "5.00"),
                    buildItem(businessId, "Dinner", "350.00", "5.00"),
                    buildItem(businessId, "Laundry Service", "120.00", "18.00")
            );
            case RESTAURANT -> List.of(
                    buildItem(businessId, "Veg Thali", "180.00", "5.00"),
                    buildItem(businessId, "Masala Tea", "30.00", "5.00"),
                    buildItem(businessId, "Paneer Butter Masala", "260.00", "5.00"),
                    buildItem(businessId, "Butter Naan", "45.00", "5.00")
            );
            case GENERAL_STORE -> List.of(
                    buildItem(businessId, "Rice (1 kg)", "70.00", "0.00"),
                    buildItem(businessId, "Cooking Oil (1 L)", "155.00", "5.00"),
                    buildItem(businessId, "Sugar (1 kg)", "48.00", "5.00"),
                    buildItem(businessId, "Bath Soap", "40.00", "18.00")
            );
            case SALON -> List.of(
                    buildItem(businessId, "Haircut", "250.00", "18.00"),
                    buildItem(businessId, "Facial", "900.00", "18.00"),
                    buildItem(businessId, "Beard Trim", "150.00", "18.00"),
                    buildItem(businessId, "Hair Spa", "700.00", "18.00")
            );
            case MEDICAL_SHOP -> List.of(
                    buildItem(businessId, "Paracetamol Strip (10 Tabs)", "30.00", "12.00"),
                    buildItem(businessId, "Cough Syrup (100 ml)", "95.00", "12.00"),
                    buildItem(businessId, "Bandage & Antiseptic", "60.00", "12.00"),
                    buildItem(businessId, "Vitamin C Tablets", "120.00", "12.00")
            );
            case OTHER -> List.of(
                    buildItem(businessId, "Standard Service", "500.00", defaultGst.toPlainString()),
                    buildItem(businessId, "Consultation Fee", "300.00", defaultGst.toPlainString())
            );
        };

        itemRepository.saveAll(starters);
    }

    private Item buildItem(Long businessId, String name, String price, String gstPercent) {
        Item item = new Item();
        item.setBusinessId(businessId);
        item.setName(name);
        item.setPrice(new BigDecimal(price));
        item.setGstPercent(new BigDecimal(gstPercent));
        item.setActive(true);
        return item;
    }
}
