package com.manuelca.aad.service;

import com.manuelca.aad.model.Sale;
import com.manuelca.aad.model.SaleDetail;
import com.manuelca.aad.repository.SaleRepository;
import com.manuelca.aad.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SaleService {
    private final StoreRepository storeRepository;
    private final SaleRepository saleRepository;

    @Transactional
    public Sale processSale(Integer storeId, List<SaleDetail> details) {
        if (storeId == null || storeId <= 0 || details == null || details.isEmpty()) {
            throw new IllegalArgumentException("La venta necesita una tienda y al menos una línea");
        }
        if (storeRepository.findById(storeId) == null) {
            throw new IllegalArgumentException("La tienda no existe");
        }

        BigDecimal total = BigDecimal.ZERO;
        for (SaleDetail detail : details) {
            if (detail == null || detail.productId() == null || detail.productId() <= 0
                    || detail.quantity() == null || detail.quantity() <= 0
                    || detail.unitPrice() == null || detail.unitPrice().signum() <= 0) {
                throw new IllegalArgumentException("Cada línea necesita producto, cantidad y precio positivos");
            }
            total = total.add(detail.unitPrice().multiply(BigDecimal.valueOf(detail.quantity())));
        }

        Sale sale = saleRepository.createHeader(new Sale(null, storeId, LocalDateTime.now(), total));
        for (SaleDetail detail : details) {
            saleRepository.createDetail(sale.id(), detail);
        }
        return sale;
    }

    public BigDecimal getTotalSalesByStore(Integer storeId) {
        if (storeId == null || storeId <= 0) {
            throw new IllegalArgumentException("El ID de la tienda debe ser mayor que cero");
        }
        return saleRepository.calculateTotalSalesByStore(storeId);
    }
}
