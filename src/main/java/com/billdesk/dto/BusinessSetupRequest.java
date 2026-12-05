package com.billdesk.dto;

import com.billdesk.model.BusinessType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class BusinessSetupRequest {

    @NotBlank(message = "Business name is required")
    @Size(max = 150)
    private String name;

    @NotNull(message = "Business type is required")
    private BusinessType businessType;

    @NotBlank(message = "Owner name is required")
    @Size(max = 120)
    private String ownerName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Enter a valid phone number")
    private String phone;

    @NotBlank(message = "Business address is required")
    @Size(max = 500)
    private String address;

    @Pattern(regexp = "^$|^([0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1})$",
            message = "Enter a valid 15-character GSTIN or leave blank")
    private String gstin;

    @NotNull(message = "Default GST % is required")
    @DecimalMin(value = "0.00", message = "GST % cannot be negative")
    @DecimalMax(value = "100.00", message = "GST % cannot exceed 100")
    private BigDecimal defaultGstPercent = new BigDecimal("5.00");

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BusinessType getBusinessType() { return businessType; }
    public void setBusinessType(BusinessType businessType) { this.businessType = businessType; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getGstin() { return gstin; }
    public void setGstin(String gstin) { this.gstin = gstin; }

    public BigDecimal getDefaultGstPercent() { return defaultGstPercent; }
    public void setDefaultGstPercent(BigDecimal defaultGstPercent) { this.defaultGstPercent = defaultGstPercent; }
}
