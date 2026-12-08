package com.medical.controller;


import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.medical.dto.PurchaseReturnRequest;
import com.medical.entity.PurchaseReturn;
import com.medical.service.PurchaseReturnService;

@RestController
@RequestMapping("/api/purchase-returns")
@CrossOrigin("*")
public class PurchaseReturnController {

    @Autowired
    private PurchaseReturnService service;

    
    @PostMapping
    public PurchaseReturn save(
            @RequestBody PurchaseReturnRequest request){

        return service.save(request);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handlePurchaseReturnError(
            ResponseStatusException exception) {
        return ResponseEntity
                .status(exception.getStatusCode())
                .body(Map.of(
                        "message",
                        exception.getReason() == null
                                ? "The purchase return request is invalid."
                                : exception.getReason()));
    }

    @GetMapping
    public List<PurchaseReturn> getAll(){

        return service.getAll();
    }
}