package com.medical.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.medical.entity.Purchase;

public interface PurchaseRepository
        extends JpaRepository<Purchase, Long> {

    boolean existsBySupplier_IdAndInvoiceNoAndItems_Medicine_Id(
            Long supplierId, String invoiceNo, Long medicineId);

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
            ),
            returns_by_purchase AS (
                SELECT purchase_id, SUM(amount) AS amount
                FROM attributed_returns
                GROUP BY purchase_id
            )
            SELECT COALESCE(SUM(GREATEST(
                       COALESCE(purchase.total_amount, 0) - COALESCE(returns_by_purchase.amount, 0),
                       0
                   )), 0)
            FROM purchases purchase
            LEFT JOIN returns_by_purchase
              ON returns_by_purchase.purchase_id = purchase.id
            WHERE purchase.purchase_date = :purchaseDate
            """, nativeQuery = true)
    Double sumNetTotalAmountByPurchaseDate(
            @Param("purchaseDate") LocalDate purchaseDate);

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
            ),
            returns_by_purchase AS (
                SELECT purchase_id, SUM(amount) AS amount
                FROM attributed_returns
                GROUP BY purchase_id
            )
            SELECT EXTRACT(MONTH FROM purchase.purchase_date)::integer AS month,
                   COALESCE(SUM(GREATEST(
                       COALESCE(purchase.total_amount, 0) - COALESCE(returns_by_purchase.amount, 0),
                       0
                   )), 0) AS total
            FROM purchases purchase
            LEFT JOIN returns_by_purchase
              ON returns_by_purchase.purchase_id = purchase.id
            WHERE purchase.purchase_date IS NOT NULL
            GROUP BY EXTRACT(MONTH FROM purchase.purchase_date)
            """, nativeQuery = true)
    List<Object[]> sumNetTotalAmountByMonth();

    @Query("""
            SELECT p.id AS id,
                   p.invoiceNo AS invoiceNo,
                   s.supplierName AS supplierName,
                   p.purchaseDate AS purchaseDate,
                   p.totalAmount AS totalAmount
            FROM Purchase p
            LEFT JOIN p.supplier s
            ORDER BY p.purchaseDate DESC, p.id DESC
            """)
    List<RecentPurchaseProjection> findRecentPurchases(Pageable pageable);

    interface RecentPurchaseProjection {
        Long getId();
        String getInvoiceNo();
        String getSupplierName();
        LocalDate getPurchaseDate();
        Double getTotalAmount();
    }
}