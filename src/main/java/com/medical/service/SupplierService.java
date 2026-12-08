package com.medical.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.medical.entity.Supplier;
import com.medical.repository.SupplierRepository;

@Service
public class SupplierService {

    @Autowired
    private SupplierRepository repository;

    public List<Supplier> getAll() {
        return repository.findAll().stream()
                .filter(supplier -> supplier.getId() != null)
                .filter(supplier -> supplier.getSupplierName() != null
                        && !supplier.getSupplierName().trim().isEmpty())
                .sorted(Comparator.comparing(
                        (Supplier supplier) -> supplier.getSupplierName().trim(),
                        String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Supplier::getId))
                .toList();
    }

    public Supplier save(Supplier supplier) {
        return repository.save(supplier);
    }

    public Supplier get(Long id) {
        return repository.findById(id).orElse(null);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }
}