package com.billdesk.repository;

import com.billdesk.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findAllByBusinessIdAndActiveTrueOrderByNameAsc(Long businessId);

    Optional<Item> findByIdAndBusinessId(Long id, Long businessId);
}
