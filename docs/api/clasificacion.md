# Clasificación de imágenes (deslizamiento)

> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Clasificaciones (deslizamientos)**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/image-diagnostics` | Listar (paginado) |
| `GET` | `/api/image-diagnostics/count` | Contar |
| `GET` | `/api/image-diagnostics/{id}` | Obtener por ID |
| `GET` | `/api/image-diagnostics/doctor/{doctorId}` | Listar por doctor |
| `GET` | `/api/image-diagnostics/image/{medicalImageId}` | Clasificaciones de una imagen |
| `POST` | `/api/image-diagnostics` | Clasificar una imagen (deslizamiento) |
| `DELETE` | `/api/image-diagnostics/{id}` | Eliminar una clasificación |

**Sub-diagnósticos de una clasificación**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/image-doctor-diagnostics` | Listar (paginado) |
| `GET` | `/api/image-doctor-diagnostics/count` | Contar |
| `GET` | `/api/image-doctor-diagnostics/{id}` | Obtener por ID |
| `GET` | `/api/image-doctor-diagnostics/image-diagnostic/{imageDiagnosticId}` | Sub-diagnósticos de una clasificación |
| `POST` | `/api/image-doctor-diagnostics` | Agregar un sub-diagnóstico a una clasificación |
| `DELETE` | `/api/image-doctor-diagnostics/{id}` | Quitar un sub-diagnóstico de una clasificación |

## Clasificaciones (deslizamientos)

### Listar (paginado)

`GET {{baseUrl}}/api/image-diagnostics`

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
  "message": "Diagnósticos de imagen obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "doctorId": 1,
        "medicalImageId": 1,
        "diagnosticDate": "2026-11-28T15:01:16.343",
        "datasetCategoryId": 1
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

`GET {{baseUrl}}/api/image-diagnostics/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de diagnósticos de imagen",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/image-diagnostics/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnóstico de imagen encontrado exitosamente",
  "data": {
    "id": 1,
    "doctor": {
      "id": 1,
      "code": "MED-01",
      "userId": "69e1b37c482e1e8bb42296f4"
    },
    "medicalImg": {
      "id": 1,
      "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
      "provider": "minio",
      "contentType": "image/png",
      "medicalImageTypeName": "Electrocardiograma",
      "medicalImageTypeActive": true,
      "fileSize": 48213,
      "createdAt": "2026-11-28T15:01:16.343",
      "active": true
    },
    "diagnosticDate": "2026-11-28T15:01:16.343",
    "datasetCategory": {
      "id": 1,
      "name": "Patológico",
      "numValue": 1
    },
    "diagnostics": [
      {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
        "active": true
      }
    ]
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Diagnóstico de imagen no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Listar por doctor

`GET {{baseUrl}}/api/image-diagnostics/doctor/{doctorId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `doctorId` | ruta | Integer | obligatorio |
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
        "doctorId": 1,
        "medicalImageId": 1,
        "diagnosticDate": "2026-11-28T15:01:16.343",
        "datasetCategoryId": 1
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

### Clasificaciones de una imagen

`GET {{baseUrl}}/api/image-diagnostics/image/{medicalImageId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `medicalImageId` | ruta | Integer | obligatorio |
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
        "doctorId": 1,
        "medicalImageId": 1,
        "diagnosticDate": "2026-11-28T15:01:16.343",
        "datasetCategoryId": 1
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

### Clasificar una imagen (deslizamiento)

`POST {{baseUrl}}/api/image-diagnostics`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Un deslizamiento = un POST. El tipo de la imagen debe tener dataset activo y área de evaluación; el doctor debe pertenecer a esa área; la categoría debe ser del dataset activo; un doctor clasifica una imagen una sola vez; la imagen no puede estar retirada; un doctor solo clasifica con su propio `doctorId` (admin puede hacerlo por otro, ADR-014). La respuesta trae en `diagnostics` la definición de la categoría vigente al deslizar.

**Cuerpo (`application/json`, `ImageClassificationCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `doctorId` | Integer | obligatorio |
| `medicalImgId` | Integer | obligatorio |
| `datasetCategoryId` | Integer | obligatorio |

✅ Ejemplo válido:

```json
{
  "doctorId": 1,
  "medicalImgId": 1,
  "datasetCategoryId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Diagnóstico de imagen creado exitosamente",
  "data": {
    "id": 1,
    "doctor": {
      "id": 1,
      "code": "MED-01",
      "userId": "69e1b37c482e1e8bb42296f4"
    },
    "medicalImg": {
      "id": 1,
      "imageKey": "diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png",
      "provider": "minio",
      "contentType": "image/png",
      "medicalImageTypeName": "Electrocardiograma",
      "medicalImageTypeActive": true,
      "fileSize": 48213,
      "createdAt": "2026-11-28T15:01:16.343",
      "active": true
    },
    "diagnosticDate": "2026-11-28T15:01:16.343",
    "datasetCategory": {
      "id": 1,
      "name": "Patológico",
      "numValue": 1
    },
    "diagnostics": [
      {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
        "active": true
      }
    ]
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{}
```

```json
{
  "success": false,
  "message": "doctorId: El ID del doctor no puede ser nulo, medicalImgId: El ID de la imagen médica no puede ser nulo, datasetCategoryId: El ID de la categoría hacia la que se desliza la imagen no puede ser nulo",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `La imagen médica {id} está retirada`
- `El tipo de imagen médica no tiene un dataset configurado; no se puede clasificar`
- `El tipo de imagen médica no tiene un área de evaluación asignada, no hay personal autorizado para su clasificacion`
- `El doctor no tiene autorización para diagnosticar ese tipo de imagen médica`
- `La categoría no pertenece al dataset '{name}' del tipo de imagen`
- `Doctor no encontrado con ID: {doctorId}`
- `Imagen médica no encontrada con ID: {medicalImgId}`
- `Categoría no encontrada con ID: {datasetCategoryId}`
- `Ya existe un diagnóstico dado por ese doctor a esa imagen médica`
- `La categoría "{name}" no tiene sub-diagnósticos; no se puede clasificar en ella` (la categoría no tiene sub-diagnósticos vigentes al deslizar)

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Eliminar una clasificación

`DELETE {{baseUrl}}/api/image-diagnostics/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** No se puede borrar si la imagen está retirada (clasificación congelada). Un doctor solo borra las suyas (ADR-014).

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnóstico de imagen eliminado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `La imagen médica {id} está retirada`
- `Diagnóstico de imagen no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Sub-diagnósticos de una clasificación

### Listar (paginado)

`GET {{baseUrl}}/api/image-doctor-diagnostics`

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
  "message": "Diagnósticos de imágenes obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "imageDiagnosticId": 1,
        "medicalDiagnostic": {
          "id": 1,
          "diagnosticCode": "I21",
          "diagnosticName": "Infarto agudo de miocardio",
          "active": true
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

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/image-doctor-diagnostics/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de diagnósticos de imágenes",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/image-doctor-diagnostics/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnóstico encontrado",
  "data": {
    "id": 1,
    "imageDiagnostic": {
      "id": 1,
      "doctorId": 1,
      "medicalImageId": 1,
      "diagnosticDate": "2026-11-28T15:01:16.343",
      "datasetCategoryId": 1
    },
    "medicalDiagnostic": {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Diagnóstico de imagen no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Sub-diagnósticos de una clasificación

`GET {{baseUrl}}/api/image-doctor-diagnostics/image-diagnostic/{imageDiagnosticId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `imageDiagnosticId` | ruta | Integer | obligatorio |
| `page` | query | int | opcional, por defecto `0` (mín. 0) |
| `size` | query | int | opcional, por defecto `10` (1–100) |
| `sortBy` | query | String | opcional, por defecto `id` (campo de la entidad) |
| `direction` | query | String | opcional, `asc` (defecto) o `desc` |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnósticos obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "imageDiagnosticId": 1,
        "medicalDiagnostic": {
          "id": 1,
          "diagnosticCode": "I21",
          "diagnosticName": "Infarto agudo de miocardio",
          "active": true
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

- `ImageClassification no encontrado con ID: {imageDiagnosticId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Agregar un sub-diagnóstico a una clasificación

`POST {{baseUrl}}/api/image-doctor-diagnostics`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Detalle opcional: el diagnóstico debe estar en la definición de la categoría vigente al deslizar. No se permite si la imagen está retirada.

**Cuerpo (`application/json`, `ClassificationDiagnosisCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `imageDiagnosticId` | Integer | obligatorio |
| `medicalDiagnosticId` | Integer | obligatorio |

✅ Ejemplo válido:

```json
{
  "imageDiagnosticId": 1,
  "medicalDiagnosticId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Diagnóstico asignado exitosamente",
  "data": {
    "id": 1,
    "imageDiagnostic": {
      "id": 1,
      "doctorId": 1,
      "medicalImageId": 1,
      "diagnosticDate": "2026-11-28T15:01:16.343",
      "datasetCategoryId": 1
    },
    "medicalDiagnostic": {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{}
```

```json
{
  "success": false,
  "message": "imageDiagnosticId: el id del diagnostico de la imagen no puede ser nulo, medicalDiagnosticId: el id del diagnostico medico no puede ser nulo",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `La imagen médica {id} está retirada`
- `Este diagnóstico ya fue asignado a la imagen`
- `El diagnóstico no pertenece a la categoría '{name}' de la clasificación`
- `El tipo de imagen médica no tiene un dataset configurado`
- `El diagnóstico no pertenece a ninguna categoría del dataset '{name}'`
- `La imagen tiene diagnósticos que no pertenecen a ninguna categoría del dataset; no se pueden agregar más`
- `La imagen ya está clasificada en la categoría '{name}'; todos sus diagnósticos deben ser de la misma categoría`
- `ImageClassification no encontrado con ID: {imageDiagnosticId}`
- `MedicalDiagnostic no encontrado con ID: {medicalDiagnosticId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Quitar un sub-diagnóstico de una clasificación

`DELETE {{baseUrl}}/api/image-doctor-diagnostics/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** No se permite si la imagen de la clasificación está retirada.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnóstico eliminado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `La imagen médica {id} está retirada`
- `Diagnóstico de imagen no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---
