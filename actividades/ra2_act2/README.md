# RA2 · Actividad 2

AadTex con Spring JDBC, JdbcTemplate, SimpleJdbcCall y transacciones con @Transactional.

Requiere Java 21, Maven y Docker.

```bash
docker compose -f src/main/resources/docker-compose.yml up -d --wait
mvn test
mvn spring-boot:run
```

La conexión utiliza el puerto 5432, usuario postgres y contraseña 1234.
