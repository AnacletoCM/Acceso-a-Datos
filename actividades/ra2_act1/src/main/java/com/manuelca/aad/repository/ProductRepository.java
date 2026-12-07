package com.manuelca.aad.repository;

import com.manuelca.aad.config.PostgresqlDriver;
import com.manuelca.aad.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ProductRepository implements CrudRepository<Product, Integer> {
    private final PostgresqlDriver driver;

    @Override
    public Product create(Product entity) {
        String sql = "INSERT INTO producto (sku, nombre, precio) VALUES (?, ?, ?)";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, entity.sku());
            ps.setString(2, entity.name());
            ps.setBigDecimal(3, entity.price());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo el ID generado");
                }
                return new Product(keys.getInt(1), entity.sku(), entity.name(), entity.price());
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al crear producto", e);
        }
    }

    @Override
    public Product findById(Integer id) {
        try (Connection connection = driver.getConnection()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar producto", e);
        }
    }

    public Product findById(Connection connection, Integer id) throws SQLException {
        String sql = "SELECT * FROM producto WHERE id_producto = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    @Override
    public List<Product> findAll() {
        List<Product> result = new ArrayList<>();
        String sql = "SELECT * FROM producto ORDER BY id_producto";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar producto", e);
        }
    }

    @Override
    public boolean update(Product entity) {
        String sql = "UPDATE producto SET sku = ?, nombre = ?, precio = ? WHERE id_producto = ?";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.sku());
            ps.setString(2, entity.name());
            ps.setBigDecimal(3, entity.price());
            ps.setInt(4, entity.id());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error al modificar producto", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM producto WHERE id_producto = ?";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error al borrar producto", e);
        }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        return new Product(rs.getInt("id_producto"), rs.getString("sku"), rs.getString("nombre"), rs.getBigDecimal("precio"));
    }
}
