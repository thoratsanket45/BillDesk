package com.billdesk.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class ItemRequest {

    @NotBlank(message = "Item name is required")
    @Size(max = 150)
    private String name;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00", message = "Price cannot be negative")
    private BigDecimal price;

    @NotNull(message = "GST % is required")
    @DecimalMin(value = "0.00", message = "GST % cannot be negative")
    @DecimalMax(value = "100.00", message = "GST % cannot exceed 100")
    private BigDecimal gstPercent = BigDecimal.ZERO;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public BigDecimal getGstPercent() { return gstPercent; }
    public void setGstPercent(BigDecimal gstPercent) { this.gstPercent = gstPercent; }
}
