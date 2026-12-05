package com.billdesk.repository;

import com.billdesk.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    List<Customer> findAllByBusinessIdOrderByNameAsc(Long businessId);

    Optional<Customer> findByIdAndBusinessId(Long id, Long businessId);
}
