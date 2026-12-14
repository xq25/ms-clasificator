# Catálogo CIE-10 (diagnósticos médicos)

> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Diagnósticos CIE-10**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/medical-diagnostics` | Listar (paginado) |
| `GET` | `/api/medical-diagnostics/search/by-name` | Buscar por nombre (coincidencia parcial) |
| `GET` | `/api/medical-diagnostics/search/by-code` | Buscar por código (coincidencia parcial) |
| `GET` | `/api/medical-diagnostics/count` | Contar |
| `GET` | `/api/medical-diagnostics/{id}` | Obtener por ID |
| `GET` | `/api/medical-diagnostics/parentId/{parentId}` | Sub-diagnósticos de un diagnóstico |
| `POST` | `/api/medical-diagnostics` | Crear |
| `PUT` | `/api/medical-diagnostics/{id}` | Actualizar |
| `DELETE` | `/api/medical-diagnostics/{id}` | Retirar (soft delete) |
| `PUT` | `/api/medical-diagnostics/{parentDiagnosticId}/add-sub-diagnostic/{subDiagnosticId}` | Asignar un sub-diagnóstico a un padre |
| `DELETE` | `/api/medical-diagnostics/{parentDiagnosticId}/remove-sub-diagnostic/{subDiagnosticId}` | Separar un sub-diagnóstico de su padre |

## Diagnósticos CIE-10

### Listar (paginado)

`GET {{baseUrl}}/api/medical-diagnostics`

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
  "message": "Diagnósticos médicos encontrados exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
        "active": true,
        "parentDiagnostic": {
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

### Buscar por nombre (coincidencia parcial)

`GET {{baseUrl}}/api/medical-diagnostics/search/by-name`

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
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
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

- `Error al buscar diagnósticos por nombre: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Buscar por código (coincidencia parcial)

`GET {{baseUrl}}/api/medical-diagnostics/search/by-code`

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
  "message": "Resultados de búsqueda por código",
  "data": {
    "content": [
      {
        "id": 1,
        "diagnosticCode": "I21",
        "diagnosticName": "Infarto agudo de miocardio",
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

- `Error al buscar diagnósticos por código: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/medical-diagnostics/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de diagnósticos médicos",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/medical-diagnostics/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Devuelve también diagnósticos retirados (`active: false`).

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnóstico médico encontrado",
  "data": {
    "id": 1,
    "diagnosticCode": "I21",
    "diagnosticName": "Infarto agudo de miocardio",
    "active": true,
    "parentDiagnostic": {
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

- `Error al buscar diagnóstico por ID: {message}`
- `Diagnóstico médico no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Sub-diagnósticos de un diagnóstico

`GET {{baseUrl}}/api/medical-diagnostics/parentId/{parentId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `parentId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnósticos médicos encontrados para el diagnóstico padre ID: {parentDiagnosticId}",
  "data": [
    {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se encontró un diagnóstico padre con ID: {parentDiagnosticId}`
- `Error al buscar diagnósticos por ID de diagnóstico padre: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/medical-diagnostics`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** El código CIE-10 es único entre todos los diagnósticos, incluidos los retirados.

**Cuerpo (`application/json`, `MedicalDiagnosticCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `diagnosticCode` | String | obligatorio (no vacío), longitud mín. 3, máx. 8, patrón `^[A-Za-z]\d{2}.*$` |
| `diagnosticName` | String | obligatorio (no vacío) |
| `parentDiagnosticId` | Integer | opcional |

✅ Ejemplo válido:

```json
{
  "diagnosticCode": "I21",
  "diagnosticName": "Infarto agudo de miocardio",
  "parentDiagnosticId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Diagnóstico médico creado exitosamente",
  "data": {
    "id": 1,
    "diagnosticCode": "I21",
    "diagnosticName": "Infarto agudo de miocardio",
    "active": true,
    "parentDiagnostic": {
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
{
  "diagnosticCode": "123",
  "diagnosticName": "",
  "parentDiagnosticId": 1
}
```

```json
{
  "success": false,
  "message": "diagnosticCode: El código debe comenzar con una letra seguida de exactamente dos números (ejemplo: A12, B99XYZ), diagnosticName: El nombre del diagnóstico no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un diagnóstico con el código: {diagnosticCode}`
- `Diagnóstico padre no encontrado con ID: {parentDiagnosticId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/medical-diagnostics/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `MedicalDiagnosticUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `diagnosticCode` | String | obligatorio (no vacío), longitud mín. 3, máx. 8, patrón `^[A-Za-z]\d{2}.*$` |
| `diagnosticName` | String | obligatorio (no vacío) |
| `parentDiagnosticId` | Integer | opcional; `null` o ausente deja el diagnóstico como raíz. Si cambia: debe existir y estar activo, no puede ser él mismo ni un descendiente (ciclo), y el diagnóstico no puede estar en una categoría de dataset |

✅ Ejemplo válido:

```json
{
  "diagnosticCode": "I21",
  "diagnosticName": "Infarto agudo de miocardio",
  "parentDiagnosticId": 1
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnóstico médico actualizado exitosamente",
  "data": {
    "id": 1,
    "diagnosticCode": "I21",
    "diagnosticName": "Infarto agudo de miocardio",
    "active": true,
    "parentDiagnostic": {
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
{
  "diagnosticCode": "123",
  "diagnosticName": "",
  "parentDiagnosticId": 1
}
```

```json
{
  "success": false,
  "message": "diagnosticCode: El código debe comenzar con una letra seguida de exactamente dos números (ejemplo: A12, B99XYZ), diagnosticName: El nombre del diagnóstico no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Diagnóstico médico no encontrado con ID: {id}`
- `Ya existe un diagnóstico con el código: {diagnosticCode}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Retirar (soft delete)

`DELETE {{baseUrl}}/api/medical-diagnostics/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Soft delete: retira el diagnóstico. Se rechaza con sub-diagnósticos activos, si define categorías activas o si es padre de un dataset activo.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnóstico médico retirado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se puede retirar el diagnóstico {code}: tiene {n} sub-diagnóstico(s) activo(s).`
- `No se puede retirar el diagnóstico {code}: define categorías activas de datasets. Quítelo primero de esas categorías.`
- `No se puede retirar el diagnóstico {code}: es el diagnóstico padre de un dataset activo. Retire primero el dataset.`
- `Diagnóstico médico no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Asignar un sub-diagnóstico a un padre

`PUT {{baseUrl}}/api/medical-diagnostics/{parentDiagnosticId}/add-sub-diagnostic/{subDiagnosticId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `parentDiagnosticId` | ruta | Integer | obligatorio |
| `subDiagnosticId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Sub-diagnóstico agregado exitosamente al diagnóstico padre",
  "data": {
    "id": 1,
    "diagnosticCode": "I21",
    "diagnosticName": "Infarto agudo de miocardio",
    "active": true,
    "parentDiagnostic": {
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

- `Los IDs del diagnóstico padre y del sub-diagnóstico no pueden ser nulos`
- `Un diagnóstico no puede ser sub-diagnóstico de sí mismo`
- `No se puede asignar {diagnosticCode} como sub-diagnóstico de {diagnosticCode}: {diagnosticCode} ya es ancestro de {diagnosticCode} (se formaría un ciclo)`
- `Diagnóstico padre no encontrado con ID: {parentDiagnosticId}`
- `Sub-diagnóstico no encontrado con ID: {subDiagnosticId}`
- `Este sub-diagnóstico ya está asignado a otro diagnóstico padre`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Separar un sub-diagnóstico de su padre

`DELETE {{baseUrl}}/api/medical-diagnostics/{parentDiagnosticId}/remove-sub-diagnostic/{subDiagnosticId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `parentDiagnosticId` | ruta | Integer | obligatorio |
| `subDiagnosticId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Sub-diagnóstico removido del diagnóstico padre exitosamente",
  "data": {
    "id": 1,
    "diagnosticCode": "I21",
    "diagnosticName": "Infarto agudo de miocardio",
    "active": true,
    "parentDiagnostic": {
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

- `Los IDs del diagnóstico padre y del sub-diagnóstico no pueden ser nulos`
- `No se encontró un diagnóstico padre con ID: {parentDiagnosticId}`
- `Este sub-diagnóstico no pertenece al diagnóstico padre indicado`
- `No se puede remover este sub-diagnóstico porque está asignado a una categoría dentro de un dataset.`
- `Sub-diagnóstico no encontrado con ID: {subDiagnosticId}`
- `No se puede cambiar el diagnóstico padre de {diagnosticCode} porque está asignado a una categoría dentro de un dataset.`
- `Un diagnóstico no puede ser sub-diagnóstico de sí mismo`
- `Diagnóstico padre no encontrado con ID: {parentDiagnosticId}`
- `No se puede asignar {diagnosticCode} como sub-diagnóstico de {diagnosticCode}: {diagnosticCode} ya es ancestro de {diagnosticCode} (se formaría un ciclo)`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---
