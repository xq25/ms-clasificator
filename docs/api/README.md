# API de ms-clasificator — guía de consumo para el front

Documentación de consumo de los 131 endpoints de ms-clasificator, generada a partir del código de `main` y verificada contra el servicio en ejecución. Cada documento por feature trae, por endpoint, la ruta, los parámetros, las reglas del cuerpo, un ejemplo válido, la respuesta exitosa, un ejemplo inválido de validación y los errores de negocio posibles.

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

En cada petición, ms-clasificator le pregunta a ms-security si ese usuario puede usar esa URL con ese método. Las respuestas de este filtro **no** usan el formato `ApiResponse`; traen solo `message`:

| Caso | Código | Cuerpo |
|---|---|---|
| Sin header `Authorization` | `401` | `{"message": "Token de autorización faltante"}` |
| Token inválido, vencido o sin permiso para la ruta | `403` | `{"message": "<mensaje de ms-security>"}` (p. ej. `Token inválido o usuario no encontrado`) |
| ms-security no respondió o rechazó la validación | `401` | `{"message": "Error al validar permisos"}` |
| ms-security respondió vacío | `500` | `{"message": "Respuesta inválida del servicio de seguridad"}` |

> ⚠️ Estas respuestas salen con `Content-Type: application/json;charset=ISO-8859-1`, así que las tildes llegan en ISO-8859-1 (bug #25 en [bugs-conocidos.md](../bugs-conocidos.md)). Decida el flujo por el **código HTTP**, no por el texto.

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
| `400` | **Validación** del cuerpo o de la paginación (`message` = `campo: mensaje, campo: mensaje`) y **errores de negocio** (incluido "no encontrado": el servicio no usa `404`). |
| `401` / `403` | Filtro de seguridad (sección 2). |
| `503` | ms-security falló al dar de alta o consultar un paciente/doctor (verificar usuario, asignar rol, nombre/email). El alta no deja nada guardado. |
| `500` | Error interno… y hoy también varios errores de formato del cliente (ver abajo). |

### Errores de formato que hoy responden `500` (bug #24)

El manejador global trata como "error interno" las excepciones que Spring lanza antes de llegar al servicio. Verificado en ejecución: estos casos responden `500` con `"Error interno del servidor. Por favor intente más tarde."`:

| Caso | Ejemplo |
|---|---|
| JSON mal formado | `{"name": "x",` |
| Valor de enum inexistente | `"type": "NUMERO"` en un dato primitivo |
| Fecha con formato distinto a `yyyy-MM-dd` | `"visitDate": "15/03/2024"` |
| Id no numérico en la ruta | `GET /api/datasets/abc` |
| Query param obligatorio faltante | `GET /api/patients/search/by-document` sin `query` |
| `sortBy` con un campo que no existe | `?sortBy=noExiste` |
| Ruta o método inexistentes | `GET /api/no-existe`, `PATCH /api/datasets/1` |
| Multipart incompleto | subida sin `file` o sin `medicalImageTypeId` |
| `Content-Type` distinto de JSON | `text/plain` en un `POST` |

Hasta que se corrija, valide estos formatos en el front antes de enviar.

## 5. Paginación

Los listados paginados aceptan estos query params (todos opcionales):

| Param | Defecto | Reglas | Error si no se cumple |
|---|---|---|---|
| `page` | `0` | ≥ 0 | `400` `page: debe ser mayor que o igual a 0` |
| `size` | `10` | 1–100 | `400` `size: El tamaño de página no puede superar 100 registros` |
| `sortBy` | `id` | nombre de un campo de la entidad | `500` si el campo no existe (bug #24) |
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
- **`imageUrl`:** es una URL pre-firmada de MinIO válida por 7 días; no se guarda. Pídala de nuevo (`GET /api/medical-images/{id}`) cuando la necesite.
- **Listados:** devuelven el resumen, sin URL. El detalle por id trae la URL.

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
