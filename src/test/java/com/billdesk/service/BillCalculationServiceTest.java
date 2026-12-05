package com.billdesk.service;

import com.billdesk.dto.BillLineRequest;
import com.billdesk.exception.BusinessValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BillCalculationServiceTest {

    private final BillCalculationService service = new BillCalculationService();

    @Test
    void calculatesLineTotalsAndGstWithoutDiscount() {
        BillLineRequest line1 = new BillLineRequest();
        line1.setDescription("Room per night");
        line1.setQuantity(new BigDecimal("2"));
        line1.setUnitPrice(new BigDecimal("2000.00"));
        line1.setGstPercent(new BigDecimal("12.00"));

        BillLineRequest line2 = new BillLineRequest();
        line2.setDescription("Breakfast");
        line2.setQuantity(new BigDecimal("2"));
        line2.setUnitPrice(new BigDecimal("150.00"));
        line2.setGstPercent(new BigDecimal("5.00"));

        BillCalculationService.CalculatedBill result = service.calculate(List.of(line1, line2), BigDecimal.ZERO);

        assertThat(result.subtotal()).isEqualByComparingTo("4300.00");
        assertThat(result.discountAmount()).isEqualByComparingTo("0.00");
        // 4000 * 12% = 480.00; 300 * 5% = 15.00 -> total tax 495.00
        assertThat(result.taxAmount()).isEqualByComparingTo("495.00");
        assertThat(result.totalAmount()).isEqualByComparingTo("4795.00");
    }

    @Test
    void appliesDiscountBeforeGstProportionally() {
        BillLineRequest line = new BillLineRequest();
        line.setDescription("Haircut");
        line.setQuantity(new BigDecimal("1"));
        line.setUnitPrice(new BigDecimal("1000.00"));
        line.setGstPercent(new BigDecimal("18.00"));

        BillCalculationService.CalculatedBill result = service.calculate(List.of(line), new BigDecimal("200.00"));

        assertThat(result.subtotal()).isEqualByComparingTo("1000.00");
        assertThat(result.discountAmount()).isEqualByComparingTo("200.00");
        // Taxable = 800.00; 18% GST = 144.00; Total = 944.00
        assertThat(result.taxAmount()).isEqualByComparingTo("144.00");
        assertThat(result.totalAmount()).isEqualByComparingTo("944.00");
    }

    @Test
    void rejectsDiscountExceedingSubtotal() {
        BillLineRequest line = new BillLineRequest();
        line.setDescription("Tea");
        line.setQuantity(new BigDecimal("1"));
        line.setUnitPrice(new BigDecimal("30.00"));
        line.setGstPercent(new BigDecimal("5.00"));

        assertThatThrownBy(() -> service.calculate(List.of(line), new BigDecimal("50.00")))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("exceed");
    }

    @Test
    void rejectsEmptyLines() {
        assertThatThrownBy(() -> service.calculate(List.of(), BigDecimal.ZERO))
                .isInstanceOf(BusinessValidationException.class);
    }
}
