# ADR-014: Pertenencia de los datos clínicos y entrega protegida de imágenes

- **Estado:** Aceptado (2026-12-05; implementación en 5 fases, todas hechas al 2026-12-06)
- **Fecha:** 2026-12-05
- **Área:** Seguridad / Arquitectura
- **Extiende:** [ADR-012](ADR-012-puertos-hacia-servicios-externos.md) (puertos de identidad y almacenamiento) y [ADR-009](ADR-009-errores-de-servicios-externos.md) (errores de ms-security).
- **Origen:** revisión de exposición de imágenes hecha desde el front (`demo-angular-nuevo`), 2026-12-05.

## Contexto

La revisión encontró que el acceso a los datos clínicos se controla **solo por ruta**:

- **Qué se valida hoy.** `SecurityInterceptor` pregunta a ms-security (`permissions-validation`) si el rol puede usar `MÉTODO URL` y recibe solo `true`/`false`. ms-clasificator no sabe **quién** hace la petición, y ningún servicio comprueba si el dato pertenece al usuario.
- **Hay acceso a datos ajenos (IDOR).** El rol Patient tiene, entre otros:
  - `GET /api/medical-images/?`
  - `GET /api/medical-images/clinical-record/?`
  - `GET /api/clinical-records/?`
  - `GET /api/patients/?`

  Como los ids son enteros consecutivos, un paciente puede recorrerlos y ver imágenes e historias de otros pacientes. Del mismo modo, cualquier doctor puede pedir la cola de otro cambiando el `doctorId` de la ruta.
- **Las imágenes se entregan como URL pre-firmada de MinIO válida por 7 días** (`MinioImageStorage.generatePublicUrl`, `expiry(7, DAYS)`):
  - quien tenga la URL ve la imagen sin sesión, incluso después de cerrar sesión o de perder el permiso;
  - la cola del doctor devuelve una URL por imagen pendiente, aunque se muestra una sola.
- **El token no se puede validar localmente.** ms-security firma el JWT con una clave aleatoria que genera al arrancar (`Keys.secretKeyFor(HS512)`), así que ms-clasificator no puede verificarlo por su cuenta. El token trae `id`, `name` y `email`, pero no los roles.
- **Requisito del equipo:** las imágenes deben quedar **protegidas pero no inaccesibles**, y debe poder **cambiarse de bucket o de proveedor** (MinIO, S3, R2) en cualquier momento.

El bucket ya es privado: sin firma responde 403, lo que se verificó directo a MinIO y por nginx.

## Decisión

### 1. Identidad por petición (`Actor`)

- **ms-security** agrega `POST /api/public/security/authorize`.
  - Recibe el mismo cuerpo `{url, method}` y el mismo token, y aplica la misma regla que `permissions-validation`.
  - Responde `{allowed, userId, roles[]}`.
  - `permissions-validation` se mantiene sin cambios, por compatibilidad.
- **`SecurityInterceptor`** usa `authorize`. Es la misma llamada que hoy, así que no agrega latencia. Si la respuesta es `allowed`, arma un `Actor` de alcance de petición:
  - `userId` y `roles` (de ms-security);
  - `doctorId` (de `doctors.user_id`) y `patientId` (de `patients.user_id`).
- `doctorId` y `patientId` se guardan en una caché en memoria por `userId` con vencimiento corto (5 min). Se usa una implementación propia o el caché simple de Spring, **sin dependencias nuevas** (ADR-004).
- **Si ms-security falla,** se responde según ADR-009.

### 2. Reglas de pertenencia (`AccessPolicy`)

ms-security sigue decidiendo **qué acción** puede hacer un rol. ms-clasificator decide **sobre qué datos**. Las reglas viven en una sola clase, `AccessPolicy`, que usan los servicios (capa de aplicación), no los controladores.

| Recurso | `admin` | Doctor | Paciente |
|---|---|---|---|
| Paciente | todos | **todos** | solo él mismo |
| Historia clínica, datos clínicos (`PatientDatum`), diagnósticos (`Diagnosis`) | todos | **todos** | solo los suyos |
| Imagen médica (detalle, contenido, por historia) | todas | todas las de historias visibles para él (es decir, todas) | solo las de sus historias |
| Cola del doctor (`undianosed`) | cualquier doctor | **solo la suya**: el `doctorId` sale del `Actor`; si la ruta trae otro, "no encontrado" | no aplica |
| Clasificaciones y sub-diagnósticos | todas | consultar todas; crear y borrar solo las suyas | no aplica |

- **Acceso total:** solo el rol `admin` (confirmado por el equipo el 2026-12-05). Si un usuario tiene `admin` y además está ligado a un paciente o a un doctor, prevalece `admin`.
- **Alcance del doctor:** ve a **todos los pacientes**, decidido por el equipo el 2026-12-05. Así puede abrir la historia de un paciente nuevo que todavía no tiene imágenes.
- **Listados:** se filtran por actor. Por ejemplo, `GET /api/clinical-records` devuelve a un paciente solo las suyas, y `GET /api/patients` solo lo devuelve a él.
- **Datos ajenos:** se responden **igual que si no existieran**, con el mismo `400 "… no encontrado con ID: {id}"` que ya usa la API. Así nadie puede recorrer ids para descubrir qué existe (confirmado por el equipo el 2026-12-05).
- **Usuarios sin relación clínica** (ni `admin`, ni doctor, ni paciente) no ven datos clínicos aunque tengan el permiso de ruta.

### 3. Entrega protegida de imágenes, independiente del proveedor

- **Puerto `ImageStorage`:** se agrega `StoredImage open(String imageKey)`, que devuelve el flujo, el `contentType` y el tamaño. Lo implementan `MinioImageStorage` y `S3ImageStorage`.
- **Nuevo `GET /api/medical-images/{id}/content`:**
  1. aplica `AccessPolicy`;
  2. lee por el puerto;
  3. envía la imagen con `Cache-Control: private, no-store`, `Content-Disposition: inline` y `X-Content-Type-Options: nosniff`.
- **Opcional, `GET /api/medical-images/{id}/url`:** URL pre-firmada de **60 segundos**, con la misma regla. Es para casos que necesiten una URL directa (por ejemplo, un visor DICOM externo). Ninguna otra respuesta trae URLs.
- **`imageUrl`:** queda **obsoleto** en los DTO y se envía `null`. El campo se mantiene para no romper el contrato (convención de ADR-003). Se quita de la cola y del detalle.
- **Cambiar de bucket o de proveedor** es solo configuración, porque el front y las reglas no dependen del almacenamiento. Mientras se copian los archivos, cada imagen se lee del proveedor indicado en su columna `provider`, así que conviven el proveedor viejo y el nuevo.
- **Infraestructura** (`docker-compose.yml`, `nginx.conf`, `.env`, en la raíz de `Backend-Proyect`):
  - quitar la ruta `/api/minio` y la ruta `^/(diagnostics|labels|thumbnails)/` de nginx;
  - no publicar los puertos 9000/9001 de MinIO;
  - cambiar las credenciales por defecto;
  - crear un usuario de MinIO para ms-clasificator con permisos solo sobre `medical-images`.

### 4. Front (`demo-angular-nuevo`)

- **Directiva `appSecureImage`:** pide `/content` con `HttpClient`, que agrega el token, y muestra la imagen con un `blob:` que se libera al cambiar de imagen o al salir de la pantalla. La clasificación precarga la siguiente imagen.
- **Contadores del menú y del Panel:** dejan de descargar la cola completa y usan un endpoint de conteo, `GET /api/medical-images/undianosed/doctor/me/image-type/{t}/count`.

## Plan por fases

| Fase | Contenido | Repositorio |
|---|---|---|
| 0 | Infraestructura: credenciales, puertos y rutas de nginx de MinIO; sacar el `.env` versionado del repo raíz | `Backend-Proyect` (raíz, `xq25/Contenerizacion`) |
| 1 | `authorize` en ms-security, `Actor` en ms-clasificator | ms-security, ms-clasificator |
| 2 | `AccessPolicy` y filtrado en pacientes, historias, datos clínicos, diagnósticos, imágenes y clasificaciones; cola por `Actor` | ms-clasificator |
| 3 | `ImageStorage.open`, `/content`, `/url` opcional, `imageUrl` obsoleto, endpoint de conteo | ms-clasificator |
| 4 | `appSecureImage`, contadores con el endpoint de conteo | demo-angular-nuevo |

Cada fase entra por PR (ADR-006). Las fases 2 y 3 llevan pruebas por regla (ADR-008).

### Estado de implementación

| Fase | Estado |
|---|---|
| 0 | Hecha: `xq25/Contenerizacion` PR #2; PR #3 quitó `location /api/minio` de nginx |
| 1 | Hecha: ms-security PR #12; ms-clasificator PR #69 |
| 2 | Hecha: ms-clasificator PR #69 |
| 3 | Hecha: ms-clasificator PR #68 |
| 4 | Hecha: front (`xq25/Image_Clasificator`) PR #12; PR #13 quitó la transición (fallback a `imageUrl`, conteo por cola y excepción del 404) |
| Cola por `doctor/me` en el front | Hecha: front PR #14. La cola y los contadores pasan a `undianosed/doctor/me/image-type/{t}` y `/count` |
| Visor de imágenes del paciente en el front | En curso: rama `feat/visor-paciente` de `xq25/Image_Clasificator`. El paciente ve las imágenes de sus visitas en "Mis visitas médicas" (requiere los permisos de Patient de la sección siguiente) |

### Requisitos de despliegue en ms-security

- **Permisos de las rutas `doctor/me`:** `ValidatorsService` de ms-security solo reemplaza por `?` los ids numéricos o de 24 caracteres hexadecimales, así que `me` no coincide con el permiso `doctor/?`. Hay que crear dos permisos (modelo `MedicalImage`) y asignarlos a `admin` y `Doctor`:
  - `GET /api/medical-images/undianosed/doctor/me/image-type/?`
  - `GET /api/medical-images/undianosed/doctor/me/image-type/?/count`
- **`/content` para el paciente (decidido):** el paciente **sí** ve las imágenes de sus propias historias clínicas, pero **no** las clasificaciones de los doctores. ms-clasificator ya lo aplica con `AccessPolicy` (una imagen ajena o sin historia responde "no encontrada"). Requiere asignar a `Patient` el permiso `GET /api/medical-images/?/content` (modelo `MedicalImage`); sin él, ms-security responde `403`. Los permisos de clasificaciones (`/api/image-diagnostics`, `/api/image-doctor-diagnostics`) no se le asignan.
- **Permisos del rol `Patient` para "Mis visitas médicas":** el recorrido del paciente (menú "Mi salud" → lista de sus visitas → detalle de la visita) usa estas rutas, todas `GET`. Se verificaron contra los controladores de ms-clasificator y las llamadas del front (`side-bar.service.ts`, `clinicalRecords/list` e `info`, directiva `appSecureImage`). Como `ValidatorsService` reemplaza por `?` cada grupo de dígitos y cada id hexadecimal de 24 caracteres, el documento `CC10203040` queda como `CC?`; por eso hay un permiso por tipo de documento (`CC` y `TI`, los que acepta `PatientCreateDTO`).

  | Permiso | Modelo (sugerido) | Para qué |
  |---|---|---|
  | `GET /api/patients/user-id/?` | `Patient` | Menú: obtiene el documento del paciente a partir de su usuario |
  | `GET /api/patients/document/CC?` | `Patient` | Lista: busca al paciente por documento (cédula) |
  | `GET /api/patients/document/TI?` | `Patient` | Lista: busca al paciente por documento (tarjeta de identidad) |
  | `GET /api/clinical-records/patient/?` | `ClinicalRecord` | Lista: sus visitas, paginadas |
  | `GET /api/clinical-records/?` | `ClinicalRecord` | Detalle de la visita |
  | `GET /api/patients/?` | `Patient` | Detalle: datos del paciente |
  | `GET /api/patient-datums/clinical-record/?` | `PatientDatum` | Detalle: datos clínicos de la visita |
  | `GET /api/diagnosis/clinical-record/?` | `Diagnosis` | Detalle: diagnósticos de la visita |
  | `GET /api/medical-images/clinical-record/?` | `MedicalImage` | Detalle: imágenes de la visita |
  | `GET /api/medical-images/?/content` | `MedicalImage` | Visor: bytes de cada imagen |

  El menú consulta además `GET /api/public/internal/exist-relation-patient/{userId}`, que es público y no necesita permiso. El nombre del modelo debe seguir al de los permisos que ya existen para esas rutas en ms-security.

### Decisiones de implementación (fases 1 y 2, 2026-12-06)

- **Dónde vive:** `identity` (ADR-001). `Actor` en `identity/domain`; puerto `CurrentActor` (los servicios no importan Spring Web, ADR-012) con adaptador `RequestCurrentActor`, que lee el atributo que deja el `SecurityInterceptor`; `ActorDirectory` (caché `ConcurrentHashMap` de 5 min, sin librerías); `AccessPolicy` en `identity/application`.
- **Sin petición = sistema:** los endpoints internos (`/api/public/**`) no pasan por el interceptor y corren como `Actor.SYSTEM`, sin reglas.
- **Doctor y paciente por vínculo, no por rol:** es doctor quien tiene fila en `doctors` con su `userId` (ídem paciente). De los roles solo se usa `admin`.
- **Caché:** las altas y bajas de doctores y pacientes invalidan la entrada del usuario, para que el vínculo nuevo se vea en la siguiente petición.
- **Códigos del filtro:** sin token o token inválido (`userId: null`) → `401`; token válido sin permiso de ruta → `403`; ms-security caído o respuesta ilegible → `503` (ADR-009). Antes: `403`, `403` y `401`.
- **`doctorId` en `POST /api/image-diagnostics`:** se mantiene. Un doctor que envía otro id recibe "Doctor no encontrado con ID"; solo `admin` clasifica en nombre de otro doctor.
- **Rutas nuevas:** `GET /api/medical-images/undianosed/doctor/me/image-type/{t}` y `/count`.
- **Imagen sin historia clínica:** solo la ven admin y doctores.

### Escrituras del paciente (2026-12-08)

En la prueba del visor, un usuario que tenía los roles `Patient` y `Doctor` veía los botones de escritura en "Mis visitas médicas". Se sospechó que el rol `Patient` tenía permisos de escritura, pero al revisarlo en ms-security no los tenía: los botones venían de su rol `Doctor` (de los 11 usuarios con `Patient`, 9 también son doctores). Aun así, `AccessPolicy` solo limitaba las escrituras a los datos propios, así que un permiso mal asignado al rol `Patient` habría dejado al paciente modificar su información clínica. Se ajustaron las dos capas:

- **ms-security:** a `Patient` se le quitaron 8 permisos de lectura que no usa su recorrido (de 25 a 17): quedan las 10 rutas de "Mis visitas médicas" y las de perfil y fotos. Para probar como paciente hay que usar un usuario que solo tenga el rol `Patient`.
- **ms-clasificator (defensa propia):** `AccessPolicy.requireClinicalWrite()` deja crear, editar o borrar pacientes, historias (incluido `changePatient`), datos clínicos y diagnósticos, y subir o retirar imágenes, solo a `admin`, doctores y `Actor.SYSTEM`. Un paciente o un usuario sin relación clínica recibe `403` "No tiene permiso para modificar datos clínicos" (`ForbiddenActionException`, traducida por el `GlobalExceptionHandler`), aunque ms-security le dé la ruta. La verificación va al inicio del método, antes de cualquier consulta. Las clasificaciones ya estaban limitadas por `canActAsDoctor`.
- Esto amplía la regla "ms-security decide la acción, ms-clasificator los datos": para los datos clínicos, ms-clasificator también rechaza la acción del paciente.

## Alternativas consideradas

- **Leer la claim `id` del JWT sin ms-security,** después de que la validó en la misma petición. Es seguro para el `userId`, pero el token no trae roles, y saber quién es `admin` quedaría inferido. Se descarta en favor de `authorize`.
- **Clave JWT compartida para validar localmente.** Obliga a cambiar cómo ms-security genera la clave y a distribuir un secreto. Se puede revisar más adelante.
- **Mantener las URLs pre-firmadas y solo acortarlas.** Las URLs seguirían sirviendo sin sesión mientras duran y saldrían en listados y colas. Queda solo como el endpoint opcional `/url` de 60 segundos.
- **nginx `auth_request` + `X-Accel-Redirect`.** Es eficiente, pero suma complejidad de infraestructura y acopla nginx al proveedor de almacenamiento.
- **Restringir al doctor a los pacientes de sus áreas.** El equipo lo descartó, porque impediría atender a pacientes nuevos sin imágenes.

## Consecuencias

- **Datos ajenos:** un paciente deja de ver datos de otros pacientes, que es el objetivo. Para `admin` y para el doctor no cambia lo que ven, salvo la cola de otros doctores.
- **Rendimiento:** una búsqueda en caché por petición, y las imágenes (máx. 10 MB) pasan por ms-clasificator.
- **Contrato:** sin cambios en rutas ni campos existentes. `imageUrl` pasa a `null` (obsoleto) y se agregan `/content`, `/url` y `/count`.
- **Documentación:** hay que actualizar `docs/api`, la colección de Postman y las pruebas de los servicios afectados.
- **Pendientes fuera de este ADR:**
  - limpiar el EXIF de los JPEG y anonimizar el DICOM al subir;
  - validar el tipo de archivo por su contenido real;
  - cifrado en reposo;
  - registro de quién vio cada imagen;
  - qué hacer con el archivo de una imagen retirada (pendiente de ADR-013).
