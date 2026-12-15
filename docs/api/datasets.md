# Datasets, categorías y diagnósticos de categoría

> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Datasets**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/datasets` | Listar (paginado) |
| `GET` | `/api/datasets/count` | Contar |
| `GET` | `/api/datasets/{id}` | Obtener por ID |
| `GET` | `/api/datasets/diagnostic/{medicalDiagnosticId}` | Datasets de un diagnóstico padre |
| `GET` | `/api/datasets/image-type/{medicalImageTypeId}` | Dataset activo de un tipo de imagen |
| `POST` | `/api/datasets` | Crear |
| `PUT` | `/api/datasets/{id}` | Actualizar |
| `DELETE` | `/api/datasets/{id}` | Retirar (soft delete) |

**Categorías de dataset**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/dataset-categories` | Listar (paginado) |
| `GET` | `/api/dataset-categories/count` | Contar |
| `GET` | `/api/dataset-categories/{id}` | Obtener por ID |
| `GET` | `/api/dataset-categories/dataset/{datasetId}` | Categorías de un dataset |
| `POST` | `/api/dataset-categories` | Crear |
| `PUT` | `/api/dataset-categories/{id}` | Actualizar |
| `DELETE` | `/api/dataset-categories/{id}` | Retirar (soft delete) |

**Diagnósticos de categoría**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/diagnostic-category-datasets` | Listar (paginado) |
| `GET` | `/api/diagnostic-category-datasets/count` | Contar |
| `GET` | `/api/diagnostic-category-datasets/{id}` | Obtener por ID |
| `GET` | `/api/diagnostic-category-datasets/dataset-category/{datasetCategoryId}` | Diagnósticos de una categoría |
| `POST` | `/api/diagnostic-category-datasets` | Agregar un diagnóstico a una categoría |
| `DELETE` | `/api/diagnostic-category-datasets/{id}` | Retirar (soft delete) |

## Datasets

### Listar (paginado)

`GET {{baseUrl}}/api/datasets`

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
  "message": "Datasets obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "name": "Arritmias ECG",
        "medicalDiagnostic": {
          "id": 1,
          "diagnosticCode": "I21",
          "diagnosticName": "Infarto agudo de miocardio",
          "active": true
        },
        "medicalImageType": {
          "id": 1,
          "name": "Electrocardiograma",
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

`GET {{baseUrl}}/api/datasets/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de Datasets",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/datasets/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Dataset encontrado",
  "data": {
    "id": 1,
    "name": "Arritmias ECG",
    "medicalDiagnostic": {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    },
    "medicalImageType": {
      "id": 1,
      "name": "Electrocardiograma",
      "active": true
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Dataset no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Datasets de un diagnóstico padre

`GET {{baseUrl}}/api/datasets/diagnostic/{medicalDiagnosticId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `medicalDiagnosticId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "No se encontraron Datasets para clasificar el diagnóstico médico con ID: {medicalDiagnosticId}",
  "data": [
    {
      "id": 1,
      "name": "Arritmias ECG",
      "medicalDiagnostic": {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
        "active": true
      },
      "medicalImageType": {
        "id": 1,
        "name": "Electrocardiograma",
        "active": true
      }
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

Otros mensajes de éxito posibles: `Datasets encontrados para el diagnóstico médico con ID: {medicalDiagnosticId}`

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Diagnóstico médico no encontrado con ID: {medicalDiagnosticId}`
- `Error al buscar configuraciones por ID de diagnóstico médico: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Dataset activo de un tipo de imagen

`GET {{baseUrl}}/api/datasets/image-type/{medicalImageTypeId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `medicalImageTypeId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Dataset encontrado para el tipo de imagen medica con ID: {medicalImageTypeId}",
  "data": {
    "id": 1,
    "name": "Arritmias ECG",
    "medicalDiagnostic": {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    },
    "medicalImageType": {
      "id": 1,
      "name": "Electrocardiograma",
      "active": true
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Tipo sin dataset — `200`:** no es un error. Responde `success: true` con `data: null` (bug #28):

```json
{
  "success": true,
  "message": "El tipo de imagen medica con ID: {medicalImageTypeId} no tiene un Dataset asignado",
  "data": null,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Tipo de imagen medica no encontrada con ID: {medicalImageTypeId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/datasets`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Cuerpo (`application/json`, `DatasetCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `name` | String | obligatorio, obligatorio (no vacío) |
| `medicalDiagnosticId` | Integer | mínimo 1, obligatorio |
| `medicalImageTypeId` | Integer | obligatorio |

✅ Ejemplo válido:

```json
{
  "name": "Arritmias ECG",
  "medicalDiagnosticId": 1,
  "medicalImageTypeId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Dataset creado exitosamente",
  "data": {
    "id": 1,
    "name": "Arritmias ECG",
    "medicalDiagnostic": {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    },
    "medicalImageType": {
      "id": 1,
      "name": "Electrocardiograma",
      "active": true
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
  "message": "name: El nombre del dataset no puede estar vacío, medicalDiagnosticId: El ID del diagnosstico | enfermedad para el que esta diseñado el dataset no puede ser null, medicalImageTypeId: El tipo de imagen a clasificar no puede ser null",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un dataset con el nombre: {name}`
- `Ya existe una dataset para este diagnóstico médico`
- `Ya existe una dataset para clasificar este tipo de imagen médica`
- `Diagnóstico médico no encontrado con ID: {medicalDiagnosticId}`
- `Tipo de imagen médica no encontrado con ID: {medicalImageTypeId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/datasets/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `DatasetUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `name` | String | obligatorio, obligatorio (no vacío) |
| `medicalDiagnosticId` | Integer | mínimo 1, obligatorio |
| `medicalImageTypeId` | Integer | obligatorio |

✅ Ejemplo válido:

```json
{
  "name": "Arritmias ECG",
  "medicalDiagnosticId": 1,
  "medicalImageTypeId": 1
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Dataset actualizado exitosamente",
  "data": {
    "id": 1,
    "name": "Arritmias ECG",
    "medicalDiagnostic": {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    },
    "medicalImageType": {
      "id": 1,
      "name": "Electrocardiograma",
      "active": true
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
  "message": "name: El nombre del dataset no puede estar vacío, medicalDiagnosticId: El ID del diagnóstico médico para la que está diseñada la configuración no puede ser null, medicalImageTypeId: El ID del tipo de imagen a clasificar no puede ser null",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un dataset con el nombre: {name}`
- `Ya existe un Dataset para clasificar este diagnóstico médico`
- `Ya existe un Dataset para clasificar este tipo de imagen médica`
- `No se puede cambiar el diagnóstico médico de un Dataset que ya tiene categorías definidas para clasificación. Por favor, elimine primero las categorías asociadas a este Dataset antes`
- `Error al actualizar configuración UI: {message}`
- `Dataset no encontrado con ID: {id}`
- `Diagnóstico médico no encontrado con ID: {medicalDiagnosticId}`
- `Tipo de imagen médica no encontrado con ID: {medicalImageTypeId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Retirar (soft delete)

`DELETE {{baseUrl}}/api/datasets/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Soft delete: retira el dataset y sus categorías. Las clasificaciones se conservan.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Dataset eliminada exitosamente (y sus categories asociados)",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al eliminar Dataset: {message}`
- `Dataset no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Categorías de dataset

### Listar (paginado)

`GET {{baseUrl}}/api/dataset-categories`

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
  "message": "Categorias de dataset obtenidas exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "name": "Patológico",
        "numValue": 1,
        "dataset": {
          "id": 1,
          "name": "Arritmias ECG",
          "medicalDiagnostic": {
            "id": 1,
            "diagnosticCode": "I21",
            "diagnosticName": "Infarto agudo de miocardio",
            "active": true
          }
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

`GET {{baseUrl}}/api/dataset-categories/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de categorías de dataset",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/dataset-categories/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Categoria encontrada",
  "data": {
    "id": 1,
    "name": "Patológico",
    "numValue": 1,
    "dataset": {
      "id": 1,
      "name": "Arritmias ECG",
      "medicalDiagnostic": {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
        "active": true
      }
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Categoria no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Categorías de un dataset

`GET {{baseUrl}}/api/dataset-categories/dataset/{datasetId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `datasetId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "No se encontraron categorias para la configuración con ID: {datasetId}",
  "data": [
    {
      "id": 1,
      "name": "Patológico",
      "numValue": 1
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

Otros mensajes de éxito posibles: `Categorias encontradas para la configuración con ID: {datasetId}`

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Dataset no encontrado con ID: {datasetId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/dataset-categories`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Cuerpo (`application/json`, `DatasetCategoryCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `name` | String | obligatorio, obligatorio (no vacío) |
| `datasetId` | Integer | mínimo 1, obligatorio |

✅ Ejemplo válido:

```json
{
  "name": "Patológico",
  "datasetId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Categoria de dataset creado exitosamente",
  "data": {
    "id": 1,
    "name": "Patológico",
    "numValue": 1,
    "dataset": {
      "id": 1,
      "name": "Arritmias ECG",
      "medicalDiagnostic": {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
        "active": true
      }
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
  "message": "name: El nombre de la categoria no puede ser vacio, datasetId: El ID del Dataset a la cual pertence no puede ser null",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Dataset no encontrada con ID: {datasetId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/dataset-categories/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `DatasetCategoryUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `name` | String | obligatorio (no vacío), obligatorio |

✅ Ejemplo válido:

```json
{
  "name": "Patológico"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Categoria de dataset actualizado exitosamente",
  "data": {
    "id": 1,
    "name": "Patológico",
    "numValue": 1,
    "dataset": {
      "id": 1,
      "name": "Arritmias ECG",
      "medicalDiagnostic": {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
        "active": true
      }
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
  "message": "name: El nombre de la categoria no puede ser vacio",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Categoria de dataset no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Retirar (soft delete)

`DELETE {{baseUrl}}/api/dataset-categories/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Soft delete: retira la categoría. Su `numValue` nunca se reutiliza.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Categoria de dataset eliminada exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al eliminar Categoria de dataset: {message}`
- `Categoria de dataset no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Diagnósticos de categoría

### Listar (paginado)

`GET {{baseUrl}}/api/diagnostic-category-datasets`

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
  "message": "DiagnosticCategoryDatasets obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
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

- `Error al listar DiagnosticCategoryDatasets: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/diagnostic-category-datasets/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de DiagnosticCategoryDatasets",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/diagnostic-category-datasets/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "CategoryDiagnostic obtenido exitosamente",
  "data": {
    "id": 1,
    "datasetCategory": {
      "id": 1,
      "name": "Patológico",
      "numValue": 1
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

- `CategoryDiagnostic no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Diagnósticos de una categoría

`GET {{baseUrl}}/api/diagnostic-category-datasets/dataset-category/{datasetCategoryId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `datasetCategoryId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnósticos obtenidos exitosamente",
  "data": [
    {
      "id": 1,
      "medicalDiagnostic": {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
        "active": true
      }
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `DatasetCategory no encontrado con ID: {datasetCategoryId}`
- `Error al buscar diagnósticos: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Agregar un diagnóstico a una categoría

`POST {{baseUrl}}/api/diagnostic-category-datasets`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Cuerpo (`application/json`, `CategoryDiagnosticCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `datasetCategoryId` | Integer | obligatorio |
| `medicalDiagnosticId` | Integer | obligatorio |

✅ Ejemplo válido:

```json
{
  "datasetCategoryId": 1,
  "medicalDiagnosticId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Diagnóstico agregado exitosamente a la categoría",
  "data": {
    "id": 1,
    "datasetCategory": {
      "id": 1,
      "name": "Patológico",
      "numValue": 1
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
  "message": "datasetCategoryId: El ID de la categoria a la que pertenece no puede ser null, medicalDiagnosticId: El ID del diagnostico relacionado para la clasificacion de este punto no puede ser null",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `El diagnóstico seleccionado no pertenece al árbol de clasificación definido por el Dataset`
- `El diagnóstico seleccionado ya pertenece a otra categoría del mismo dataset`
- `DatasetCategory no encontrado con ID: {datasetCategoryId}`
- `MedicalDiagnostic no encontrado con ID: {medicalDiagnosticId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Retirar (soft delete)

`DELETE {{baseUrl}}/api/diagnostic-category-datasets/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Soft delete: retira el diagnóstico de la categoría; queda en la definición histórica.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "OK",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `CategoryDiagnostic no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---
