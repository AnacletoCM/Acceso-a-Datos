package com.manuelca.aad.service;

import com.manuelca.aad.config.PostgresqlDriver;
import com.manuelca.aad.model.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Suite 2: Evaluación Completa de Lógica de Negocio y Transacciones ACID")
public class AadTexServicesTest {

    private static Store activeStore;
    private static Product activeProduct1;
    private static Product activeProduct2;

    @Autowired
    private PostgresqlDriver postgresqlDriver;

    @Autowired
    private StoreService storeService;

    @Autowired
    private ProductService productService;

    @Autowired
    private SaleService saleService;

    @Test
    @Order(1)
    @DisplayName("01. StoreService: Métodos de Negocio y Gestión de Tiendas")
    void testStoreServiceFullBusinessLogic() {
        String code = "SVC_" + System.currentTimeMillis();
        Store store = Store.builder()
                .code(code)
                .name("Zara Sol Service")
                .country("España")
                .region("EMEA")
                .build();

        // Crear
        Store created = storeService.createStore(store);
        assertNotNull(created.id());

        // Obtener por ID
        Store fetched = storeService.getStoreById(created.id());
        assertEquals("Zara Sol Service", fetched.name());

        // Listar todas
        List<Store> all = storeService.getAllStores();
        assertTrue(all.stream().anyMatch(s -> s.id().equals(created.id())));

        // Actualizar
        Store updatedData = Store.builder()
                .id(created.id())
                .code(code)
                .name("Zara Sol Service Renovada")
                .country("España")
                .region("EMEA")
                .build();
        boolean updated = storeService.updateStore(updatedData);
        assertTrue(updated);

        activeStore = storeService.getStoreById(created.id());
        assertEquals("Zara Sol Service Renovada", activeStore.name());
    }

    @Test
    @Order(2)
    @DisplayName("02. ProductService: Métodos de Negocio y Catálogo de Productos")
    void testProductServiceFullBusinessLogic() {
        String sku1 = "SKU-SVC-1-" + System.currentTimeMillis();
        String sku2 = "SKU-SVC-2-" + System.currentTimeMillis();

        Product p1 = productService.createProduct(Product.builder()
                .sku(sku1)
                .name("Abrigo Lana")
                .price(new BigDecimal("120.00"))
                .build());

        Product p2 = productService.createProduct(Product.builder()
                .sku(sku2)
                .name("Bufanda Sostenible")
                .price(new BigDecimal("25.00"))
                .build());

        assertNotNull(p1.id());
        assertNotNull(p2.id());

        List<Product> catalog = productService.getAllProducts();
        assertTrue(catalog.size() >= 2);

        activeProduct1 = p1;
        activeProduct2 = p2;
    }

    @Test
    @Order(3)
    @DisplayName("03. SaleService: Procesamiento Exitoso de Venta Transaccional (Commit ACID)")
    void testProcessSaleSuccessCommit() throws Exception {
        assertNotNull(activeStore);
        assertNotNull(activeProduct1);
        assertNotNull(activeProduct2);

        // Detalle: (1 * 120.00) + (2 * 25.00) = 170.00 €
        List<SaleDetail> details = List.of(
                SaleDetail.builder().productId(activeProduct1.id()).quantity(1).unitPrice(activeProduct1.price()).build(),
                SaleDetail.builder().productId(activeProduct2.id()).quantity(2).unitPrice(activeProduct2.price()).build()
        );

        Sale sale = saleService.processSale(activeStore.id(), details);

        assertNotNull(sale.id(), "La venta debe haber sido persistida con ID asignado");
        assertEquals(0, new BigDecimal("170.00").compareTo(sale.total()), "El cálculo del total de la venta debe ser 170.00 €");
        try (Connection conn = postgresqlDriver.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM detalle_venta WHERE id_venta = ?")) {
            ps.setLong(1, sale.id());
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(2, rs.getInt(1));
            }
        }
    }

    @Test
    @Order(4)
    @DisplayName("04. SaleService: Prueba Crítica de Rollback Transaccional ante Fallo de Integridad")
    void testProcessSaleRollbackOnFailure() throws Exception {
        assertNotNull(activeStore);

        int salesCountBefore = countSalesInDb();
        int detailsCountBefore = countDetailsInDb();

        // Producto inexistente ID 999999 forzará un fallo de FK en detalle_venta
        Integer invalidProductId = 999999;
        List<SaleDetail> invalidDetails = List.of(
                SaleDetail.builder().productId(activeProduct1.id()).quantity(1).unitPrice(activeProduct1.price()).build(),
                SaleDetail.builder().productId(invalidProductId).quantity(1).unitPrice(new BigDecimal("50.00")).build()
        );

        // Se espera que el servicio lance excepción al detectar el fallo en la transacción
        assertThrows(RuntimeException.class, () -> saleService.processSale(activeStore.id(), invalidDetails), "El servicio debe lanzar RuntimeException tras hacer rollback");

        int salesCountAfter = countSalesInDb();

        // Verificación ACID: El rollback manual debe haber deshecho la cabecera insertada previamente
        assertEquals(detailsCountBefore, countDetailsInDb(), "No deben quedar líneas parciales");
        assertEquals(salesCountBefore, salesCountAfter, "El total de ventas en BD debe ser idéntico al inicial (Rollback ejecutado)");
    }

    @Test
    @Order(5)
    @DisplayName("05. SaleService: Validación de Invocación de Función PL/pgSQL de Totales por Tienda")
    void testGetTotalSalesByStore() {
        assertNotNull(activeStore);

        BigDecimal totalFacturado = saleService.getTotalSalesByStore(activeStore.id());

        assertNotNull(totalFacturado);
        assertTrue(totalFacturado.compareTo(BigDecimal.ZERO) > 0, "La función PL/pgSQL debe devolver el total acumulado de las ventas de la tienda");
    }

    private int countSalesInDb() throws Exception {
        try (Connection conn = postgresqlDriver.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM venta")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    @Test
    @Order(6)
    @DisplayName("06. Actualización y borrado mediante servicios")
    void testServiceUpdateAndDelete() {
        Store store = storeService.createStore(new Store(null, "D" + System.nanoTime(),
                "Tienda temporal", "España", "EMEA"));
        Product product = productService.createProduct(new Product(null, "DEL-" + System.nanoTime(),
                "Producto temporal", new BigDecimal("20.00")));
        assertEquals(product, productService.getProductById(product.id()));
        assertTrue(productService.updateProduct(new Product(product.id(), product.sku(),
                "Producto modificado", new BigDecimal("30.00"))));
        assertEquals("Producto modificado", productService.getProductById(product.id()).name());
        assertTrue(productService.deleteProduct(product.id()));
        assertFalse(productService.deleteProduct(product.id()));
        assertNull(productService.getProductById(product.id()));
        assertTrue(storeService.deleteStore(store.id()));
        assertFalse(storeService.deleteStore(store.id()));
        assertNull(storeService.getStoreById(store.id()));
    }

    @Test
    @Order(7)
    @DisplayName("07. Validación de datos de tienda y producto")
    void testInvalidCatalogData() {
        assertThrows(IllegalArgumentException.class, () -> storeService.createStore(
                new Store(null, "", "Tienda", "España", "EMEA")));
        assertThrows(IllegalArgumentException.class, () -> storeService.createStore(
                new Store(null, "X".repeat(21), "Tienda", "España", "EMEA")));
        assertThrows(IllegalArgumentException.class, () -> productService.createProduct(
                new Product(null, "INVALID", "Producto", BigDecimal.ZERO)));
        assertThrows(IllegalArgumentException.class, () -> productService.createProduct(
                new Product(null, "INVALID", "Producto", new BigDecimal("-1.00"))));
        assertThrows(IllegalArgumentException.class, () -> storeService.getStoreById(null));
        assertThrows(IllegalArgumentException.class, () -> productService.deleteProduct(0));
        assertThrows(IllegalArgumentException.class, () -> productService.updateProduct(
                new Product(null, "SKU", "Producto", BigDecimal.ONE)));
    }

    @Test
    @Order(8)
    @DisplayName("08. Ventas sin tienda o sin líneas válidas")
    void testInvalidSales() throws Exception {
        int before = countSalesInDb();
        List<SaleDetail> validDetails = List.of(
                new SaleDetail(null, activeProduct1.id(), 1, activeProduct1.price()));
        assertThrows(IllegalArgumentException.class, () -> saleService.processSale(null, validDetails));
        assertThrows(IllegalArgumentException.class, () -> saleService.processSale(Integer.MAX_VALUE, validDetails));
        assertThrows(IllegalArgumentException.class, () -> saleService.processSale(activeStore.id(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> saleService.processSale(activeStore.id(), null));
        assertThrows(IllegalArgumentException.class, () -> saleService.processSale(activeStore.id(),
                List.of(new SaleDetail(null, activeProduct1.id(), 0, BigDecimal.ONE))));
        assertThrows(IllegalArgumentException.class, () -> saleService.processSale(activeStore.id(),
                List.of(new SaleDetail(null, activeProduct1.id(), 1, BigDecimal.ZERO))));
        assertThrows(IllegalArgumentException.class, () -> saleService.getTotalSalesByStore(0));
        assertEquals(before, countSalesInDb());
    }

    @Test
    @Order(9)
    @DisplayName("09. Rollback de cabecera y líneas ante producto duplicado")
    void testDuplicateDetailsRollback() throws Exception {
        int salesBefore = countSalesInDb();
        int detailsBefore = countDetailsInDb();
        SaleDetail detail = new SaleDetail(null, activeProduct1.id(), 1, activeProduct1.price());
        assertThrows(RuntimeException.class,
                () -> saleService.processSale(activeStore.id(), List.of(detail, detail)));
        assertEquals(salesBefore, countSalesInDb());
        assertEquals(detailsBefore, countDetailsInDb());
        // Después del rollback otra venta debe poder confirmarse.
        Sale next = saleService.processSale(activeStore.id(), List.of(detail));
        assertNotNull(next.id());
        assertEquals(0, activeProduct1.price().compareTo(next.total()));
    }

    private int countDetailsInDb() throws Exception {
        try (Connection connection = postgresqlDriver.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM detalle_venta")) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
