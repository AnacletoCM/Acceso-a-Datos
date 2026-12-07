package com.manuelca.aad.repository;

import com.manuelca.aad.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ProductRepository implements CrudRepository<Product, Integer> {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Product> rowMapper = (rs, rowNum) -> new Product(
            rs.getInt("id_producto"), rs.getString("sku"), rs.getString("nombre"), rs.getBigDecimal("precio"));

    @Override
    public Product create(Product entity) {
        String sql = "INSERT INTO producto (sku, nombre, precio) VALUES (?, ?, ?) RETURNING id_producto";
        Integer id = jdbcTemplate.queryForObject(sql, Integer.class, entity.sku(), entity.name(), entity.price());
        return new Product(id, entity.sku(), entity.name(), entity.price());
    }

    @Override
    public Product findById(Integer id) {
        String sql = "SELECT * FROM producto WHERE id_producto = ?";
        List<Product> result = jdbcTemplate.query(sql, rowMapper, id);
        return result.isEmpty() ? null : result.getFirst();
    }

    @Override
    public List<Product> findAll() {
        return jdbcTemplate.query("SELECT * FROM producto ORDER BY id_producto", rowMapper);
    }

    @Override
    public boolean update(Product entity) {
        String sql = "UPDATE producto SET sku = ?, nombre = ?, precio = ? WHERE id_producto = ?";
        return jdbcTemplate.update(sql, entity.sku(), entity.name(), entity.price(), entity.id()) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        return jdbcTemplate.update("DELETE FROM producto WHERE id_producto = ?", id) > 0;
    }
}
