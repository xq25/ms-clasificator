# ms-clasificator

Microservicio de **clasificación de imágenes médicas**. Forma parte del proyecto junto con ms-security (usuarios, roles y JWT), ms-notifications y el front Angular; todo se levanta con el `docker-compose.yml` del repositorio raíz.

## Qué hace

- Gestiona **pacientes**, **doctores** y **áreas de evaluación** (Cardiología, Neuroimagen…).
- Guarda **historias clínicas** con sus datos clínicos (signos vitales, laboratorio) y diagnósticos CIE-10.
- Recibe **imágenes médicas** (Rx de tórax, ECG, RM cerebral…) y las guarda en MinIO o S3. La URL nunca se guarda: los bytes se entregan protegidos por `GET /api/medical-images/{id}/content` (ADR-014).
- Define **datasets** de clasificación: un tipo de imagen se clasifica bajo un diagnóstico CIE-10 padre en **categorías** (grupos de sub-diagnósticos), cada una con su `numValue`.
- Los doctores **clasifican por deslizamiento**: reciben una cola de imágenes pendientes de un tipo y deslizan cada una hacia una categoría del dataset (ADR-010).
- Los catálogos (CIE-10, áreas, tipos de imagen y datos clínicos) se retiran con *soft delete*: nunca se borran (ADR-011, ADR-013).

El modelo completo está en [docs/domain-model.md](docs/domain-model.md).

## Stack

Java 17 · Spring Boot 4.0.5 · Spring Data JPA (Hibernate) · MySQL 8 · MinIO / S3 · Maven · Docker. Puerto por defecto: **8081**.

## Arquitectura

Hexagonal organizada por *feature* ([ADR-001](docs/adr/ADR-001-arquitectura-hexagonal-por-feature.md)). Cada feature tiene sus capas:

```
src/main/java/backend/msclasificator/
├── <feature>/
│   ├── api/              Controladores, DTO y mappers
│   ├── application/      Servicios y puertos (port/out/) hacia la infraestructura
│   ├── domain/           Entidades y enums
│   └── infrastructure/   Adaptadores: persistencia (Spring Data), storage, HTTP
├── shared/               ApiResponse, paginación, excepciones globales
└── platform/             config/ (CORS, Web, HttpClient) y security/ (SecurityInterceptor)
```

| Feature | Responsabilidad |
|---|---|
| `patient` | Pacientes |
| `doctor` | Doctores, áreas de evaluación y asignación doctor–área |
| `clinicalrecord` | Historias clínicas, diagnósticos clínicos, datos primitivos y sus valores |
| `diagnosiscatalog` | Catálogo CIE-10 jerárquico |
| `medicalimage` | Tipos de imagen, subida y entrega de imágenes, cola del doctor |
| `dataset` | Datasets, categorías y diagnósticos de categoría |
| `classification` | Clasificación por deslizamiento y sus sub-diagnósticos |
| `identity` | Integración con ms-security: actor de la petición, política de acceso y endpoints internos |

Regla de dependencia: `api → application → domain`; `infrastructure` implementa los puertos de `application`. Ninguna capa `application` importa Spring Web ni Spring Data (ADR-007, ADR-012).

## Cómo correrlo

### Con Docker (recomendado)

Desde el **repositorio raíz** del proyecto, con su `.env` configurado:

```bash
docker compose up -d --build
```

El compose levanta MySQL, MinIO, ms-security y este servicio. La imagen arranca con los perfiles `dev,docker`. Desde afuera se llega por nginx: `http://localhost/api/clasificator/...` (nginx quita el prefijo `/api/clasificator`).

La base de datos se crea la primera vez que el volumen de MySQL está vacío con [docker/init/01-schema.sql](docker/init/01-schema.sql) (esquema), [docker/init/02-data.sql](docker/init/02-data.sql) (catálogos) y [docker/init/03-usuarios-demo.sql](docker/init/03-usuarios-demo.sql) (usuarios de demostración, ver abajo). La app usa `ddl-auto=validate`: si cambias una entidad, actualiza `01-schema.sql` (ADR-011).

### En local

Requisitos: JDK 17, MySQL 8, MinIO y ms-security corriendo en `localhost:8080`.

1. Crea el archivo `.env` en la raíz de este repositorio a partir de [.env.example](.env.example) y llena los valores. El archivo no se versiona (`.gitignore`). Lo leen tanto Spring (`spring.config.import=optional:file:.env[.properties]`) como el `docker-compose.yml` local:

   | Clave | Para qué |
   |---|---|
   | `MS_SECRET_KEY` | El mismo valor que `MS_SECRET_KEY` de ms-security |
   | `MYSQL_PASSWORD` | Contraseña de root de MySQL |
   | `STORAGE_MINIO_ACCESS_KEY` | Usuario de MinIO |
   | `STORAGE_MINIO_SECRET_KEY` | Contraseña de MinIO |

   Spring busca `.env` en la carpeta desde la que se arranca: corre el servicio desde la raíz del repositorio (o configura esa carpeta como directorio de trabajo en el IDE).
2. Levanta MySQL y MinIO. El `docker-compose.yml` de este repositorio sirve para eso:
   ```bash
   docker compose up -d mysql minio
   ```
   Si la base ya existía, ejecuta a mano `docker/init/01-schema.sql`, luego `02-data.sql` y `03-usuarios-demo.sql` contra `db-clasificator`.
3. Arranca el servicio (perfil `dev` por defecto):
   ```bash
   ./mvnw spring-boot:run
   ```
   Queda en `http://localhost:8081`.

### Usuarios de demostración

[docker/init/03-usuarios-demo.sql](docker/init/03-usuarios-demo.sql) (ADR-016) enlaza los usuarios fijos de ms-security (ADR-026 de ms-security, `docker/init/mongo-init.js`) por su `_id` de Mongo:

| `user_id` | Rol | Persona | En ms-clasificator |
|---|---|---|---|
| `6b22fe2235a4f33640000003` | `doctor` | Felipe Buitrago Carmona | Doctor `MED-FBC-01`, áreas NEURO y PULMON |
| `6b22fe2235a4f33640000004` | `doctor` | Jacobo Quintero Ramirez | Doctor `MED-JQR-01`, áreas CARDIO y OFTALMO |
| `6b22fe2235a4f33640000005` | `patient` | Felipe Buitrago Carmona (cuenta `+paciente`) | Paciente `CC9000000005`, 3 historias clínicas |
| `6b22fe2235a4f33640000006` | `patient` | Jacobo Quintero Ramirez (cuenta `+paciente`) | Paciente `CC9000000006`, 3 historias clínicas |

Los dos administradores (`…0001` y `…0002`) no tienen fila en MySQL. Las historias traen signos vitales, laboratorios y diagnósticos CIE-10 ficticios. No hay imágenes: se suben desde el front. Los correos y contraseñas iniciales los define ms-security.

El script es idempotente. Para correrlo a mano en una base que ya existe (con el contenedor `mysql` del compose raíz):

```bash
docker exec -i mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set=utf8mb4 db-clasificator' < docker/init/03-usuarios-demo.sql
```

En Git Bash antepón `MSYS_NO_PATHCONV=1`. Si un `user_id`, documento o código ya está en uso por otro registro, esa fila se omite. Con el servicio en marcha, el enlace usuario → doctor/paciente puede tardar hasta 5 minutos en verse (caché de `ActorDirectory`).

## Perfiles

| Perfil | Archivo | BD | Storage | ms-security |
|---|---|---|---|---|
| `dev` (por defecto) | `application-dev.yml` | `localhost:3306/db-clasificator` | MinIO `localhost:9000` | `localhost:8080` |
| `docker` (junto con `dev`) | `application-docker.properties` | `mysql:3306/db-clasificator` | MinIO `minio:9000` | `ms-security:8080` |
| `prod` | `application-prod.yml` | — | AWS S3 o Cloudflare R2 | — |

`application.properties` es la base. En Docker hay que mantener `dev` activo junto con `docker`, porque la configuración de MinIO depende de `@Profile("dev")`.

## Variables de entorno

Spring Boot traduce cada variable a su propiedad (`STORAGE_MINIO_ENDPOINT` → `storage.minio.endpoint`). Si no se definen, rigen los archivos de propiedades, que no traen contraseñas: en local salen del `.env` (ver *En local*).

| Variable | Para qué |
|---|---|
| `MS_SECRET_KEY` | Clave compartida con ms-security (`ms.secret.key`). Obligatoria: sin ella el servicio no arranca. |
| `MYSQL_PASSWORD` | Contraseña de MySQL en local (la usa `spring.datasource.password`). En Docker manda `SPRING_DATASOURCE_PASSWORD`. |
| `SPRING_DATASOURCE_URL` | URL JDBC de MySQL. |
| `SPRING_DATASOURCE_USERNAME` | Usuario de MySQL. |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de MySQL. En Docker la pasa el compose. |
| `STORAGE_MINIO_ENDPOINT` | URL de MinIO (`http://minio:9000` en Docker). |
| `STORAGE_MINIO_BUCKET` | Bucket de las imágenes (`medical-images` en Docker). |
| `STORAGE_MINIO_ACCESS_KEY` | Usuario de MinIO (en Docker, el usuario limitado al bucket, no root). |
| `STORAGE_MINIO_SECRET_KEY` | Contraseña de ese usuario de MinIO. |
| `MS_SECURITY_URL` | URL de ms-security (`http://ms-security:8080` en Docker). |
| `APP_CORS_ALLOWED_ORIGINS` | Orígenes permitidos por CORS. |
| `SPRING_PROFILES_ACTIVE` | Perfiles activos. La imagen Docker fija `dev,docker`. |
| `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `S3_BUCKET_NAME` | Solo perfil `prod` (S3). |

> En Docker, el compose del repositorio raíz pasa la conexión con `SPRING_DATASOURCE_*` (a partir de `MYSQL_DATABASE` y `MYSQL_ROOT_PASSWORD` del `.env`). Ningún archivo de propiedades trae contraseñas: si falta `SPRING_DATASOURCE_PASSWORD`, el servicio no arranca.

Detalle completo de todas las variables del proyecto: [../docs/VARIABLES-DE-ENTORNO.md](../docs/VARIABLES-DE-ENTORNO.md) (repositorio raíz).

## Autenticación

El servicio no emite tokens: lo protege **ms-security**.

- Toda ruta `/api/**`, salvo `/api/public/**`, exige `Authorization: Bearer <JWT>`. El `SecurityInterceptor` le pregunta a ms-security (`/api/public/security/authorize`) si el usuario puede usar esa ruta y método, y quién es (userId, roles, doctor o paciente).
  - Sin token o token inválido → `401`; sin permiso para la ruta → `403`; ms-security caído → `503`.
- **Qué datos ve cada uno (ADR-014):** `admin` ve todo; el doctor ve todos los pacientes, pero su cola y sus clasificaciones son solo suyas; el paciente ve solo lo suyo y no modifica datos clínicos.
- **Rutas internas `/api/public/internal/**`:** no llevan JWT; las llama ms-security por la red interna. Dos exigen la cabecera `secretKey` con el valor de `MS_SECRET_KEY` ([ADR-015](docs/adr/ADR-015-registro-de-pacientes-por-el-canal-interno.md)); sin ella o con otro valor responden `401`:

| Ruta | `secretKey` |
|---|---|
| `GET /api/public/internal/exist-relation/{userId}` | Sí |
| `POST /api/public/internal/patients` (alta del paciente desde el registro) | Sí |
| `GET /api/public/internal/exist-relation-doctor/{userId}` | No |
| `GET /api/public/internal/exist-relation-patient/{userId}` | No |
| `GET /api/public/internal/exists-doctor-in-area/{doctorId}/{evaluationAreaId}` | No |

## Rutas principales

Todas responden `ApiResponse<T>` (`success`, `data`, `message`), salvo las internas, que devuelven `true`/`false`. Los listados son paginados.

| Recurso | Ruta base | Documentación |
|---|---|---|
| Pacientes | `/api/patients` | [pacientes.md](docs/api/pacientes.md) |
| Doctores, áreas y doctor–área | `/api/doctors`, `/api/evaluation-areas`, `/api/doctor-areas` | [doctores-y-areas.md](docs/api/doctores-y-areas.md) |
| Historias y datos clínicos | `/api/clinical-records`, `/api/diagnosis`, `/api/patient-datums`, `/api/primitive-datums` | [historias-clinicas.md](docs/api/historias-clinicas.md) |
| Catálogo CIE-10 | `/api/medical-diagnostics` | [catalogo-cie10.md](docs/api/catalogo-cie10.md) |
| Tipos de imagen e imágenes | `/api/medical-image-types`, `/api/medical-images` | [imagenes.md](docs/api/imagenes.md) |
| Datasets y categorías | `/api/datasets`, `/api/dataset-categories`, `/api/diagnostic-category-datasets` | [datasets.md](docs/api/datasets.md) |
| Clasificación | `/api/image-diagnostics`, `/api/image-doctor-diagnostics` | [clasificacion.md](docs/api/clasificacion.md) |
| Internas (ms-security) | `/api/public/internal` | [interno.md](docs/api/interno.md) |

Convenciones, códigos de error y ejemplos: [docs/api/README.md](docs/api/README.md).

**Postman:** importa [docs/api/ms-clasificator.postman_collection.json](docs/api/ms-clasificator.postman_collection.json) y el environment [docs/api/ms-clasificator.postman_environment.json](docs/api/ms-clasificator.postman_environment.json). Llena `token` con un JWT de ms-security y, para las rutas internas, `secretKey`. `baseUrl` apunta a nginx (`http://localhost/api/clasificator`); en local usa `http://localhost:8081`.

## Pruebas

Pruebas unitarias de servicios, controladores y adaptadores con JUnit 5 y Mockito, sin Spring ni BD (ADR-008):

```bash
./mvnw test -Dtest='!MsClasificatorApplicationTests'
```

Se excluye `MsClasificatorApplicationTests` porque esa prueba de contexto levanta Spring completo y necesita MySQL y MinIO corriendo.

## Documentación

- [docs/adr/](docs/adr/README.md): decisiones de arquitectura (ADR-001 a ADR-015).
- [docs/domain-model.md](docs/domain-model.md): modelo de dominio.
- [docs/api/](docs/api/README.md): guía de consumo de la API y colección de Postman.
- [docs/bugs-conocidos.md](docs/bugs-conocidos.md): bugs detectados y su estado.
