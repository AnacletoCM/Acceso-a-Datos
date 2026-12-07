package com.manuelca.aad.repository;

import com.manuelca.aad.model.Store;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class StoreRepository implements CrudRepository<Store, Integer> {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Store> rowMapper = (rs, rowNum) -> new Store(
            rs.getInt("id_tienda"), rs.getString("codigo"), rs.getString("nombre"), rs.getString("pais"), rs.getString("region"));

    @Override
    public Store create(Store entity) {
        String sql = "INSERT INTO tienda (codigo, nombre, pais, region) VALUES (?, ?, ?, ?) RETURNING id_tienda";
        Integer id = jdbcTemplate.queryForObject(sql, Integer.class, entity.code(), entity.name(), entity.country(), entity.region());
        return new Store(id, entity.code(), entity.name(), entity.country(), entity.region());
    }

    @Override
    public Store findById(Integer id) {
        String sql = "SELECT * FROM tienda WHERE id_tienda = ?";
        List<Store> result = jdbcTemplate.query(sql, rowMapper, id);
        return result.isEmpty() ? null : result.getFirst();
    }

    @Override
    public List<Store> findAll() {
        return jdbcTemplate.query("SELECT * FROM tienda ORDER BY id_tienda", rowMapper);
    }

    @Override
    public boolean update(Store entity) {
        String sql = "UPDATE tienda SET codigo = ?, nombre = ?, pais = ?, region = ? WHERE id_tienda = ?";
        return jdbcTemplate.update(sql, entity.code(), entity.name(), entity.country(), entity.region(), entity.id()) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        return jdbcTemplate.update("DELETE FROM tienda WHERE id_tienda = ?", id) > 0;
    }
}
