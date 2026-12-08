package com.medical.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.medical.dto.PurchaseReturnRequest;
import com.medical.entity.Medicine;
import com.medical.entity.PurchaseReturn;
import com.medical.entity.Supplier;
import com.medical.repository.MedicineRepository;
import com.medical.repository.PurchaseRepository;
import com.medical.repository.PurchaseReturnRepository;
import com.medical.repository.SupplierRepository;

@ExtendWith(MockitoExtension.class)
class PurchaseReturnServiceTest {

    @Mock
    private PurchaseReturnRepository repository;
    @Mock
    private MedicineRepository medicineRepository;
    @Mock
    private SupplierRepository supplierRepository;
    @Mock
    private PurchaseRepository purchaseRepository;

    @InjectMocks
    private PurchaseReturnService purchaseReturnService;

    @Test
    void savesReturnWithOriginalInvoiceAndReducesStock() {
        Supplier supplier = new Supplier();
        supplier.setId(5L);
        Medicine medicine = new Medicine();
        medicine.setId(9L);
        medicine.setQuantity(8);

        when(supplierRepository.findById(5L)).thenReturn(Optional.of(supplier));
        when(medicineRepository.findById(9L)).thenReturn(Optional.of(medicine));
        when(purchaseRepository
                .existsBySupplier_IdAndInvoiceNoAndItems_Medicine_Id(
                        5L, "INV-120", 9L)).thenReturn(true);
        when(repository.save(any(PurchaseReturn.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PurchaseReturn saved = purchaseReturnService.save(request());

        assertEquals(6, medicine.getQuantity());
        assertEquals("INV-120", saved.getInvoiceNo());
        assertEquals(120.0, saved.getAmount());
        assertEquals("Damaged", saved.getReason());
        assertEquals(2, saved.getQuantity());
        verify(medicineRepository).save(medicine);
        verify(repository).save(saved);
    }

    @Test
    void rejectsReturnForUnknownSupplierInvoiceBeforeChangingStock() {
        Supplier supplier = new Supplier();
        supplier.setId(5L);
        Medicine medicine = new Medicine();
        medicine.setId(9L);
        when(supplierRepository.findById(5L)).thenReturn(Optional.of(supplier));
        when(medicineRepository.findById(9L)).thenReturn(Optional.of(medicine));
        when(purchaseRepository
                .existsBySupplier_IdAndInvoiceNoAndItems_Medicine_Id(
                        5L, "INV-120", 9L))
                .thenReturn(false);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> purchaseReturnService.save(request()));

        assertEquals(400, error.getStatusCode().value());
        verify(medicineRepository, never()).save(any(Medicine.class));
        verify(repository, never()).save(any(PurchaseReturn.class));
    }

    @Test
    void reportsInsufficientStockAndDoesNotSaveReturn() {
        Supplier supplier = new Supplier();
        supplier.setId(5L);
        Medicine medicine = new Medicine();
        medicine.setId(9L);
        medicine.setQuantity(1);
        when(supplierRepository.findById(5L)).thenReturn(Optional.of(supplier));
        when(medicineRepository.findById(9L)).thenReturn(Optional.of(medicine));
        when(purchaseRepository
                .existsBySupplier_IdAndInvoiceNoAndItems_Medicine_Id(
                        5L, "INV-120", 9L))
                .thenReturn(true);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> purchaseReturnService.save(request()));

        assertEquals(409, error.getStatusCode().value());
        assertEquals("Not enough stock to return this quantity. Available stock: 1.",
                error.getReason());
        verify(medicineRepository, never()).save(any(Medicine.class));
        verify(repository, never()).save(any(PurchaseReturn.class));
    }

    private PurchaseReturnRequest request() {
        PurchaseReturnRequest request = new PurchaseReturnRequest();
        request.setSupplierId(5L);
        request.setInvoiceNo("INV-120");
        request.setMedicineId(9L);
        request.setQuantity(2);
        request.setAmount(120.0);
        request.setReason("Damaged");
        return request;
    }
}
