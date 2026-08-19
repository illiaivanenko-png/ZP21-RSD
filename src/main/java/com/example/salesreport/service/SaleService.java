package com.example.salesreport.service;

import com.example.salesreport.dto.CreateSaleRequest;
import com.example.salesreport.model.Sale;
import com.example.salesreport.repository.SaleRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SaleService {
    private final SaleRepository repository;

    public SaleService(SaleRepository repository) {
        this.repository = repository;
    }

    public List<Sale> find(String region, String manager) {
        return repository.findByFilter(region, manager);
    }

    public Sale create(CreateSaleRequest request) {
        return repository.save(new Sale(
                repository.nextId(), request.product().trim(), request.region().trim(),
                request.manager().trim(), request.amount(), request.date()));
    }
}
