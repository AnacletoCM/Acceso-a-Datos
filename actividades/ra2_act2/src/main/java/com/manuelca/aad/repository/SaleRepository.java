package com.manuelca.aad.repository;

import com.manuelca.aad.model.Sale;
import com.manuelca.aad.model.SaleDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class SaleRepository implements CrudRepository<Sale, Integer> {
    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcCall calculateTotalCall;

    public SaleRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.calculateTotalCall = new SimpleJdbcCall(jdbcTemplate)
                .withFunctionName("calcular_total_ventas_tienda");
    }

    private final RowMapper<Sale> rowMapper = (rs, rowNum) -> new Sale(
            rs.getInt("id_venta"), rs.getInt("id_tienda"),
            rs.getObject("fecha_venta", LocalDateTime.class), rs.getBigDecimal("total"));

    @Override
    public Sale create(Sale sale) {
        return createHeader(sale);
    }

    public Sale createHeader(Sale sale) {
        String sql = "INSERT INTO venta (id_tienda, fecha_venta, total) VALUES (?, ?, ?) RETURNING id_venta";
        LocalDateTime date = sale.saleDate() == null ? LocalDateTime.now() : sale.saleDate();
        Integer id = jdbcTemplate.queryForObject(sql, Integer.class, sale.storeId(), date, sale.total());
        return new Sale(id, sale.storeId(), date, sale.total());
    }

    public void createDetail(Integer saleId, SaleDetail detail) {
        String sql = "INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario) VALUES (?, ?, ?, ?)";
        jdbcTemplate.update(sql, saleId, detail.productId(), detail.quantity(), detail.unitPrice());
    }

    @Override
    public Sale findById(Integer id) {
        List<Sale> result = jdbcTemplate.query("SELECT * FROM venta WHERE id_venta = ?", rowMapper, id);
        return result.isEmpty() ? null : result.getFirst();
    }

    @Override
    public List<Sale> findAll() {
        return jdbcTemplate.query("SELECT * FROM venta ORDER BY id_venta", rowMapper);
    }

    @Override
    public boolean update(Sale sale) {
        String sql = "UPDATE venta SET id_tienda = ?, fecha_venta = ?, total = ? WHERE id_venta = ?";
        return jdbcTemplate.update(sql, sale.storeId(), sale.saleDate(), sale.total(), sale.id()) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        return jdbcTemplate.update("DELETE FROM venta WHERE id_venta = ?", id) > 0;
    }

    public BigDecimal calculateTotalSalesByStore(Integer storeId) {
        MapSqlParameterSource params = new MapSqlParameterSource("p_id_tienda", storeId);
        BigDecimal total = calculateTotalCall.executeFunction(BigDecimal.class, params);
        return total == null ? BigDecimal.ZERO : total;
    }
}
