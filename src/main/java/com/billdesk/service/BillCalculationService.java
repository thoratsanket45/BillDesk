package com.billdesk.service;

import com.billdesk.dto.BillLineRequest;
import com.billdesk.exception.BusinessValidationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class BillCalculationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public record CalculatedLine(
            Long itemId,
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal gstPercent,
            BigDecimal lineSubtotal,
            BigDecimal lineTax,
            BigDecimal lineTotal
    ) {}

    public record CalculatedBill(
            List<CalculatedLine> lines,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount
    ) {}

    public CalculatedBill calculate(List<BillLineRequest> lineRequests, BigDecimal discountInput) {
        if (lineRequests == null || lineRequests.isEmpty()) {
            throw new BusinessValidationException("At least one bill line is required");
        }

        BigDecimal discount = discountInput == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : discountInput.setScale(2, RoundingMode.HALF_UP);

        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("Discount cannot be negative");
        }

        List<BigDecimal> lineSubtotals = new ArrayList<>(lineRequests.size());
        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (BillLineRequest req : lineRequests) {
            BigDecimal qty = req.getQuantity().setScale(2, RoundingMode.HALF_UP);
            BigDecimal price = req.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessValidationException("Quantity must be greater than 0");
            }
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessValidationException("Unit price cannot be negative");
            }
            BigDecimal lineSub = price.multiply(qty).setScale(2, RoundingMode.HALF_UP);
            lineSubtotals.add(lineSub);
            subtotal = subtotal.add(lineSub);
        }

        if (discount.compareTo(subtotal) > 0) {
            throw new BusinessValidationException("Discount cannot exceed bill subtotal");
        }

        List<CalculatedLine> calculatedLines = new ArrayList<>(lineRequests.size());
        BigDecimal remainingDiscount = discount;
        BigDecimal totalTax = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (int i = 0; i < lineRequests.size(); i++) {
            BillLineRequest req = lineRequests.get(i);
            BigDecimal lineSub = lineSubtotals.get(i);

            BigDecimal lineDiscount;
            if (discount.compareTo(BigDecimal.ZERO) == 0 || subtotal.compareTo(BigDecimal.ZERO) == 0) {
                lineDiscount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else if (i == lineRequests.size() - 1) {
                lineDiscount = remainingDiscount;
            } else {
                lineDiscount = discount.multiply(lineSub)
                        .divide(subtotal, 2, RoundingMode.HALF_UP);
                if (lineDiscount.compareTo(remainingDiscount) > 0) {
                    lineDiscount = remainingDiscount;
                }
                remainingDiscount = remainingDiscount.subtract(lineDiscount);
            }

            BigDecimal taxableValue = lineSub.subtract(lineDiscount);
            BigDecimal gstPct = req.getGstPercent().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTax = taxableValue.multiply(gstPct)
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = taxableValue.add(lineTax).setScale(2, RoundingMode.HALF_UP);

            totalTax = totalTax.add(lineTax);

            calculatedLines.add(new CalculatedLine(
                    req.getItemId(),
                    req.getDescription().trim(),
                    req.getQuantity().setScale(2, RoundingMode.HALF_UP),
                    req.getUnitPrice().setScale(2, RoundingMode.HALF_UP),
                    gstPct,
                    lineSub,
                    lineTax,
                    lineTotal
            ));
        }

        BigDecimal totalAmount = subtotal.subtract(discount).add(totalTax).setScale(2, RoundingMode.HALF_UP);
        return new CalculatedBill(calculatedLines, subtotal, discount, totalTax, totalAmount);
    }
}
