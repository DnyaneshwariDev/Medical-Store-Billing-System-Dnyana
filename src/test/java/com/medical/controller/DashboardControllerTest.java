package com.medical.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.medical.repository.BillItemRepository;
import com.medical.repository.BillRepository;
import com.medical.repository.BillRepository.RecentBillProjection;
import com.medical.repository.MedicineRepository;
import com.medical.repository.PurchaseRepository;
import com.medical.repository.PurchaseReturnRepository;
import com.medical.repository.PurchaseRepository.RecentPurchaseProjection;
import com.medical.repository.SaleReturnRepository;
import com.medical.repository.SupplierRepository;
import com.medical.repository.CustomerRepository;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

	@Mock
	private MedicineRepository medicineRepo;
	@Mock
	private BillRepository billRepo;
	@Mock
	private BillItemRepository billItemRepo;
	@Mock
	private PurchaseRepository purchaseRepo;
	@Mock
	private PurchaseReturnRepository purchaseReturnRepo;
	@Mock
	private SupplierRepository supplierRepository;
	@Mock
	private CustomerRepository customerRepository;
	@Mock
	private SaleReturnRepository saleReturnRepo;

	@InjectMocks
	private DashboardController dashboardController;

	@Test
	void inventoryGraphHandlesNestedCounts() {
		when(medicineRepo.getInventoryCounts())
				.thenReturn(new Object[] { new Object[] { 100L, 2L, 3L, 95L } });

		Map<String, Integer> counts = dashboardController.inventoryGraph();

		assertEquals(95, counts.get("available"));
		assertEquals(3, counts.get("lowStock"));
		assertEquals(2, counts.get("outOfStock"));
	}

	@Test
	void inventoryGraphDefaultsMissingAndNullCountsToZero() {
		when(medicineRepo.getInventoryCounts())
				.thenReturn(new Object[] { 100L, null, 3L, 95L });

		Map<String, Integer> counts = dashboardController.inventoryGraph();

		assertEquals(0, counts.get("outOfStock"));
		assertEquals(3, counts.get("lowStock"));
		assertEquals(95, counts.get("available"));
	}

	@Test
	void inventoryGraphDefaultsMissingIndexesToZero() {
		when(medicineRepo.getInventoryCounts()).thenReturn(new Object[] { 100L });

		Map<String, Integer> counts = dashboardController.inventoryGraph();

		assertEquals(0, counts.get("outOfStock"));
		assertEquals(0, counts.get("lowStock"));
		assertEquals(0, counts.get("available"));
	}

	@Test
	void dashboardStatsDeductSaleReturnsAndRestoreReturnedCostToProfit() {
		when(medicineRepo.count()).thenReturn(10L);
		when(medicineRepo.countByQuantityLessThan(1)).thenReturn(2L);
		when(customerRepository.count()).thenReturn(5L);
		when(supplierRepository.count()).thenReturn(3L);
		when(billRepo.countByBillDateGreaterThanEqualAndBillDateLessThan(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(4L);
		when(billRepo.sumTotalAmountByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(100.0);
		when(purchaseRepo.sumNetTotalAmountByPurchaseDate(any(LocalDate.class)))
				.thenReturn(30.0);
		when(billItemRepo.sumCostByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(99.5);
		when(saleReturnRepo.sumAmountByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(20.0);
		when(saleReturnRepo.sumCostByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(19.9);

		Map<String, Object> stats = dashboardController.getDashboard();

		assertEquals(30.0, stats.get("todayPurchase"));
		assertEquals(80.0, stats.get("todaySales"));
		assertEquals(0.4, ((Number) stats.get("todayProfit")).doubleValue(), 0.001);
	}

	@Test
	void dashboardCardsReachZeroWhenTodaysBillIsFullyReturned() {
		when(billRepo.sumTotalAmountByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(100.0);
		when(purchaseRepo.sumNetTotalAmountByPurchaseDate(any(LocalDate.class)))
				.thenReturn(0.0);
		when(billItemRepo.sumCostByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(60.0);
		when(saleReturnRepo.sumAmountByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(100.0);
		when(saleReturnRepo.sumCostByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(60.0);

		Map<String, Object> stats = dashboardController.getDashboard();

		assertEquals(0.0, stats.get("todaySales"));
		assertEquals(0.0, stats.get("todayProfit"));
	}

	@Test
	void dashboardPurchaseCardReachesZeroWhenTodaysPurchaseIsFullyReturned() {
		when(billRepo.sumTotalAmountByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(0.0);
		when(purchaseRepo.sumNetTotalAmountByPurchaseDate(any(LocalDate.class)))
				.thenReturn(0.0);
		when(billItemRepo.sumCostByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(0.0);
		when(saleReturnRepo.sumAmountByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(0.0);
		when(saleReturnRepo.sumCostByBillDateBetween(
				any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(0.0);

		Map<String, Object> stats = dashboardController.getDashboard();

		assertEquals(0.0, stats.get("todayPurchase"));
	}

	@Test
	void salesGraphSubtractsReturnsFromTheirReturnMonth() {
		when(billRepo.sumTotalAmountByMonth())
				.thenReturn(java.util.Collections.singletonList(
						new Object[] { 3, 500.0 }));
		when(saleReturnRepo.sumAmountByBillMonth())
				.thenReturn(java.util.Arrays.asList(new Object[][] {
						{ 3, 125.0 },
						{ 8, 40.0 }
				}));

		List<Double> monthlySales = dashboardController.salesGraph();

		assertEquals(375.0, monthlySales.get(2));
		assertEquals(-40.0, monthlySales.get(7));
		verify(saleReturnRepo).sumAmountByBillMonth();
	}

	@Test
	void purchaseGraphSubtractsReturnsFromTheirOriginalPurchaseMonth() {
		when(purchaseRepo.sumNetTotalAmountByMonth())
				.thenReturn(java.util.Collections.singletonList(
						new Object[] { 4, 180.0 }));

		List<Double> monthlyPurchases = dashboardController.purchaseGraph();

		assertEquals(180.0, monthlyPurchases.get(3));
		verify(purchaseRepo).sumNetTotalAmountByMonth();
	}

	@Test
	void recentBillsShowNetAmountWithoutRemovingBillHistory() {
		RecentBillProjection bill = new RecentBillProjection() {
			@Override
			public Long getId() {
				return 23L;
			}

			@Override
			public LocalDateTime getBillDate() {
				return LocalDateTime.of(2026, 12, 7, 10, 0);
			}

			@Override
			public Double getTotalAmount() {
				return 100.0;
			}

			@Override
			public String getCustomerName() {
				return "Meera Kumari";
			}
		};
		when(billRepo.findRecentBills(org.mockito.ArgumentMatchers.any()))
				.thenReturn(List.of(bill));
		when(saleReturnRepo.sumAmountByBillIds(List.of(23L)))
				.thenReturn(java.util.Collections.singletonList(
						new Object[] { 23L, 25.0 }));

		List<Map<String, Object>> recentBills = dashboardController.recentBills();

		assertEquals(1, recentBills.size());
		assertEquals(23L, recentBills.get(0).get("id"));
		assertEquals(75.0, recentBills.get(0).get("totalAmount"));
	}

	@Test
	void recentPurchasesShowNetAmountAndNeverGoBelowZero() {
		RecentPurchaseProjection purchase = new RecentPurchaseProjection() {
			@Override
			public Long getId() {
				return 42L;
			}

			@Override
			public String getInvoiceNo() {
				return "1234";
			}

			@Override
			public String getSupplierName() {
				return "Supplier";
			}

			@Override
			public LocalDate getPurchaseDate() {
				return LocalDate.of(2026, 12, 7);
			}

			@Override
			public Double getTotalAmount() {
				return 120.0;
			}
		};
		when(purchaseRepo.findRecentPurchases(org.mockito.ArgumentMatchers.any()))
				.thenReturn(List.of(purchase));
		when(purchaseReturnRepo.sumAmountAttributedToPurchase(42L)).thenReturn(240.0);

		List<Map<String, Object>> recentPurchases = dashboardController.recentPurchases();

		assertEquals(1, recentPurchases.size());
		assertEquals(0.0, recentPurchases.get(0).get("totalAmount"));
	}

	@Test
	void recentPurchaseDoesNotInheritReturnFromEarlierPurchase() {
		RecentPurchaseProjection purchase = new RecentPurchaseProjection() {
			@Override
			public Long getId() {
				return 43L;
			}

			@Override
			public String getInvoiceNo() {
				return "1235";
			}

			@Override
			public String getSupplierName() {
				return "Supplier";
			}

			@Override
			public LocalDate getPurchaseDate() {
				return LocalDate.of(2026, 12, 7);
			}

			@Override
			public Double getTotalAmount() {
				return 80.0;
			}
		};
		when(purchaseRepo.findRecentPurchases(org.mockito.ArgumentMatchers.any()))
				.thenReturn(List.of(purchase));
		when(purchaseReturnRepo.sumAmountAttributedToPurchase(43L)).thenReturn(0.0);

		List<Map<String, Object>> recentPurchases = dashboardController.recentPurchases();

		assertEquals(80.0, recentPurchases.get(0).get("totalAmount"));
	}
}
