package com.manuelca.aad.service;

import com.manuelca.aad.config.PostgresqlDriver;
import com.manuelca.aad.model.Sale;
import com.manuelca.aad.model.SaleDetail;
import com.manuelca.aad.repository.SaleRepository;
import com.manuelca.aad.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SaleService {
    private final PostgresqlDriver driver;
    private final StoreRepository storeRepository;
    private final SaleRepository saleRepository;

    public Sale processSale(Integer storeId, List<SaleDetail> details) {
        if (storeId == null || storeId <= 0 || details == null || details.isEmpty()) {
            throw new IllegalArgumentException("La venta necesita una tienda y al menos una línea");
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

        try (Connection connection = driver.beginTransaction()) {
            try {
                // Toda la venta utiliza la misma conexión para poder deshacerla completa.
                if (storeRepository.findById(connection, storeId) == null) {
                    throw new IllegalArgumentException("La tienda no existe");
                }
                Sale sale = saleRepository.create(connection,
                        new Sale(null, storeId, LocalDateTime.now(), total));
                saleRepository.insertDetails(connection, sale.id(), details);
                driver.commit(connection);
                log.info("Venta {} confirmada: {} euros", sale.id(), sale.total());
                return sale;
            } catch (SQLException | RuntimeException e) {
                try {
                    driver.rollback(connection);
                    log.warn("Venta de la tienda {} deshecha", storeId);
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                if (e instanceof IllegalArgumentException invalidData) {
                    throw invalidData;
                }
                throw new RuntimeException("No se pudo guardar la venta; se ha solicitado rollback", e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error en la conexión de la venta", e);
        }
    }

    public BigDecimal getTotalSalesByStore(Integer storeId) {
        if (storeId == null || storeId <= 0) {
            throw new IllegalArgumentException("El ID de la tienda debe ser mayor que cero");
        }
        return saleRepository.getTotalSalesByStore(storeId);
    }
}
