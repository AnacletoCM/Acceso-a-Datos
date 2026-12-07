# RA2 · Actividad 1

Motor de persistencia de AadTex con Java 21, Spring Boot, JDBC y PostgreSQL 15.

Desde esta carpeta:

```bash
docker compose -f src/main/resources/docker-compose.yml up -d --wait
mvn test
mvn spring-boot:run
```

La conexión usa el puerto 5432. Las 17 pruebas comprueban CRUD, restricciones, cálculo de ventas y transacciones.
