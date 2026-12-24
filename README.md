# HIS UPeU — Backend

Backend de OmniHealth Systems. Usa Java 21, Maven, Spring Boot 3.4.6 y
Spring Cloud 2024.0.1. Cada servicio tiene su propio `pom.xml`.

| Servicio | Puerto | Responsabilidad |
| --- | --- | --- |
| `Config-service` | 8888 | Configuración centralizada |
| `eureka-server` | 8761 | Registro y descubrimiento |
| `api-gateway-service` | 8080 | Entrada HTTP y validación de tokens |
| `ms-sedes` | 8081 | Sedes |
| `ms-citas` | 8082 | Citas |
| `ms-pacientes` | 8083 | Pacientes |
| `ms-usuarios` | 8084 | Usuarios |
| `ms-reportes` | 8085 | Reportes |
| `ms-historial` | 8086 | Historial clínico |
| `ms-facturacion` | 8087 | Facturación |
| `ms-notificaciones` | 8088 | Notificaciones |
| `ms-consultas` | 8089 | Consultas |
| `ms-laboratorio` | 8090 | Laboratorio |
| `ms-farmacia` | 8091 | Farmacia |
| `ms-auditoria` | 8092 | Auditoría |
| `ms-turnos` | 8093 | Turnos |
| `ms-documentos` | 8094 | Documentos |
| `ms-logistica` | 8095 | Logística |
| `ms-soporte` | 8096 | Soporte |

## Compilación y pruebas

Desde la raíz del repositorio, comprueba primero las versiones y compila la
infraestructura. Ejecuta los comandos por separado para identificar qué módulo
falla.

```powershell
java -version
mvn -version
mvn -B -f Config-service/pom.xml test-compile
mvn -B -f eureka-server/pom.xml test-compile
mvn -B -f api-gateway-service/pom.xml test-compile
```

`test-compile` compila el código de pruebas. Para ejecutar pruebas, usa
`mvn -B -f <módulo>/pom.xml test` y consulta `<módulo>/target/surefire-reports`.
Antes de las pruebas que cargan un contexto Spring, configura los servicios
locales o sustituye las dependencias externas por dobles de prueba.

## Desarrollo local

Para una prueba de varios servicios, inicia Eureka, Config Service y el
gateway. Inicia luego los módulos de dominio que requiere el flujo. Configura
cada uno con variables de entorno locales, según su `application.yml`.

- Config Service usa un repositorio de configuración Git por defecto.
  Para una prueba aislada, usa el perfil Spring `native` con configuración local.
- `EUREKA_SERVER_URL` indica el destino de Eureka para el gateway y los módulos
  de dominio. Las aplicaciones que se ejecutan fuera de Docker necesitan un
  destino accesible desde el host.
- El gateway usa `AUTH0_ISSUER_URI` y `UPSTASH_REDIS_*`. Las variables `MS_*_URI`
  apuntan a los servicios detrás del gateway.
- Los módulos con persistencia usan `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`.
  Usa bases temporales y datos sintéticos en validaciones.
- Los clientes internos pueden usar `MS_*_URL`. Notificaciones utiliza
  `KAFKA_BOOTSTRAP_SERVERS` y, junto a reportes, puede requerir
  `EMAIL_USERNAME` y `EMAIL_PASSWORD`. Documentos utiliza `STORAGE_S3_*`.
  Para pruebas locales, sustituye correo, eventos y almacenamiento por dobles
  o servicios temporales.

## Docker

Para construir una imagen local, usa como contexto el módulo que contiene su
`Dockerfile`, por ejemplo `docker build -t his-citas:local ./ms-citas`.
Conecta únicamente las imágenes necesarias a una red local compartida y pasa
la configuración mediante variables de entorno.
