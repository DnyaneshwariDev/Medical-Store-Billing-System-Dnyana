package com.medical.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.medical.entity.Supplier;
import com.medical.repository.SupplierRepository;

@ExtendWith(MockitoExtension.class)
class SupplierServiceTest {

	@Mock
	private SupplierRepository repository;

	@InjectMocks
	private SupplierService supplierService;

	@Test
	void getAllReturnsEveryNamedSupplierAndExcludesBlankRecords() {
		when(repository.findAll()).thenReturn(List.of(
				supplier(2L, "Medico Distributors"),
				supplier(6L, "Sunrise Medical"),
				supplier(28L, ""),
				supplier(29L, "   "),
				supplier(30L, null)));

		List<Supplier> suppliers = supplierService.getAll();

		assertEquals(List.of(2L, 6L),
				suppliers.stream().map(Supplier::getId).toList());
		assertEquals(List.of("Medico Distributors", "Sunrise Medical"),
				suppliers.stream().map(Supplier::getSupplierName).toList());
	}

	private Supplier supplier(Long id, String name) {
		Supplier supplier = new Supplier();
		supplier.setId(id);
		supplier.setSupplierName(name);
		return supplier;
	}
}
