package com.medical.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.medical.entity.PurchaseReturn;

public interface PurchaseReturnRepository
extends JpaRepository<PurchaseReturn,Long>{
	@Query("""
			select coalesce(sum(p.quantity),0)
			from PurchaseReturn p
			where p.medicine.id=:medicineId
			""")
			Integer getReturnQty(Long medicineId);

	@Query(value = """
			WITH attributed_returns AS (
			    SELECT DISTINCT return_record.id AS return_id,
			           return_record.amount,
			           purchase.id AS purchase_id
			    FROM purchase_returns return_record
			    JOIN purchases purchase
			      ON purchase.supplier_id = return_record.supplier_id
			     AND purchase.invoice_no = BTRIM(return_record.invoice_no)
			    WHERE NULLIF(BTRIM(return_record.invoice_no), '') IS NOT NULL
			      AND purchase.id = (
			          SELECT MIN(original_purchase.id)
			          FROM purchases original_purchase
			          WHERE original_purchase.supplier_id = return_record.supplier_id
			            AND original_purchase.invoice_no = BTRIM(return_record.invoice_no)
			      )
			    UNION ALL
			    SELECT DISTINCT return_record.id AS return_id,
			           return_record.amount,
			           purchase.id AS purchase_id
			    FROM purchase_returns return_record
			    JOIN purchase_items purchase_item
			      ON purchase_item.medicine_id = return_record.medicine_id
			    JOIN purchases purchase
			      ON purchase.id = purchase_item.purchase_id
			     AND purchase.supplier_id = return_record.supplier_id
			     AND purchase.purchase_date = return_record.return_date
			    WHERE NULLIF(BTRIM(return_record.invoice_no), '') IS NULL
			      AND purchase.id = (
			          SELECT MIN(original_purchase.id)
			          FROM purchases original_purchase
			          JOIN purchase_items original_item
			            ON original_item.purchase_id = original_purchase.id
			          WHERE original_purchase.supplier_id = return_record.supplier_id
			            AND original_purchase.purchase_date = return_record.return_date
			            AND original_item.medicine_id = return_record.medicine_id
			      )
			)
			SELECT COALESCE(SUM(amount), 0)
			FROM attributed_returns
			WHERE purchase_id = :purchaseId
			""", nativeQuery = true)
	Double sumAmountAttributedToPurchase(@Param("purchaseId") Long purchaseId);
}