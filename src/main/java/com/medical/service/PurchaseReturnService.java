package com.medical.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.medical.dto.PurchaseReturnRequest;
import com.medical.entity.Medicine;
import com.medical.entity.PurchaseReturn;
import com.medical.entity.Supplier;
import com.medical.repository.MedicineRepository;
import com.medical.repository.PurchaseRepository;
import com.medical.repository.PurchaseReturnRepository;
import com.medical.repository.SupplierRepository;

@Service
public class PurchaseReturnService {

    @Autowired
    private PurchaseReturnRepository repository;

    @Autowired
    private MedicineRepository medicineRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PurchaseRepository purchaseRepository;

    @Transactional
    public PurchaseReturn save(
            PurchaseReturnRequest request){
        if (request == null
                || request.getSupplierId() == null
                || request.getInvoiceNo() == null
                || request.getInvoiceNo().isBlank()
                || request.getMedicineId() == null
                || request.getQuantity() == null
                || request.getQuantity() <= 0
                || request.getAmount() == null
                || !Double.isFinite(request.getAmount())
                || request.getAmount() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Supplier, invoice, medicine, positive quantity, and amount are required.");
        }

        Supplier supplier =
                supplierRepository
                .findById(request.getSupplierId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected supplier was not found."));

        Medicine medicine =
                medicineRepository
                .findById(request.getMedicineId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected medicine was not found."));

        String invoiceNo = request.getInvoiceNo().trim();
        if (!purchaseRepository
                .existsBySupplier_IdAndInvoiceNoAndItems_Medicine_Id(
                        supplier.getId(), invoiceNo, medicine.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No purchase was found for this supplier, invoice, and medicine.");
        }

        int availableStock = medicine.getQuantity() == null
                ? 0
                : medicine.getQuantity();
        if (availableStock < request.getQuantity()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Not enough stock to return this quantity. Available stock: "
                            + availableStock + ".");
        }

        medicine.setQuantity(
                availableStock - request.getQuantity());

        medicineRepository.save(medicine);

        PurchaseReturn pr =
                new PurchaseReturn();

        pr.setSupplier(supplier);
        pr.setMedicine(medicine);
        pr.setInvoiceNo(invoiceNo);
        pr.setQuantity(request.getQuantity());
        pr.setAmount(request.getAmount());
        pr.setReturnDate(LocalDate.now());
        pr.setReason(request.getReason());

        return repository.save(pr);
    }

    public List<PurchaseReturn> getAll(){
        return repository.findAll();
    }
}