package com.billdesk.repository;

import com.billdesk.model.Bill;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {

    @EntityGraph(attributePaths = "lines")
    Optional<Bill> findByIdAndBusinessId(Long id, Long businessId);

    @Query("""
        SELECT b FROM Bill b
        WHERE b.businessId = :businessId
          AND (:fromDate IS NULL OR b.billDate >= :fromDate)
          AND (:toDate IS NULL OR b.billDate <= :toDate)
          AND (:customerId IS NULL OR b.customerId = :customerId)
        ORDER BY b.billDate DESC, b.billSequence DESC
        """)
    List<Bill> searchBills(
            @Param("businessId") Long businessId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("customerId") Long customerId
    );

    long countByBusinessIdAndBillDate(Long businessId, LocalDate billDate);

    @Query("""
        SELECT COALESCE(SUM(b.totalAmount), 0)
        FROM Bill b
        WHERE b.businessId = :businessId
          AND b.billDate >= :startDate
          AND b.billDate <= :endDate
        """)
    BigDecimal sumTotalAmountByBusinessIdAndDateRange(
            @Param("businessId") Long businessId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
