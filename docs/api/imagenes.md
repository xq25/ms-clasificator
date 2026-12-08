# Tipos de imagen e imágenes médicas

> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Tipos de imagen**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/medical-image-types` | Listar (paginado) |
| `GET` | `/api/medical-image-types/search/by-name` | Buscar por nombre (coincidencia parcial) |
| `GET` | `/api/medical-image-types/count` | Contar |
| `GET` | `/api/medical-image-types/{id}` | Obtener por ID |
| `GET` | `/api/medical-image-types/area/{evaluationAreaId}` | Listar por área de evaluación |
| `POST` | `/api/medical-image-types` | Crear |
| `PUT` | `/api/medical-image-types/{id}` | Actualizar |
| `DELETE` | `/api/medical-image-types/{id}` | Retirar (soft delete) |
| `POST` | `/api/medical-image-types/{id}/evaluation-area/{evaluationAreaId}` | Asignar área de evaluación |
| `DELETE` | `/api/medical-image-types/{id}/evaluation-area` | Quitar área de evaluación |

**Imágenes médicas**

| Método | Ruta | Acción |
|---|---|---|
| `POST` | `/api/medical-images/upload` | Subir una imagen (multipart) |
| `GET` | `/api/medical-images` | Listar (paginado) |
| `GET` | `/api/medical-images/count` | Contar |
| `GET` | `/api/medical-images/{id}` | Obtener por ID |
| `GET` | `/api/medical-images/image-type/{medicalImageTypeId}` | Imágenes de un tipo |
| `GET` | `/api/medical-images/clinical-record/{clinicalRecordId}` | Imágenes de una historia clínica |
| `GET` | `/api/medical-images/{id}/content` | Contenido de la imagen (bytes) |
| `GET` | `/api/medical-images/{id}/url` | URL temporal firmada (60 s) |
| `GET` | `/api/medical-images/undianosed/doctor/me/image-type/{medicalImageTypeId}/count` | Mi cola: cuántas imágenes de un tipo me faltan |
| `GET` | `/api/medical-images/undianosed/doctor/me/image-type/{medicalImageTypeId}` | Mi cola: imágenes de un tipo que aún no clasifiqué |
| `GET` | `/api/medical-images/undianosed/doctor/{doctorId}/image-type/{medicalImageTypeId}/count` | Cola del doctor: cuántas imágenes de un tipo le faltan |
| `GET` | `/api/medical-images/undianosed/doctor/{doctorId}/image-type/{medicalImageTypeId}` | Cola del doctor: imágenes de un tipo que aún no clasificó |
| `DELETE` | `/api/medical-images/{id}` | Retirar (soft delete) |

## Tipos de imagen

### Listar (paginado)

`GET {{baseUrl}}/api/medical-image-types`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `page` | query | int | opcional, por defecto `0` (mín. 0) |
| `size` | query | int | opcional, por defecto `10` (1–100) |
| `sortBy` | query | String | opcional, por defecto `id` (campo de la entidad) |
| `direction` | query | String | opcional, `asc` (defecto) o `desc` |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Tipos de imagen obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "name": "Electrocardiograma",
        "active": true
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1,
    "last": true
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Buscar por nombre (coincidencia parcial)

`GET {{baseUrl}}/api/medical-image-types/search/by-name`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `query` | query | String | obligatorio |
| `page` | query | int | opcional, por defecto `0` (mín. 0) |
| `size` | query | int | opcional, por defecto `10` (1–100) |
| `sortBy` | query | String | opcional, por defecto `id` (campo de la entidad) |
| `direction` | query | String | opcional, `asc` (defecto) o `desc` |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Resultados de búsqueda por nombre",
  "data": {
    "content": [
      {
        "id": 1,
        "name": "Electrocardiograma",
        "active": true
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1,
    "last": true
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al buscar tipos de imagen por nombre: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/medical-image-types/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de tipos de imagen",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/medical-image-types/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Devuelve también tipos retirados (`active: false`).

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Tipo de imagen obtenido exitosamente",
  "data": {
    "id": 1,
    "name": "Electrocardiograma",
    "active": true,
    "evaluationArea": {
      "id": 1,
      "codeArea": "CARDIO",
      "name": "Cardiología",
      "doctorsCount": 3
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Tipo de imagen médica no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Listar por área de evaluación

`GET {{baseUrl}}/api/medical-image-types/area/{evaluationAreaId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `evaluationAreaId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "No se encontraron tipos de imagen asociados al área de evaluación con ID: {evaluationAreaId}",
  "data": [
    {
      "id": 1,
      "name": "Electrocardiograma",
      "active": true
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

Otros mensajes de éxito posibles: `Tipos de imagen asociados al área de evaluación con ID: {evaluationAreaId} obtenidos exitosamente`

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Área de evaluación no encontrada con ID: {evaluationAreaId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/medical-image-types`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Cuerpo (`application/json`, `MedicalImageTypeCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `name` | String | obligatorio (no vacío) |

✅ Ejemplo válido:

```json
{
  "name": "Electrocardiograma"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Tipo de imagen creado exitosamente",
  "data": {
    "id": 1,
    "name": "Electrocardiograma",
    "active": true,
    "evaluationArea": {
      "id": 1,
      "codeArea": "CARDIO",
      "name": "Cardiología",
      "doctorsCount": 3
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "name": ""
}
```

```json
{
  "success": false,
  "message": "name: El nombre del tipo de imagen no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un tipo de imagen con el nombre: {name}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/medical-image-types/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `MedicalImageTypeUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `name` | String | obligatorio (no vacío) |

✅ Ejemplo válido:

```json
{
  "name": "Electrocardiograma"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Tipo de imagen actualizado exitosamente",
  "data": {
    "id": 1,
    "name": "Electrocardiograma",
    "active": true,
    "evaluationArea": {
      "id": 1,
      "codeArea": "CARDIO",
      "name": "Cardiología",
      "doctorsCount": 3
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "name": ""
}
```

```json
{
  "success": false,
  "message": "name: El nombre del tipo de imagen no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un tipo de imagen con el nombre: {name}`
- `Tipo de imagen médica no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Retirar (soft delete)

`DELETE {{baseUrl}}/api/medical-image-types/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Soft delete: retira el tipo (pierde su área). Se rechaza si tiene un dataset activo.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Tipo de imagen retirado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se puede retirar el tipo de imagen '{name}': tiene un dataset activo ('{name}'). Retire primero el dataset.`
- `Tipo de imagen médica no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Asignar área de evaluación

`POST {{baseUrl}}/api/medical-image-types/{id}/evaluation-area/{evaluationAreaId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |
| `evaluationAreaId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Área de evaluación asignada exitosamente",
  "data": {
    "id": 1,
    "name": "Electrocardiograma",
    "active": true,
    "evaluationArea": {
      "id": 1,
      "codeArea": "CARDIO",
      "name": "Cardiología",
      "doctorsCount": 3
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Tipo de imagen médica no encontrado con ID: {medicalImageTypeId}`
- `Área de evaluación no encontrada con ID: {evaluationAreaId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Quitar área de evaluación

`DELETE {{baseUrl}}/api/medical-image-types/{id}/evaluation-area`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Área de evaluación removida exitosamente",
  "data": {
    "id": 1,
    "name": "Electrocardiograma",
    "active": true,
    "evaluationArea": {
      "id": 1,
      "codeArea": "CARDIO",
      "name": "Cardiología",
      "doctorsCount": 3
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El tipo de imagen médica no tiene un área de evaluación asignada para ser eliminada`
- `Tipo de imagen médica no encontrado con ID: {medicalImageTypeId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Imágenes médicas

### Subir una imagen (multipart)

`POST {{baseUrl}}/api/medical-images/upload`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Formato `multipart/form-data`. Tipos permitidos: `image/jpeg`, `image/png`, `image/webp`, `image/tiff`, `application/dicom`; tamaño máximo 10 MB. El tipo de imagen debe estar activo.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `file` | form-data | archivo | obligatorio |
| `medicalImageTypeId` | form-data | Integer | obligatorio |
| `folder` | form-data | String | opcional, por defecto `diagnostics` |
| `clinicalRecordId` | form-data | Integer | opcional |

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Imagen médica subida exitosamente",
  "data": {
    "id": 1,
    "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
    "imageUrl": null,
    "provider": "minio",
    "contentType": "image/png",
    "medicalImageType": {
      "id": 1,
      "name": "Electrocardiograma",
      "active": true
    },
    "fileSize": 48213,
    "createdAt": "2026-11-28T15:01:16.343",
    "active": true,
    "clinicalRecord": {
      "id": 1,
      "chiefComplaint": "Dolor torácico",
      "visitDate": "2024-03-15T00:00:00.000Z"
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El archivo de imagen no puede estar vacío`
- `El tipo de imagen '{name}' está retirado`
- `Tipo de imagen no permitido: {receivedContentType}`
- `Error al subir imagen al storage: {message}`
- `Tipo de imagen medica no encontrada con ID: {medicalImageTypeId}`
- `Clinical record no encontrado con ID: {clinicalRecordId}`

**`503`:** el almacenamiento de imágenes (MinIO/S3) no responde.

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Listar (paginado)

`GET {{baseUrl}}/api/medical-images`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `page` | query | int | opcional, por defecto `0` (mín. 0) |
| `size` | query | int | opcional, por defecto `10` (1–100) |
| `sortBy` | query | String | opcional, por defecto `id` (campo de la entidad) |
| `direction` | query | String | opcional, `asc` (defecto) o `desc` |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Imágenes médicas obtenidas exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
        "provider": "minio",
        "contentType": "image/png",
        "medicalImageTypeName": "Electrocardiograma",
        "medicalImageTypeActive": true,
        "fileSize": 48213,
        "createdAt": "2026-11-28T15:01:16.343",
        "active": true
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1,
    "last": true
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/medical-images/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de imágenes médicas",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/medical-images/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Devuelve también imágenes retiradas (`active: false`). `imageUrl` es obsoleto y llega `null` (ADR-014): la imagen se pide a `GET /api/medical-images/{id}/content`.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Imagen médica obtenida exitosamente",
  "data": {
    "id": 1,
    "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
    "imageUrl": null,
    "provider": "minio",
    "contentType": "image/png",
    "medicalImageType": {
      "id": 1,
      "name": "Electrocardiograma",
      "active": true
    },
    "fileSize": 48213,
    "createdAt": "2026-11-28T15:01:16.343",
    "active": true,
    "clinicalRecord": {
      "id": 1,
      "chiefComplaint": "Dolor torácico",
      "visitDate": "2024-03-15T00:00:00.000Z"
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Imagen médica no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Imágenes de un tipo

`GET {{baseUrl}}/api/medical-images/image-type/{medicalImageTypeId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `medicalImageTypeId` | ruta | Integer | obligatorio |
| `page` | query | int | opcional, por defecto `0` (mín. 0) |
| `size` | query | int | opcional, por defecto `10` (1–100) |
| `sortBy` | query | String | opcional, por defecto `id` (campo de la entidad) |
| `direction` | query | String | opcional, `asc` (defecto) o `desc` |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Imágenes médicas obtenidas exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
        "imageUrl": null,
        "provider": "minio",
        "contentType": "image/png",
        "medicalImageType": {
          "id": 1,
          "name": "Electrocardiograma",
          "active": true
        },
        "fileSize": 48213,
        "createdAt": "2026-11-28T15:01:16.343",
        "active": true,
        "clinicalRecord": {
          "id": 1,
          "chiefComplaint": "Dolor torácico",
          "visitDate": "2024-03-15T00:00:00.000Z"
        }
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1,
    "last": true
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se encontró el tipo de imagen médica con ID: {medicalImageTypeId}`
- `Error al obtener imágenes médicas por tipo: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Imágenes de una historia clínica

`GET {{baseUrl}}/api/medical-images/clinical-record/{clinicalRecordId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `clinicalRecordId` | ruta | Integer | obligatorio |
| `page` | query | int | opcional, por defecto `0` (mín. 0) |
| `size` | query | int | opcional, por defecto `10` (1–100) |
| `sortBy` | query | String | opcional, por defecto `id` (campo de la entidad) |
| `direction` | query | String | opcional, `asc` (defecto) o `desc` |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "OK",
  "data": {
    "content": [
      {
        "id": 1,
        "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
        "provider": "minio",
        "contentType": "image/png",
        "medicalImageTypeName": "Electrocardiograma",
        "medicalImageTypeActive": true,
        "fileSize": 48213,
        "createdAt": "2026-11-28T15:01:16.343",
        "active": true
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1,
    "last": true
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se encontró el registro clínico con ID: {clinicalRecordId}`
- `Error al obtener imágenes médicas por registro clínico: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contenido de la imagen (bytes)

`GET {{baseUrl}}/api/medical-images/{id}/content`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Responde los **bytes** de la imagen (no JSON), con su `Content-Type` y las cabeceras `Cache-Control: no-store, private`, `Content-Disposition: inline` y `X-Content-Type-Options: nosniff`. Pídala con el token (p. ej. `HttpClient` con `responseType: 'blob'`) y muéstrela con un `blob:`; un `<img src>` directo no envía el token. Sirve también imágenes retiradas. Los errores sí son JSON (`ApiResponse`). Si el almacenamiento falla responde 503.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```http
HTTP/1.1 200
Content-Type: image/png
Content-Length: 48213
Cache-Control: no-store, private
Content-Disposition: inline
X-Content-Type-Options: nosniff

<bytes de la imagen>
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Imagen médica no encontrada con ID: {id}`

**`503`:** el almacenamiento de imágenes (MinIO/S3) no responde.

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### URL temporal firmada (60 s)

`GET {{baseUrl}}/api/medical-images/{id}/url`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Opcional, para casos que necesiten una URL directa (p. ej. un visor externo). La URL deja de servir a los 60 segundos y no se guarda. Prefiera `/content`. Si el almacenamiento falla responde 503.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "URL temporal generada exitosamente",
  "data": {
    "url": "http://localhost/api/minio/medical-images/diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Expires=60&X-Amz-Signature=...",
    "expiresInSeconds": 60
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Imagen médica no encontrada con ID: {id}`

**`503`:** el almacenamiento de imágenes (MinIO/S3) no responde.

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Mi cola: cuántas imágenes de un tipo me faltan

`GET {{baseUrl}}/api/medical-images/undianosed/doctor/me/image-type/{medicalImageTypeId}/count`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Conteo de la cola del doctor que hace la petición (ADR-014), para los contadores del menú. Si el usuario no es doctor: "Doctor no encontrado para el usuario actual".

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `medicalImageTypeId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Imágenes médicas pendientes de clasificar",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Doctor no encontrado para el usuario actual`
- `No se encontró el tipo de imagen médica con ID: {medicalImageTypeId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Mi cola: imágenes de un tipo que aún no clasifiqué

`GET {{baseUrl}}/api/medical-images/undianosed/doctor/me/image-type/{medicalImageTypeId}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** La cola del doctor que hace la petición (ADR-014). Si el usuario no es doctor: "Doctor no encontrado para el usuario actual".

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `medicalImageTypeId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Imágenes médicas no diagnosticadas obtenidas exitosamente",
  "data": [
    {
      "id": 1,
      "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
      "imageUrl": null,
      "provider": "minio",
      "contentType": "image/png",
      "medicalImageType": {
        "id": 1,
        "name": "Electrocardiograma",
        "active": true
      },
      "fileSize": 48213,
      "createdAt": "2026-11-28T15:01:16.343",
      "active": true,
      "clinicalRecord": {
        "id": 1,
        "chiefComplaint": "Dolor torácico",
        "visitDate": "2024-03-15T00:00:00.000Z"
      }
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Doctor no encontrado para el usuario actual`
- `No se encontró el tipo de imagen médica con ID: {medicalImageTypeId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Cola del doctor: cuántas imágenes de un tipo le faltan

`GET {{baseUrl}}/api/medical-images/undianosed/doctor/{doctorId}/image-type/{medicalImageTypeId}/count`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Mismo criterio que la cola, pero devuelve solo el número, sin URLs ni imágenes. Un doctor solo puede pedir el suyo; prefiera la ruta `doctor/me`.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `doctorId` | ruta | Integer | obligatorio |
| `medicalImageTypeId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Imágenes médicas pendientes de clasificar",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Doctor no encontrado con ID: {doctorId}`
- `No se encontró el tipo de imagen médica con ID: {medicalImageTypeId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Cola del doctor: imágenes de un tipo que aún no clasificó

`GET {{baseUrl}}/api/medical-images/undianosed/doctor/{doctorId}/image-type/{medicalImageTypeId}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Solo imágenes activas del tipo que el doctor no ha clasificado. Es la cola del "Tinder médico". Un doctor solo puede pedir la suya (otro id: "Doctor no encontrado con ID"); admin, la de cualquiera. Prefiera la ruta `doctor/me`.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `doctorId` | ruta | Integer | obligatorio |
| `medicalImageTypeId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Imágenes médicas no diagnosticadas obtenidas exitosamente",
  "data": [
    {
      "id": 1,
      "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
      "imageUrl": null,
      "provider": "minio",
      "contentType": "image/png",
      "medicalImageType": {
        "id": 1,
        "name": "Electrocardiograma",
        "active": true
      },
      "fileSize": 48213,
      "createdAt": "2026-11-28T15:01:16.343",
      "active": true,
      "clinicalRecord": {
        "id": 1,
        "chiefComplaint": "Dolor torácico",
        "visitDate": "2024-03-15T00:00:00.000Z"
      }
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Doctor no encontrado con ID: {doctorId}`
- `No se encontró el tipo de imagen médica con ID: {medicalImageTypeId}`
- `Error al obtener imágenes médicas no diagnosticadas: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Retirar (soft delete)

`DELETE {{baseUrl}}/api/medical-images/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Soft delete (ADR-013): la imagen se **retira** aunque tenga clasificaciones; su archivo se conserva y sus clasificaciones quedan congeladas. Sale de la cola y de los listados.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Imagen médica retirada exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Imagen médica no encontrada con ID: {id}`
- `La imagen excede el tamaño máximo permitido de {mAX_SIZE_BYTES10241024} MB`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---
