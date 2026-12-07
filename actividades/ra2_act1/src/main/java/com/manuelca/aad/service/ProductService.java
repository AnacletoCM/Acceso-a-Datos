package com.manuelca.aad.service;

import com.manuelca.aad.model.Product;
import com.manuelca.aad.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository repository;

    public Product createProduct(Product entity) {
        validate(entity);
        return repository.create(entity);
    }

    public Product getProductById(Integer id) {
        validateId(id);
        return repository.findById(id);
    }

    public List<Product> getAllProducts() {
        return repository.findAll();
    }

    public boolean updateProduct(Product entity) {
        validate(entity);
        validateId(entity.id());
        return repository.update(entity);
    }

    public boolean deleteProduct(Integer id) {
        validateId(id);
        return repository.delete(id);
    }

    private void validate(Product entity) {
        if (entity == null || entity.sku() == null || entity.sku().isBlank()
                || entity.name() == null || entity.name().isBlank()
                || entity.price() == null || entity.price().signum() <= 0) {
            throw new IllegalArgumentException("El producto debe tener SKU, nombre y precio mayor que cero");
        }
        if (entity.sku().length() > 40 || entity.name().length() > 100) {
            throw new IllegalArgumentException("El SKU o el nombre supera la longitud permitida");
        }
    }

    private void validateId(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El ID debe ser mayor que cero");
        }
    }
}
