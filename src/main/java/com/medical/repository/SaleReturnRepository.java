package com.medical.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.medical.entity.SaleReturn;

public interface SaleReturnRepository
extends JpaRepository<SaleReturn,Long>{
	@Query("""
			select coalesce(sum(s.quantity),0)
			from SaleReturn s
			where s.medicine.id=:medicineId
			""")
			Integer getReturnQty(Long medicineId);

	@Query("""
			SELECT COALESCE(SUM(item.quantity), 0)
			FROM SaleReturnItem item
			JOIN item.saleReturn saleReturn
			WHERE saleReturn.billId = :billId AND item.medicine.id = :medicineId
			""")
	Long sumReturnedQuantityByBillAndMedicine(
			@Param("billId") Long billId,
			@Param("medicineId") Long medicineId);

	@Query("""
			SELECT saleReturn.billId, COALESCE(SUM(item.amount), 0.0)
			FROM SaleReturnItem item
			JOIN item.saleReturn saleReturn
			WHERE saleReturn.billId IN :billIds
			GROUP BY saleReturn.billId
			""")
	List<Object[]> sumAmountByBillIds(@Param("billIds") List<Long> billIds);

	@Query(value = """
			SELECT COALESCE(SUM(item.amount), 0.0)
			FROM sale_return_items item
			JOIN sale_returns sale_return
			    ON sale_return.id = item.sale_return_id
			JOIN bills bill ON bill.id = sale_return.bill_id
			WHERE bill.bill_date >= :start AND bill.bill_date < :end
			""", nativeQuery = true)
	Double sumAmountByBillDateBetween(
			@Param("start") LocalDateTime start,
			@Param("end") LocalDateTime end);

	@Query(value = """
			SELECT EXTRACT(MONTH FROM bill.bill_date)::integer AS month,
			       COALESCE(SUM(item.amount), 0) AS total
			FROM sale_returns sale_return
			JOIN sale_return_items item ON item.sale_return_id = sale_return.id
			JOIN bills bill ON bill.id = sale_return.bill_id
			WHERE bill.bill_date IS NOT NULL
			GROUP BY EXTRACT(MONTH FROM bill.bill_date)
			""", nativeQuery = true)
	List<Object[]> sumAmountByBillMonth();

	@Query(value = """
			SELECT COALESCE(SUM(
			    COALESCE(medicine.purchase_price, 0.0) * COALESCE(item.quantity, 0)
			), 0.0)
			FROM sale_return_items item
			JOIN sale_returns sale_return
			    ON sale_return.id = item.sale_return_id
			JOIN bills bill ON bill.id = sale_return.bill_id
			LEFT JOIN medicines medicine ON medicine.id = item.medicine_id
			WHERE bill.bill_date >= :start AND bill.bill_date < :end
			""", nativeQuery = true)
	Double sumCostByBillDateBetween(
			@Param("start") LocalDateTime start,
			@Param("end") LocalDateTime end);
}