package com.manuelca.aad.repository;

import com.manuelca.aad.config.PostgresqlDriver;
import com.manuelca.aad.model.Store;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class StoreRepository implements CrudRepository<Store, Integer> {
    private final PostgresqlDriver driver;

    @Override
    public Store create(Store entity) {
        String sql = "INSERT INTO tienda (codigo, nombre, pais, region) VALUES (?, ?, ?, ?)";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, entity.code());
            ps.setString(2, entity.name());
            ps.setString(3, entity.country());
            ps.setString(4, entity.region());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo el ID generado");
                }
                return new Store(keys.getInt(1), entity.code(), entity.name(), entity.country(), entity.region());
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al crear tienda", e);
        }
    }

    @Override
    public Store findById(Integer id) {
        try (Connection connection = driver.getConnection()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar tienda", e);
        }
    }

    public Store findById(Connection connection, Integer id) throws SQLException {
        String sql = "SELECT * FROM tienda WHERE id_tienda = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    @Override
    public List<Store> findAll() {
        List<Store> result = new ArrayList<>();
        String sql = "SELECT * FROM tienda ORDER BY id_tienda";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar tienda", e);
        }
    }

    @Override
    public boolean update(Store entity) {
        String sql = "UPDATE tienda SET codigo = ?, nombre = ?, pais = ?, region = ? WHERE id_tienda = ?";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.code());
            ps.setString(2, entity.name());
            ps.setString(3, entity.country());
            ps.setString(4, entity.region());
            ps.setInt(5, entity.id());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error al modificar tienda", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM tienda WHERE id_tienda = ?";
        try (Connection connection = driver.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error al borrar tienda", e);
        }
    }

    private Store mapRow(ResultSet rs) throws SQLException {
        return new Store(rs.getInt("id_tienda"), rs.getString("codigo"), rs.getString("nombre"), rs.getString("pais"), rs.getString("region"));
    }
}
