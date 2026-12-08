package com.medical.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.medical.dto.SaleReturnItemRequest;
import com.medical.dto.SaleReturnRequest;
import com.medical.entity.Medicine;
import com.medical.entity.SaleReturn;
import com.medical.entity.SaleReturnItem;
import com.medical.repository.BillItemRepository;
import com.medical.repository.MedicineRepository;
import com.medical.repository.SaleReturnRepository;

@ExtendWith(MockitoExtension.class)
class SaleReturnServiceTest {

    @Mock
    private SaleReturnRepository repository;
    @Mock
    private MedicineRepository medicineRepository;
    @Mock
    private BillItemRepository billItemRepository;

    @InjectMocks
    private SaleReturnService saleReturnService;

    @Test
    void rejectsQuantityAlreadyReturnedOnBill() {
        when(billItemRepository.sumSoldQuantityByBillAndMedicine(23L, 9L))
                .thenReturn(2L);
        when(repository.sumReturnedQuantityByBillAndMedicine(23L, 9L))
                .thenReturn(1L);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> saleReturnService.saveReturn(requestWith(item(9L, 2, 100.0))));

        assertEquals(400, error.getStatusCode().value());
        verify(medicineRepository, never()).save(any(Medicine.class));
        verify(repository, never()).save(any(SaleReturn.class));
    }

    @Test
    void rejectsCombinedDuplicateMedicineRowsAboveSoldQuantity() {
        when(billItemRepository.sumSoldQuantityByBillAndMedicine(23L, 9L))
                .thenReturn(2L);
        when(repository.sumReturnedQuantityByBillAndMedicine(23L, 9L))
                .thenReturn(0L);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> saleReturnService.saveReturn(
                        requestWith(item(9L, 1, 50.0), item(9L, 2, 100.0))));

        assertEquals(400, error.getStatusCode().value());
        verify(medicineRepository, never()).save(any(Medicine.class));
        verify(repository, never()).save(any(SaleReturn.class));
    }

    @Test
    void savesValidRemainingQuantityAndRestoresStock() {
        when(billItemRepository.sumSoldQuantityByBillAndMedicine(23L, 9L))
                .thenReturn(2L);
        when(repository.sumReturnedQuantityByBillAndMedicine(23L, 9L))
                .thenReturn(1L);
        Medicine medicine = new Medicine();
        medicine.setQuantity(5);
        when(medicineRepository.findById(9L)).thenReturn(Optional.of(medicine));
        when(repository.save(any(SaleReturn.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SaleReturn saved = saleReturnService.saveReturn(
                requestWith(item(9L, 1, 50.0)));

        assertEquals(6, medicine.getQuantity());
        assertEquals(1, saved.getItems().size());
        SaleReturnItem savedItem = saved.getItems().get(0);
        assertEquals(1, savedItem.getQuantity());
        assertEquals(50.0, savedItem.getAmount());
        verify(medicineRepository).save(medicine);
    }

    private SaleReturnRequest requestWith(SaleReturnItemRequest... items) {
        SaleReturnRequest request = new SaleReturnRequest();
        request.setBillId(23L);
        request.setReturnDate(LocalDate.now());
        request.setItems(List.of(items));
        return request;
    }

    private SaleReturnItemRequest item(Long medicineId, int quantity, double amount) {
        SaleReturnItemRequest item = new SaleReturnItemRequest();
        item.setMedicineId(medicineId);
        item.setQuantity(quantity);
        item.setAmount(amount);
        return item;
    }
}
