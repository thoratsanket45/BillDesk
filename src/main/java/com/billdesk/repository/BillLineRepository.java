package com.billdesk.repository;

import com.billdesk.model.BillLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BillLineRepository extends JpaRepository<BillLine, Long> {

    List<BillLine> findAllByBillIdAndBusinessIdOrderByIdAsc(Long billId, Long businessId);
}
