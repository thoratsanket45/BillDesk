package com.billdesk.service;

import com.billdesk.dto.CustomerRequest;
import com.billdesk.exception.ResourceNotFoundException;
import com.billdesk.model.Customer;
import com.billdesk.repository.CustomerRepository;
import com.billdesk.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final TenantContext tenantContext;

    public CustomerService(CustomerRepository customerRepository, TenantContext tenantContext) {
        this.customerRepository = customerRepository;
        this.tenantContext = tenantContext;
    }

    @Transactional(readOnly = true)
    public List<Customer> listCustomers() {
        Long businessId = tenantContext.requireBusinessId();
        return customerRepository.findAllByBusinessIdOrderByNameAsc(businessId);
    }

    @Transactional(readOnly = true)
    public Customer getCustomer(Long id) {
        Long businessId = tenantContext.requireBusinessId();
        return customerRepository.findByIdAndBusinessId(id, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    @Transactional
    public Customer createCustomer(CustomerRequest request) {
        Long businessId = tenantContext.requireBusinessId();
        Customer customer = new Customer();
        customer.setBusinessId(businessId);
        customer.setName(request.getName().trim());
        customer.setPhone(request.getPhone().trim());
        return customerRepository.save(customer);
    }

    @Transactional
    public Customer updateCustomer(Long id, CustomerRequest request) {
        Customer customer = getCustomer(id);
        customer.setName(request.getName().trim());
        customer.setPhone(request.getPhone().trim());
        return customerRepository.save(customer);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = getCustomer(id);
        customerRepository.delete(customer);
    }
}
