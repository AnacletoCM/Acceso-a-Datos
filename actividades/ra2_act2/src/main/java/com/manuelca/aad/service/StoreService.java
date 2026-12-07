package com.manuelca.aad.service;

import com.manuelca.aad.model.Store;
import com.manuelca.aad.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {
    private final StoreRepository repository;

    public Store createStore(Store entity) {
        validate(entity);
        return repository.create(entity);
    }

    public Store getStoreById(Integer id) {
        validateId(id);
        return repository.findById(id);
    }

    public List<Store> getAllStores() {
        return repository.findAll();
    }

    public boolean updateStore(Store entity) {
        validate(entity);
        validateId(entity.id());
        return repository.update(entity);
    }

    public boolean deleteStore(Integer id) {
        validateId(id);
        return repository.delete(id);
    }

    private void validate(Store entity) {
        if (entity == null || entity.code() == null || entity.code().isBlank()
                || entity.name() == null || entity.name().isBlank()
                || entity.country() == null || entity.country().isBlank()
                || entity.region() == null || entity.region().isBlank()) {
            throw new IllegalArgumentException("La tienda debe tener código, nombre, país y región");
        }
        if (entity.code().length() > 20 || entity.name().length() > 100
                || entity.country().length() > 50 || entity.region().length() > 50) {
            throw new IllegalArgumentException("Algún campo de la tienda supera la longitud permitida");
        }
    }

    private void validateId(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El ID debe ser mayor que cero");
        }
    }
}
