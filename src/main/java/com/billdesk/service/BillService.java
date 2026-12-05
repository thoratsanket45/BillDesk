package com.billdesk.service;

import com.billdesk.dto.BillCreateRequest;
import com.billdesk.dto.BillLineRequest;
import com.billdesk.exception.BusinessValidationException;
import com.billdesk.exception.ResourceNotFoundException;
import com.billdesk.model.Bill;
import com.billdesk.model.BillLine;
import com.billdesk.model.Business;
import com.billdesk.model.Customer;
import com.billdesk.repository.BillRepository;
import com.billdesk.repository.BusinessRepository;
import com.billdesk.repository.CustomerRepository;
import com.billdesk.repository.ItemRepository;
import com.billdesk.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class BillService {

    private final BillRepository billRepository;
    private final BusinessRepository businessRepository;
    private final CustomerRepository customerRepository;
    private final ItemRepository itemRepository;
    private final BillCalculationService calculationService;
    private final TenantContext tenantContext;

    public BillService(
            BillRepository billRepository,
            BusinessRepository businessRepository,
            CustomerRepository customerRepository,
            ItemRepository itemRepository,
            BillCalculationService calculationService,
            TenantContext tenantContext) {
        this.billRepository = billRepository;
        this.businessRepository = businessRepository;
        this.customerRepository = customerRepository;
        this.itemRepository = itemRepository;
        this.calculationService = calculationService;
        this.tenantContext = tenantContext;
    }

    @Transactional
    public Bill createBill(BillCreateRequest request) {
        Long businessId = tenantContext.requireBusinessId();
        Long userId = tenantContext.requireUserId();

        Business business = businessRepository.findByIdForUpdate(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));

        String resolvedCustomerName;
        String resolvedCustomerPhone;
        Long resolvedCustomerId = null;

        if (request.getCustomerId() != null) {
            Customer customer = customerRepository.findByIdAndBusinessId(request.getCustomerId(), businessId)
                    .orElseThrow(() -> new ResourceNotFoundException("Selected customer not found"));
            resolvedCustomerId = customer.getId();
            resolvedCustomerName = customer.getName();
            resolvedCustomerPhone = customer.getPhone();
        } else {
            if (!StringUtils.hasText(request.getCustomerName())) {
                throw new BusinessValidationException("Please select a customer or enter a walk-in customer name");
            }
            resolvedCustomerName = request.getCustomerName().trim();
            resolvedCustomerPhone = StringUtils.hasText(request.getCustomerPhone())
                    ? request.getCustomerPhone().trim()
                    : null;
        }

        for (BillLineRequest lineReq : request.getLines()) {
            if (lineReq.getItemId() != null) {
                itemRepository.findByIdAndBusinessId(lineReq.getItemId(), businessId)
                        .orElseThrow(() -> new ResourceNotFoundException("Selected item not found"));
            }
        }

        BillCalculationService.CalculatedBill calculated =
                calculationService.calculate(request.getLines(), request.getDiscountAmount());

        long sequence = business.getNextBillSeq();
        business.setNextBillSeq(sequence + 1);
        businessRepository.save(business);

        Bill bill = new Bill();
        bill.setBusinessId(businessId);
        bill.setCustomerId(resolvedCustomerId);
        bill.setCustomerName(resolvedCustomerName);
        bill.setCustomerPhone(resolvedCustomerPhone);
        bill.setBillSequence(sequence);
        bill.setBillNumber(String.format("%04d", sequence));
        bill.setBillDate(request.getBillDate() != null ? request.getBillDate() : LocalDate.now());
        bill.setSubtotal(calculated.subtotal());
        bill.setDiscountAmount(calculated.discountAmount());
        bill.setTaxAmount(calculated.taxAmount());
        bill.setTotalAmount(calculated.totalAmount());
        bill.setNotes(StringUtils.hasText(request.getNotes()) ? request.getNotes().trim() : null);
        bill.setCreatedByUserId(userId);

        for (BillCalculationService.CalculatedLine calcLine : calculated.lines()) {
            BillLine line = new BillLine();
            line.setItemId(calcLine.itemId());
            line.setDescription(calcLine.description());
            line.setQuantity(calcLine.quantity());
            line.setUnitPrice(calcLine.unitPrice());
            line.setGstPercent(calcLine.gstPercent());
            line.setLineSubtotal(calcLine.lineSubtotal());
            line.setLineTax(calcLine.lineTax());
            line.setLineTotal(calcLine.lineTotal());
            bill.addLine(line);
        }

        return billRepository.save(bill);
    }

    @Transactional(readOnly = true)
    public List<Bill> searchBills(LocalDate fromDate, LocalDate toDate, Long customerId) {
        Long businessId = tenantContext.requireBusinessId();
        return billRepository.searchBills(businessId, fromDate, toDate, customerId);
    }

    @Transactional(readOnly = true)
    public BigDecimal getCurrentMonthTotal() {
        Long businessId = tenantContext.requireBusinessId();
        LocalDate now = LocalDate.now();
        return billRepository.sumTotalAmountByBusinessIdAndDateRange(
                businessId,
                now.withDayOfMonth(1),
                now.withDayOfMonth(now.lengthOfMonth())
        );
    }

    @Transactional(readOnly = true)
    public Bill getBill(Long billId) {
        Long businessId = tenantContext.requireBusinessId();
        return billRepository.findByIdAndBusinessId(billId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));
    }
}
