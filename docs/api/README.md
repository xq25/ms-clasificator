# API de ms-clasificator — guía de consumo para el front

Documentación de consumo de los 135 endpoints de ms-clasificator, generada a partir del código de `main` y verificada contra el servicio en ejecución. Cada documento por feature trae, por endpoint, la ruta, los parámetros, las reglas del cuerpo, un ejemplo válido, la respuesta exitosa, un ejemplo inválido de validación y los errores de negocio posibles.

| Documento | Contenido |
|---|---|
| [pacientes.md](pacientes.md) | Pacientes |
| [doctores-y-areas.md](doctores-y-areas.md) | Doctores, áreas de evaluación y asignación doctor–área |
| [historias-clinicas.md](historias-clinicas.md) | Historias clínicas, diagnósticos clínicos, valores de datos clínicos y datos primitivos |
| [catalogo-cie10.md](catalogo-cie10.md) | Catálogo CIE-10 y su jerarquía |
| [imagenes.md](imagenes.md) | Tipos de imagen, subida de imágenes y cola de clasificación del doctor |
| [datasets.md](datasets.md) | Datasets, categorías y diagnósticos de categoría |
| [clasificacion.md](clasificacion.md) | Clasificación por deslizamiento y sus sub-diagnósticos |
| [interno.md](interno.md) | Endpoints públicos que consume ms-security (no son para el front) |
| [ms-clasificator.postman_collection.json](ms-clasificator.postman_collection.json) | Colección de Postman (v2.1) con todos los endpoints y ejemplos |
| [ms-clasificator.postman_environment.json](ms-clasificator.postman_environment.json) | Environment de Postman de ejemplo (`baseUrl` de Docker; `token` y `secretKey` vacíos) |

---

## 1. URL base

| Entorno | URL base | Ejemplo |
|---|---|---|
| Docker (a través de nginx) | `http://localhost/api/clasificator` | `GET http://localhost/api/clasificator/api/datasets` |
| Local (`mvnw spring-boot:run`, perfil `dev`) | `http://localhost:8081` | `GET http://localhost:8081/api/datasets` |

nginx quita el prefijo `/api/clasificator` y reenvía el resto de la ruta. En los documentos las rutas se escriben como `{{baseUrl}}/api/...`.

## 2. Autenticación

Todas las rutas `/api/**`, salvo `/api/public/**`, exigen el JWT de ms-security:

```
Authorization: Bearer <JWT>
```

En cada petición, ms-clasificator le pregunta a ms-security (`authorize`) si ese usuario puede usar esa URL con ese método y quién es (ADR-014). Las respuestas de este filtro usan el mismo formato `ApiResponse` que el resto de la API (`success: false`, `message`, `timestamp`), en UTF-8:

| Caso | Código | Cuerpo |
|---|---|---|
| Sin header `Authorization` | `401` | `message`: `Token de autorización faltante` |
| Token inválido, vencido o usuario inexistente | `401` | `message`: `Token inválido o usuario no encontrado` |
| Token válido sin permiso para la ruta | `403` | `message`: el mensaje de ms-security (p. ej. `Permiso denegado`) |
| ms-security no responde o responde algo ilegible | `503` | `message`: `No se pudo validar el permiso en ms-security` |

```json
{
  "success": false,
  "message": "Token de autorización faltante",
  "timestamp": "2026-11-28T15:26:16.438"
}
```

### 2.1 Qué datos ve cada usuario (ADR-014)

ms-security decide **qué acción** puede hacer cada rol (la ruta). ms-clasificator decide **sobre qué datos**:

| Recurso | admin | Doctor | Paciente | Sin relación clínica |
|---|---|---|---|---|
| Pacientes (detalle, búsquedas por documento o userId, listado, conteo) | todos | todos | solo él | ninguno |
| Historias clínicas, datos clínicos, diagnósticos clínicos | todos | todos | solo los suyos | ninguno |
| Imágenes (detalle, `/content`, `/url`, por historia, por tipo, listado, conteo) | todas | todas | solo las de sus historias, incluido su contenido (`/content`) para verlas | ninguna |
| Cola `undianosed` y su conteo | de cualquier doctor | solo la suya | — | — |
| Clasificaciones y sub-diagnósticos | todas | consultar todas; crear y borrar solo las suyas | ninguna | ninguna |
| Crear, editar o borrar pacientes, historias, datos clínicos, diagnósticos e imágenes | sí | sí | **no** (solo consulta) | no |

- **Quién es quién:** es doctor quien tiene un registro de doctor con su `userId`, y paciente quien tiene un registro de paciente. Solo el rol `admin` da acceso total (sin distinguir mayúsculas); si además es doctor o paciente, prevalece `admin`.
- **Datos ajenos:** responden **igual que si no existieran**, con el mismo `400 "… no encontrado con ID: {id}"`. Ejemplo: un paciente que pide `GET /api/clinical-records/15` de otro paciente recibe `{"success": false, "message": "Clinical Record no encontrado con ID: 15"}`.
- **Listados y conteos** se filtran: un paciente recibe solo lo suyo y `totalElements` cuenta solo lo suyo; un usuario sin relación clínica recibe listas vacías y conteo `0`.
- **Una imagen sin historia clínica** solo la ven admin y doctores.
- **El paciente solo consulta:** crear, editar o borrar pacientes, historias (incluido cambiar el paciente de una historia), datos clínicos y diagnósticos, y subir o retirar imágenes, lo hacen admin y doctores. Aunque ms-security le dé el permiso de ruta, un paciente (o un usuario sin relación clínica) recibe `403` con `{"success": false, "message": "No tiene permiso para modificar datos clínicos"}`. El alta de pacientes que hace ms-security por los endpoints internos no se ve afectada.
- **Cola del doctor:** use `GET /api/medical-images/undianosed/doctor/me/image-type/{medicalImageTypeId}` (y `/count`). Con `{doctorId}` sigue funcionando, pero un doctor solo puede pedir la suya: otro id responde `400 "Doctor no encontrado con ID: {doctorId}"`.
- **Permisos en ms-security:** las rutas `doctor/me` necesitan permisos propios (`me` no coincide con `doctor/?`). El rol `Patient` necesita los permisos de su recorrido "Mis visitas médicas", incluido `GET /api/medical-images/?/content`; la lista completa está en ADR-014, "Requisitos de despliegue en ms-security". Si falta uno, ms-security responde `403`.
- **Clasificar** (`POST /api/image-diagnostics`): `doctorId` se mantiene en el cuerpo; un doctor debe enviar el suyo (otro id responde `400 "Doctor no encontrado con ID: {doctorId}"`). Solo admin puede clasificar en nombre de otro doctor. Borrar una clasificación, o crear y borrar sus sub-diagnósticos, solo lo puede hacer su autor (o admin).
- **Cambios de vínculo:** al dar de alta o borrar un paciente o un doctor, el cambio se ve en la siguiente petición de ese usuario.

## 3. Formato de respuesta (`ApiResponse`)

Todas las respuestas de los controladores (salvo los endpoints internos, que devuelven `true`/`false`) usan:

```json
{
  "success": true,
  "message": "Datasets obtenidos exitosamente",
  "data": { },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

- `data` no aparece cuando no hay contenido (errores y operaciones `Void` como los `DELETE`).
- `message` siempre viene, en español, listo para mostrar.
- Errores: `success: false`, sin `data`.
- En los documentos, los mensajes de error usan `{valor}` para las partes dinámicas (p. ej. `Dataset no encontrado con ID: {id}`). `{message}` es el detalle técnico que el servicio agrega ante un error inesperado.

```json
{
  "success": false,
  "message": "Dataset no encontrado con ID: 999999",
  "timestamp": "2026-11-28T15:01:16.510"
}
```

## 4. Códigos HTTP

| Código | Cuándo |
|---|---|
| `200` | Éxito (lecturas, actualizaciones, retiros/borrados y algunas altas). |
| `201` | Alta exitosa en la mayoría de los `POST` (cada endpoint indica el suyo). |
| `400` | **Validación** del cuerpo o de la paginación (`message` = `campo: mensaje, campo: mensaje`), **formato inválido** de la petición (sección 4.1) y **errores de negocio** (incluido "registro no encontrado"). |
| `404` | La **ruta** no existe. Un registro inexistente responde `400` con su mensaje. |
| `405` | Método HTTP no permitido para la ruta. |
| `413` | El archivo supera el tamaño máximo de subida. |
| `415` | `Content-Type` no soportado (p. ej. `text/plain` donde se espera JSON). |
| `401` / `403` | Filtro de seguridad (sección 2). También `403` "No tiene permiso para modificar datos clínicos" cuando un paciente intenta modificar datos clínicos (sección 2.1). |
| `503` | ms-security falló: al validar el permiso de la petición, o al dar de alta o consultar un paciente/doctor (verificar usuario, asignar rol, nombre/email; el alta no deja nada guardado). También si falla el almacenamiento de imágenes. |
| `500` | Error interno no esperado. |

### 4.1 Errores de formato de la petición

Todos responden con `ApiResponse` y un mensaje que indica qué corregir (verificado en ejecución):

| Caso | Código | `message` |
|---|---|---|
| JSON mal formado | `400` | `El cuerpo de la petición no es un JSON válido` |
| Cuerpo ausente en un `POST`/`PUT` | `400` | `Falta el cuerpo de la petición` |
| Valor de enum inexistente | `400` | `Valor inválido para 'type': 'NUMERO'. Valores permitidos: STRING, INTEGER, ...` |
| Fecha con formato distinto a `yyyy-MM-dd` | `400` | `Formato inválido para 'visitDate': '15/03/2024'. Use yyyy-MM-dd` |
| Tipo incorrecto en un campo del cuerpo | `400` | `Valor inválido para 'campo': 'valor'` |
| Id no numérico en la ruta | `400` | `El parámetro 'id' debe ser numérico (recibido: 'abc')` |
| Query param obligatorio faltante | `400` | `Falta el parámetro obligatorio 'query'` |
| Parte multipart faltante | `400` | `Falta la parte obligatoria 'file'` |
| `sortBy` con un campo que no existe | `400` | `No se puede ordenar por 'noExiste': no es un campo de Patient` |
| Ruta inexistente | `404` | `Ruta no encontrada: /api/no-existe` |
| Método no permitido | `405` | `Método PATCH no permitido para esta ruta` |
| `Content-Type` no soportado | `415` | `Content-Type 'text/plain' no soportado; use application/json, ...` |
| Archivo mayor al límite de subida | `413` | `El archivo supera el tamaño máximo permitido` |

## 5. Paginación

Los listados paginados aceptan estos query params (todos opcionales):

| Param | Defecto | Reglas | Error si no se cumple |
|---|---|---|---|
| `page` | `0` | ≥ 0 | `400` `page: debe ser mayor que o igual a 0` |
| `size` | `10` | 1–100 | `400` `size: El tamaño de página no puede superar 100 registros` |
| `sortBy` | `id` | nombre de un campo de la entidad | `400` `No se puede ordenar por '…': no es un campo de …` |
| `direction` | `asc` | `asc` o `desc` | — |

Respuesta (`data`):

```json
{
  "content": [ { "id": 5, "codeArea": "OFTALMO", "name": "Oftalmología", "doctorsCount": 0 } ],
  "page": 0,
  "size": 2,
  "totalElements": 5,
  "totalPages": 3,
  "last": false
}
```

## 6. Fechas

| Tipo | Entrada | Salida |
|---|---|---|
| Fechas (`dob`, `visitDate`) | `"yyyy-MM-dd"` → `"2024-03-15"` | ISO en UTC → `"2024-03-15T00:00:00.000Z"` |
| Fecha-hora (`createdAt`, `diagnosticDate`, `timestamp`) | — (las pone el servidor) | ISO sin zona, hora del servidor → `"2026-11-28T15:01:16.343"` |

## 7. Soft delete (retiros)

Desde ADR-011 y ADR-013, estas entidades **no se borran: se retiran** con su `DELETE`:

`Dataset`, `DatasetCategory`, `CategoryDiagnostic` (diagnóstico de categoría), `MedicalImageType`, `MedicalDiagnostic` (CIE-10), `MedicalImage`.

Qué cambia para el front:
- Los **listados y búsquedas** muestran solo registros activos.
- **Por id** se sigue viendo un tipo de imagen, diagnóstico o imagen retirados; la respuesta trae `"active": false`.
- Un registro retirado **no se puede usar en nada nuevo** (crear datasets, categorías, imágenes, clasificaciones o diagnósticos clínicos con él). Según el caso responde `"... está retirado"` o como si no existiera.
- Campos de estado en las respuestas:
  - `active` en tipos de imagen, diagnósticos CIE-10 e imágenes;
  - `medicalImageTypeActive` en el resumen de imagen (listados), para marcar imágenes cuyo tipo está retirado.
- Las **clasificaciones de una imagen retirada quedan congeladas**: se consultan, pero no se pueden borrar ni cambiar sus sub-diagnósticos.

El resto (pacientes, doctores, áreas, historias clínicas y sus datos, datos primitivos) se sigue borrando físicamente, con las reglas indicadas en cada endpoint.

## 8. Imágenes

- **Subida:** `POST /api/medical-images/upload` con `multipart/form-data`:
  - `file`: el archivo;
  - `medicalImageTypeId`: obligatorio;
  - `folder`: opcional, por defecto `diagnostics`;
  - `clinicalRecordId`: opcional.

  Tipos permitidos: `image/jpeg`, `image/png`, `image/webp`, `image/tiff`, `application/dicom`. Tamaño máximo: 10 MB.
- **Mostrar una imagen (ADR-014):** `GET /api/medical-images/{id}/content` responde los **bytes** con su `Content-Type`, sin URL y sin caché (`Cache-Control: no-store, private`).
  - Un `<img src>` directo no envía el token: pida el contenido con `HttpClient` (`responseType: 'blob'`), cree un `blob:` con `URL.createObjectURL` y libérelo con `URL.revokeObjectURL` al cambiar de imagen o salir de la pantalla.
  - Los errores sí llegan en JSON (`ApiResponse`): `400` si no existe, `503` si el almacenamiento falla.
- **`imageUrl`:** obsoleto, siempre `null`. Se mantiene en el detalle y en la cola para no romper el contrato; no lo use.
- **URL directa (opcional):** `GET /api/medical-images/{id}/url` da una URL firmada que deja de servir a los **60 segundos**. Solo para casos que necesiten una URL (p. ej. un visor externo).
- **Contadores de la cola:** `GET /api/medical-images/undianosed/doctor/me/image-type/{medicalImageTypeId}/count` devuelve solo el número (`data: 7`) del doctor que hace la petición, sin descargar la cola. La variante con `{doctorId}` exige que sea el propio (salvo admin).
- **Listados:** devuelven el resumen, sin URL.

## 9. Valores enumerados

- **`PrimitiveType`:** `STRING`, `INTEGER`, `DOUBLE`, `BOOLEAN`, `DATE`, `DATETIME`, `TIME`, `BINARY`, `TEXT`.
- **`PrimitiveUnit`:** `NONE`, `KILOGRAM`, `GRAM`, `MILLIGRAM`, `MICROGRAM`, `LITER`, `MILLILITER`, `METER`, `CENTIMETER`, `MILLIMETER`, `CELSIUS`, `FAHRENHEIT`, `MMHG`, `BPM`, `RESPIRATIONS_PER_MINUTE`, `PERCENT`, `SECOND`, `MINUTE`, `HOUR`, `DAY`, `MG_DL`, `MMOL_L`, `UNIT`, `INTERNATIONAL_UNIT`, `KG_M2`.
- **Valor de un dato clínico (`description`) según el tipo del dato primitivo:**
  - `INTEGER`: `72`;
  - `DOUBLE`: `98.6`;
  - `BOOLEAN`: `true` / `false`;
  - `DATE`: `2024-03-15`;
  - `DATETIME`: `2024-03-15T10:30:00`;
  - `TIME`: `10:30:00`;
  - `BINARY`: Base64;
  - `STRING` / `TEXT`: libre.

  Un valor en blanco se acepta en cualquier tipo.

## 10. Colección de Postman

1. Importe `ms-clasificator.postman_collection.json` (Postman → *Import*).
2. Variables de la colección:
   - `baseUrl`: `http://localhost/api/clasificator` (Docker) o `http://localhost:8081` (local);
   - `token`: el JWT de ms-security. La colección lo envía como `Bearer` en todas las peticiones, salvo las de `Endpoints internos`.
3. Cada carpeta corresponde a un documento de esta guía.
   - Cada petición trae un ejemplo de respuesta exitosa y, cuando aplica, uno de error de negocio.
   - Las peticiones marcadas con ❌ envían un cuerpo inválido y muestran el `400` de validación esperado.
   - Los ids de los ejemplos (`1`) son ilustrativos: ajústelos a datos existentes.

## 11. Regenerar esta documentación

Los documentos por feature y la colección se generan desde el código (controladores, DTOs y mensajes de los servicios) con los scripts de [`generador/`](generador/) (Python 3, sin dependencias). Si cambia un endpoint, regenérelos en lugar de editarlos a mano, para que no se desalineen. Desde la raíz del repo:

```
python docs/api/generador/extraer_mensajes.py . mensajes.json
python docs/api/generador/generar_docs.py . mensajes.json
```

Este `README.md` se mantiene a mano; `mensajes.json` es temporal y no se versiona.
