package com.manuelca.aad.repository;

import com.manuelca.aad.config.PostgresqlDriver;
import com.manuelca.aad.model.Sale;
import com.manuelca.aad.model.SaleDetail;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class SaleRepository implements CrudRepository<Sale, Integer> {
    private final PostgresqlDriver driver;

    @Override
    public Sale create(Sale sale) {
        try (Connection connection = driver.getConnection()) {
            return create(connection, sale);
        } catch (SQLException e) {
            throw new RuntimeException("Error al crear la venta", e);
        }
    }

    public Sale create(Connection connection, Sale sale) throws SQLException {
        String sql = "INSERT INTO venta (id_tienda, fecha_venta, total) VALUES (?, ?, ?)";
        LocalDateTime date = sale.saleDate() == null ? LocalDateTime.now() : sale.saleDate();
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, sale.storeId());
            ps.setTimestamp(2, Timestamp.valueOf(date));
            ps.setBigDecimal(3, sale.total());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo el ID de la venta");
                }
                return new Sale(keys.getInt(1), sale.storeId(), date, sale.total());
            }
        }
    }

    public void insertDetails(Connection connection, Integer saleId, List<SaleDetail> details) throws SQLException {
        String sql = "INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (SaleDetail detail : details) {
                ps.setInt(1, saleId);
                ps.setInt(2, detail.productId());
                ps.setInt(3, detail.quantity());
                ps.setBigDecimal(4, detail.unitPrice());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    @Override
    public Sale findById(Integer id) {
        String sql = "SELECT * FROM venta WHERE id_venta = ?";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar la venta", e);
        }
    }

    @Override
    public List<Sale> findAll() {
        List<Sale> sales = new ArrayList<>();
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement("SELECT * FROM venta ORDER BY id_venta");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sales.add(mapRow(rs));
            }
            return sales;
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar las ventas", e);
        }
    }

    @Override
    public boolean update(Sale sale) {
        String sql = "UPDATE venta SET id_tienda = ?, fecha_venta = ?, total = ? WHERE id_venta = ?";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, sale.storeId());
            ps.setTimestamp(2, sale.saleDate() == null ? null : Timestamp.valueOf(sale.saleDate()));
            ps.setBigDecimal(3, sale.total());
            ps.setInt(4, sale.id());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error al modificar la venta", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement("DELETE FROM venta WHERE id_venta = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error al borrar la venta", e);
        }
    }

    public BigDecimal getTotalSalesByStore(Integer storeId) {
        String sql = "{ ? = call calcular_total_ventas_tienda(?) }";
        try (Connection connection = driver.getConnection();
             CallableStatement cs = connection.prepareCall(sql)) {
            cs.registerOutParameter(1, Types.NUMERIC);
            cs.setInt(2, storeId);
            cs.execute();
            return cs.getBigDecimal(1);
        } catch (SQLException e) {
            throw new RuntimeException("Error al calcular las ventas de la tienda", e);
        }
    }

    private Sale mapRow(ResultSet rs) throws SQLException {
        Timestamp date = rs.getTimestamp("fecha_venta");
        return new Sale(rs.getInt("id_venta"), rs.getInt("id_tienda"),
                date == null ? null : date.toLocalDateTime(), rs.getBigDecimal("total"));
    }
}
