package com.medical.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.medical.dto.SaleReturnItemRequest;
import com.medical.dto.SaleReturnRequest;
import com.medical.entity.Medicine;
import com.medical.entity.SaleReturn;
import com.medical.entity.SaleReturnItem;
import com.medical.repository.BillItemRepository;
import com.medical.repository.MedicineRepository;
import com.medical.repository.SaleReturnRepository;

@Service
public class SaleReturnService {

    @Autowired
    private SaleReturnRepository repository;

    @Autowired
    private MedicineRepository medicineRepository;

    @Autowired
    private BillItemRepository billItemRepository;

    @Transactional
    public SaleReturn saveReturn(SaleReturnRequest request){
        if (request == null || request.getBillId() == null
                || request.getReturnDate() == null
                || request.getItems() == null || request.getItems().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Bill, return date, and return items are required.");
        }

        Map<Long, Long> requestedQuantities = new LinkedHashMap<>();
        for (SaleReturnItemRequest item : request.getItems()) {
            if (item == null || item.getMedicineId() == null
                    || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Each return item must have a medicine and positive quantity.");
            }
            requestedQuantities.merge(
                    item.getMedicineId(), item.getQuantity().longValue(), Long::sum);
        }

        for (Map.Entry<Long, Long> entry : requestedQuantities.entrySet()) {
            long soldQuantity = valueOrZero(
                    billItemRepository.sumSoldQuantityByBillAndMedicine(
                            request.getBillId(), entry.getKey()));
            long returnedQuantity = valueOrZero(
                    repository.sumReturnedQuantityByBillAndMedicine(
                            request.getBillId(), entry.getKey()));
            if (soldQuantity == 0 || returnedQuantity > soldQuantity
                    || entry.getValue() > soldQuantity - returnedQuantity) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Return quantity exceeds the unreturned quantity sold on this bill.");
            }
        }

        SaleReturn saleReturn = new SaleReturn();

        saleReturn.setBillId(request.getBillId());
        saleReturn.setReturnDate(request.getReturnDate());


        for(SaleReturnItemRequest item : request.getItems()){


            Medicine medicine =
            medicineRepository.findById(item.getMedicineId())
            .orElseThrow();


            // Increase stock

            medicine.setQuantity(
                medicine.getQuantity()
                + item.getQuantity()
            );


            medicineRepository.save(medicine);



            SaleReturnItem returnItem =
            new SaleReturnItem();


            returnItem.setSaleReturn(saleReturn);

            returnItem.setMedicine(medicine);

            returnItem.setQuantity(
                item.getQuantity()
            );

            returnItem.setAmount(
                item.getAmount()
            );


            saleReturn.getItems().add(returnItem);


        }


        return repository.save(saleReturn);

    }

    private long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }


    public List<SaleReturn> getAll(){
        return repository.findAll();
    }
}