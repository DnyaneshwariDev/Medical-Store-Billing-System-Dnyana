package com.medical.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.medical.entity.BillItem;

public interface BillItemRepository
extends JpaRepository<BillItem, Long> {
	@Query("""
			select coalesce(sum(b.quantity),0)
			from BillItem b
			where b.medicine.id=:medicineId
			""")
			Integer getSaleQty(Long medicineId);

	@Query("""
			SELECT COALESCE(SUM(item.quantity), 0)
			FROM BillItem item
			WHERE item.bill.id = :billId AND item.medicine.id = :medicineId
			""")
	Long sumSoldQuantityByBillAndMedicine(
			@Param("billId") Long billId,
			@Param("medicineId") Long medicineId);

	@Query("""
			SELECT COALESCE(SUM(
			    CASE
			        WHEN m.id IS NULL THEN COALESCE(bi.amount, 0.0)
			        ELSE COALESCE(m.purchasePrice, 0.0) * COALESCE(bi.quantity, 0)
			    END
			), 0.0)
			FROM BillItem bi
			JOIN bi.bill b
			LEFT JOIN bi.medicine m
			WHERE b.billDate >= :start AND b.billDate < :end
			""")
	Double sumCostByBillDateBetween(
			@Param("start") LocalDateTime start,
			@Param("end") LocalDateTime end);

	@Query(value = """
			WITH sold AS (
			    SELECT bi.medicine_id,
			           m.medicine_name,
			           SUM(bi.quantity) AS sold_quantity
			    FROM bill_items bi
			    JOIN medicines m ON m.id = bi.medicine_id
			    GROUP BY bi.medicine_id, m.medicine_name
			),
			returned AS (
			    SELECT item.medicine_id,
			           SUM(item.quantity) AS returned_quantity
			    FROM sale_return_items item
			    GROUP BY item.medicine_id
			)
			SELECT sold.medicine_name AS "medicineName",
			       GREATEST(
			           sold.sold_quantity - COALESCE(returned.returned_quantity, 0),
			           0
			       ) AS "saleQuantity"
			FROM sold
			LEFT JOIN returned ON returned.medicine_id = sold.medicine_id
			WHERE sold.sold_quantity - COALESCE(returned.returned_quantity, 0) > 0
			ORDER BY "saleQuantity" DESC, sold.medicine_name ASC
			""", nativeQuery = true)
	List<TopMedicineProjection> findTopSellingMedicines(Pageable pageable);

	interface TopMedicineProjection {
		String getMedicineName();
		Long getSaleQuantity();
	}

	List<BillItem> findByBillId(Long billId);
}