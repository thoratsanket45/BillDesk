package com.billdesk.integration;

import com.billdesk.model.*;
import com.billdesk.repository.*;
import com.billdesk.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TenantIsolationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private BusinessRepository businessRepository;
    @Autowired private AppUserRepository userRepository;
    @Autowired private SubscriptionRepository subscriptionRepository;
    @Autowired private ItemRepository itemRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private BillRepository billRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private CustomUserDetails tenantBUser;
    private Long tenantABillId;
    private Long tenantAItemId;
    private Long tenantACustomerId;

    @BeforeEach
    void setUp() {
        billRepository.deleteAll();
        customerRepository.deleteAll();
        itemRepository.deleteAll();
        subscriptionRepository.deleteAll();
        userRepository.deleteAll();
        businessRepository.deleteAll();

        Business bizA = createBusiness("Shauryawada Hotel", BusinessType.HOTEL);
        Business bizB = createBusiness("Royal Salon", BusinessType.SALON);

        createActiveSubscription(bizA.getId());
        createActiveSubscription(bizB.getId());

        AppUser userA = createOwner("ownerA@hotel.test", "Owner A", bizA.getId());
        AppUser userB = createOwner("ownerB@salon.test", "Owner B", bizB.getId());
        tenantBUser = new CustomUserDetails(userB);

        Item itemA = new Item();
        itemA.setBusinessId(bizA.getId());
        itemA.setName("Secret Hotel Suite");
        itemA.setPrice(new BigDecimal("5000.00"));
        itemA.setGstPercent(new BigDecimal("12.00"));
        itemA = itemRepository.save(itemA);
        tenantAItemId = itemA.getId();

        Customer custA = new Customer();
        custA.setBusinessId(bizA.getId());
        custA.setName("Secret VIP Guest");
        custA.setPhone("9999900000");
        custA = customerRepository.save(custA);
        tenantACustomerId = custA.getId();

        Bill billA = new Bill();
        billA.setBusinessId(bizA.getId());
        billA.setCustomerId(custA.getId());
        billA.setCustomerName(custA.getName());
        billA.setCustomerPhone(custA.getPhone());
        billA.setBillSequence(1L);
        billA.setBillNumber("0001");
        billA.setBillDate(LocalDate.now());
        billA.setSubtotal(new BigDecimal("5000.00"));
        billA.setDiscountAmount(BigDecimal.ZERO);
        billA.setTaxAmount(new BigDecimal("600.00"));
        billA.setTotalAmount(new BigDecimal("5600.00"));
        billA.setCreatedByUserId(userA.getId());
        billA = billRepository.save(billA);
        tenantABillId = billA.getId();
    }

    @Test
    void tenantBCannotViewOrDownloadTenantABill() throws Exception {
        mockMvc.perform(get("/bills/" + tenantABillId).with(user(tenantBUser)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/bills/" + tenantABillId + "/pdf").with(user(tenantBUser)))
                .andExpect(status().isNotFound());
    }

    @Test
    void tenantBListDoesNotContainTenantAData() throws Exception {
        mockMvc.perform(get("/bills").with(user(tenantBUser)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Secret VIP Guest"))));
    }

    @Test
    void tenantBCannotModifyOrDeleteTenantAItemOrCustomer() throws Exception {
        mockMvc.perform(post("/items/" + tenantAItemId + "/delete")
                        .with(user(tenantBUser))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/customers/" + tenantACustomerId + "/delete")
                        .with(user(tenantBUser))
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void businessOwnerCannotAccessAdminPanel() throws Exception {
        mockMvc.perform(get("/admin").with(user(tenantBUser)))
                .andExpect(status().isForbidden());
    }

    private Business createBusiness(String name, BusinessType type) {
        Business b = new Business();
        b.setName(name);
        b.setBusinessType(type);
        b.setOwnerName("Owner");
        b.setPhone("9876543210");
        b.setAddress("123 Main Street");
        b.setDefaultGstPercent(new BigDecimal("5.00"));
        return businessRepository.save(b);
    }

    private void createActiveSubscription(Long businessId) {
        Subscription s = new Subscription();
        s.setBusinessId(businessId);
        s.setStatus(SubscriptionStatus.ACTIVE);
        s.setStartsAt(Instant.now().minus(1, ChronoUnit.DAYS));
        s.setEndsAt(Instant.now().plus(29, ChronoUnit.DAYS));
        subscriptionRepository.save(s);
    }

    private AppUser createOwner(String email, String fullName, Long businessId) {
        AppUser u = new AppUser();
        u.setEmail(email);
        u.setFullName(fullName);
        u.setPasswordHash(passwordEncoder.encode("Password123!"));
        u.setRole(UserRole.OWNER);
        u.setBusinessId(businessId);
        u.setEnabled(true);
        return userRepository.save(u);
    }
}
