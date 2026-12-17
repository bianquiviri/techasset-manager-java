# Identity Reconciliation & Convergence Engine (MVP)

MVP funcional para un motor de reconciliación/convergencia de identidades, enfocado en dos capacidades:

1. **Identity Registry**: registrar fuentes de datos y registros de identidad, validar campos requeridos, rechazar identificadores externos duplicados dentro de la misma fuente.
2. **Basic Identity Matching**: reconciliar registros por match exacto de referencias verificadas sintéticas dentro del mismo namespace, generar clusters de identidad y exponer la evidencia del match.

## Stack / restricciones

- Java 21, Maven, Spring Boot, JUnit 5.
- PostgreSQL con **JDBC plano** (sin JPA/JdbcTemplate).
- DDD + arquitectura hexagonal + SOLID.
- El dominio es independiente de Spring y de la persistencia.
- La aplicación Java corre de forma **nativa** (Maven/JAR). **Docker es opcional** y se usa solo para infraestructura local (PostgreSQL + pgAdmin).
- También funciona con PostgreSQL nativo en un desktop Linux offline (sin Docker).
- Solo datos sintéticos.

## Arquitectura

```text
com.acme.idrecon
  domain/                     # Java puro: entidades/VOs/invariantes, servicio de matching, excepciones
  application/                # casos de uso + puertos (TransactionRunner, repositorios), orquestación
  adapters/
    in/rest/                  # Spring MVC controllers/DTOs/validación/manejo de errores
    out/persistence/jdbc/     # repositorios JDBC planos + adaptador de transacción
  bootstrap/                  # wiring Spring, inicializador de schema, loader de datos demo
```

Regla de dependencias: `domain <- application <- adapters/bootstrap`.

Regla de matching (MVP): dos registros hacen match cuando comparten una referencia `verified` exacta con el mismo `(namespace, referenceType, referenceValue)`. Los clusters son componentes conexas; la evidencia se guarda por par/referencia.

## Configuración (centralizada en `.env`)

La configuración local se centraliza en `.env` (no se commitea). Plantilla segura: `.env.example`.

```bash
cp .env.example .env
# editar .env y definir DB_PASSWORD (y ajustar DB_URL/DB_USER/DB_PORT/DB_NAME si aplica)
```

Variables usadas por Spring Boot y/o Docker Compose:

| Variable | Default (app) | Uso |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:${DB_PORT:5433}/${DB_NAME:identity_engine}` | JDBC URL completa (Spring Boot) |
| `DB_USER` | `identity_user` | Usuario DB (Spring Boot + Compose) |
| `DB_PASSWORD` | *(vacío)* | Password DB (Spring Boot + Compose). **Requerida para PostgreSQL real** |
| `DB_NAME` | `identity_engine` | Nombre DB (Compose; también en URL por defecto) |
| `DB_PORT` | `5433` | Puerto host para PostgreSQL (Compose; también en URL por defecto) |
| `SERVER_PORT` | `8080` | Puerto HTTP de la app |
| `SPRING_PROFILES_ACTIVE` | vacío | Perfil Spring (`demo` carga datos sintéticos) |
| `PGADMIN_DEFAULT_EMAIL` | `admin@example.local` | pgAdmin (solo Compose) |
| `PGADMIN_DEFAULT_PASSWORD` | `change-me` (ejemplo) | pgAdmin (solo Compose) |
| `PGADMIN_PORT` | `5050` | Puerto pgAdmin (solo Compose) |

> Nota: `DB_PASSWORD` no tiene valor por defecto real. Si no se define, PostgreSQL rechazará la autenticación (ver Troubleshooting).

## Opción A — PostgreSQL nativo (sin Docker, recomendado para desktop Linux offline)

1. Tener PostgreSQL instalado/corriendo localmente.
2. Crear DB/usuario (ejemplo):

```sql
CREATE USER identity_user WITH PASSWORD 'change-me';
CREATE DATABASE identity_engine OWNER identity_user;
```

3. Configurar `.env`:

```bash
cp .env.example .env
# Ejemplo nativo:
# DB_URL=jdbc:postgresql://localhost:5432/identity_engine
# DB_USER=identity_user
# DB_PASSWORD=change-me
```

4. Levantar la app nativa:

```bash
./scripts/run-app.sh
# o con datos demo sintéticos:
./scripts/run-app.sh --demo
```

## Opción B — Infra local opcional con Docker Compose (solo PostgreSQL + pgAdmin)

> Docker es opcional. No se usa para correr la app Java.

1. Configurar `.env`:

```bash
cp .env.example .env
# Definir DB_PASSWORD (y opcionalmente DB_PORT/DB_NAME/DB_USER)
```

2. Levantar solo infraestructura:

```bash
docker compose up -d
```

3. Levantar la app nativa (en otra terminal):

```bash
./scripts/run-app.sh --demo
```

Puertos por defecto: PostgreSQL `localhost:5433`, pgAdmin `http://localhost:5050`.

**Importante:** si ya tenés un PostgreSQL nativo/otro contenedor usando el mismo puerto, no levantes este compose en ese puerto (cambiá `DB_PORT` en `.env` y el puerto en `DB_URL`) o usá la instancia existente. No borres volúmenes/datos existentes.

## Startup script (nativo)

`scripts/run-app.sh` carga `.env` (si existe), valida que `DB_PASSWORD` esté definida, y ejecuta la app:

```bash
./scripts/run-app.sh            # mvn spring-boot:run
./scripts/run-app.sh --demo     # con perfil demo
./scripts/run-app.sh --jar      # ejecuta el JAR empaquetado (build si falta)
```

El script intenta seleccionar Java 21 automáticamente en macOS (`/usr/libexec/java_home -v 21`) o Homebrew OpenJDK 21 si `JAVA_HOME` no está definido.

## Build y tests

```bash
mvn clean verify
```

`mvn clean verify` compila, ejecuta tests y empaqueta el JAR. Los tests usan H2 en modo compatibilidad PostgreSQL y no requieren PostgreSQL/Docker/servicios externos.

## Ejecutar el JAR empaquetado

```bash
cp .env.example .env
# definir DB_PASSWORD
set -a; . ./.env; set +a
java -jar target/identity-reconciliation-engine-0.1.0-SNAPSHOT.jar
```

O usar `./scripts/run-app.sh --jar`.

## API REST

Base URL: `http://localhost:8080/api` (o `SERVER_PORT`)

```bash
# Registrar fuente
curl -X POST http://localhost:8080/api/sources \
  -H 'Content-Type: application/json' \
  -d '{"sourceCode":"CRM","name":"CRM System"}'

# Registrar registro (duplicado en misma fuente => 409)
curl -X POST http://localhost:8080/api/sources/CRM/records \
  -H 'Content-Type: application/json' \
  -d '{
    "externalIdentifier":"CRM-1001",
    "displayName":"Alicia Example",
    "attributes":{"segment":"retail"},
    "verifiedReferences":[
      {"referenceType":"NATIONAL_ID","namespace":"GLOBAL","value":"ID-1001"},
      {"referenceType":"EMAIL","namespace":"GLOBAL","value":"alicia.example@test.local"}
    ]
  }'

# Listar / reconciliar / ver evidencia
curl http://localhost:8080/api/records
curl -X POST http://localhost:8080/api/reconciliations
curl http://localhost:8080/api/clusters
curl http://localhost:8080/api/clusters/{clusterId}
```

## Troubleshooting

### `FATAL: password authentication failed for user "identity_user"`
Causa típica: la app se conectó a PostgreSQL con una contraseña distinta a la configurada para ese usuario en esa instancia.

Revisar:
- `DB_PASSWORD` en `.env` coincide con la password real del usuario `DB_USER`.
- `DB_URL/DB_PORT/DB_NAME` apuntan a la instancia correcta (no a otro Postgres en el mismo puerto).
- Si usás Docker Compose: `POSTGRES_PASSWORD`/`DB_PASSWORD` solo aplica al inicializar un volumen nuevo. Si el volumen ya existe, la password del usuario en la DB **no cambia** automáticamente.
- No borrar volúmenes ni datos. Si hay duda, inspeccionar contenedor/volumen y credenciales existentes antes de cambiar nada.

Comprobación rápida (sin exponer secretos):
```bash
./scripts/check-db-connection.sh
```

### `The server requested SCRAM-based authentication, but no password was provided`
`DB_PASSWORD` no llegó a la app (no se exportó o no existe `.env`). Usar `./scripts/run-app.sh` o exportar variables antes de ejecutar.

### `Connection refused` / puerto incorrecto
- Verificar que PostgreSQL esté escuchando en `DB_PORT`.
- En Linux/macOS: `ss -ltnp | grep 5433` o `lsof -nP -iTCP:5433 -sTCP:LISTEN`.
- Confirmar que `DB_URL` usa el host/puerto correctos.

### Puerto 5433 ocupado
Usá la instancia PostgreSQL existente (ajustando `.env`) o cambiá `DB_PORT` + `DB_URL` para el compose local.

### Java incorrecta al correr el JAR
El proyecto compila para Java 21. Si ves `UnsupportedClassVersionError`, ejecutá con Java 21+ (`JAVA_HOME` apuntando a JDK 21).

### Docker daemon no disponible
No es bloqueante: la app no depende de Docker. Usá PostgreSQL nativo (Opción A).

## Funcionalidades implementadas (baseline)

- **Identity Registry**: registro de fuentes (`POST /api/sources`, `GET /api/sources`).
- **Registros de identidad**: alta/listado/detalle (`POST /api/sources/{sourceCode}/records`, `GET /api/records`, `GET /api/records/{recordId}`) con atributos y referencias verificadas.
- **Validación de campos requeridos** en requests de dominio/API.
- **Rechazo de duplicados** por identificador externo dentro de la misma fuente (HTTP 409 / constraint DB).
- **Matching básico**: match exacto por referencia verificada con mismo `(namespace, referenceType, referenceValue)`; clusters deterministas (componentes conexas).
- **Evidencia de matching** expuesta por API (`/api/reconciliations`, `/api/clusters`, `/api/clusters/{clusterId}`).
- **Persistencia PostgreSQL con JDBC plano** (sin JPA/JdbcTemplate) e inicialización de schema idempotente.
- **Datos demo sintéticos** opcionales con perfil `demo`.
- **Tests automatizados** (JUnit 5) ejecutables con `mvn clean verify` (sin Docker/servicios externos).

## Limitaciones conocidas

- Solo MVP: sin sincronización distribuida, sin resolución avanzada de conflictos, sin recálculo incremental, sin control de concurrencia, sin simulaciones a gran escala.
- La reconciliación se ejecuta on-demand y reconstruye el resultado persistido (run/clusters/evidencia) para el conjunto actual de registros.
- Sin autenticación/autorización de API (fuera del alcance MVP).
- Sin UI; validación por API/DB/tests.
- Schema se inicializa al arranque (`CREATE TABLE IF NOT EXISTS ...`) para compatibilidad con JDBC plano.
- Solo datos sintéticos; sin PII/credenciales reales.
- No commitear `.env` ni secretos.
