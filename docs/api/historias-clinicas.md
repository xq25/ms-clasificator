# Historias clínicas y datos clínicos

> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Historias clínicas**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/clinical-records` | Listar (paginado) |
| `GET` | `/api/clinical-records/count` | Contar |
| `GET` | `/api/clinical-records/{id}` | Obtener por ID |
| `GET` | `/api/clinical-records/patient/{patientId}` | Historias clínicas de un paciente |
| `POST` | `/api/clinical-records` | Crear |
| `PUT` | `/api/clinical-records/{id}` | Actualizar |
| `DELETE` | `/api/clinical-records/{id}` | Eliminar |
| `PUT` | `/api/clinical-records/{clinicalRecordId}/patient/{newPatientId}` | Cambiar el paciente de una historia clínica |

**Diagnósticos de la historia clínica**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/diagnosis` | Listar (paginado) |
| `GET` | `/api/diagnosis/count` | Contar |
| `GET` | `/api/diagnosis/{id}` | Obtener por ID |
| `GET` | `/api/diagnosis/clinical-record/{clinicalRecordId}` | Listar por historia clínica |
| `POST` | `/api/diagnosis` | Crear |
| `DELETE` | `/api/diagnosis/{id}` | Eliminar |

**Valores de datos clínicos del paciente**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/patient-datums` | Listar (paginado) |
| `GET` | `/api/patient-datums/count` | Contar |
| `GET` | `/api/patient-datums/{id}` | Obtener por ID |
| `GET` | `/api/patient-datums/clinical-record/{clinicalRecordId}` | Listar por historia clínica |
| `GET` | `/api/patient-datums/primitive-datum/{primitiveDatumId}` | Valores de un dato primitivo |
| `POST` | `/api/patient-datums` | Crear |
| `PUT` | `/api/patient-datums/{id}` | Actualizar |
| `DELETE` | `/api/patient-datums/{id}` | Eliminar |

**Datos primitivos (definición de datos clínicos)**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/primitive-datums` | Listar (paginado) |
| `GET` | `/api/primitive-datums/count` | Contar |
| `GET` | `/api/primitive-datums/{id}` | Obtener por ID |
| `POST` | `/api/primitive-datums` | Crear |
| `PUT` | `/api/primitive-datums/{id}` | Actualizar |
| `DELETE` | `/api/primitive-datums/{id}` | Eliminar |

## Historias clínicas

### Listar (paginado)

`GET {{baseUrl}}/api/clinical-records`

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
  "message": "Registros médicos obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "chiefComplaint": "Dolor torácico",
        "visitDate": "2024-03-15T00:00:00.000Z"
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

`GET {{baseUrl}}/api/clinical-records/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de registros médicos",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/clinical-records/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Registro médico obtenido exitosamente",
  "data": {
    "id": 1,
    "chiefComplaint": "Dolor torácico",
    "visitDate": "2024-03-15T00:00:00.000Z",
    "patientId": 1,
    "patientDocument": "CC10203040"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al obtener registro médico: {message}`
- `Clinical Record no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Historias clínicas de un paciente

`GET {{baseUrl}}/api/clinical-records/patient/{patientId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `patientId` | ruta | Integer | obligatorio |
| `page` | query | int | opcional, por defecto `0` (mín. 0) |
| `size` | query | int | opcional, por defecto `10` (1–100) |
| `sortBy` | query | String | opcional, por defecto `id` (campo de la entidad) |
| `direction` | query | String | opcional, `asc` (defecto) o `desc` |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Registros médicos obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "chiefComplaint": "Dolor torácico",
        "visitDate": "2024-03-15T00:00:00.000Z"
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

- `Paciente no encontrado con ID: {patientId}`
- `Error al listar registros médicos: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/clinical-records`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** La fecha de visita no puede ser futura.

**Cuerpo (`application/json`, `ClinicalRecordCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `chiefComplaint` | String | obligatorio, obligatorio (no vacío) |
| `visitDate` | Date | obligatorio |
| `patientId` | Integer | obligatorio |

✅ Ejemplo válido:

```json
{
  "chiefComplaint": "Dolor torácico",
  "visitDate": "2024-03-15",
  "patientId": 1
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Registro médico creado exitosamente",
  "data": {
    "id": 1,
    "chiefComplaint": "Dolor torácico",
    "visitDate": "2024-03-15T00:00:00.000Z",
    "patientId": 1,
    "patientDocument": "CC10203040"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "chiefComplaint": ""
}
```

```json
{
  "success": false,
  "message": "chiefComplaint: El motivo de la consulta no puede estar vacío, visitDate: La fecha de la visita no puede ser nula, patientId: El patientId no puede ser nulo",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `El paciente asignado no existe, con id {patientId}`
- `La fecha de la visita no puede ser superior a la fecha actual`
- `Error al crear registro médico: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/clinical-records/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** La fecha de visita no puede ser futura.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `ClinicalRecordUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `chiefComplaint` | String | obligatorio, obligatorio (no vacío) |
| `visitDate` | Date | obligatorio |

✅ Ejemplo válido:

```json
{
  "chiefComplaint": "Dolor torácico",
  "visitDate": "2024-03-15"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Registro médico actualizado exitosamente",
  "data": {
    "id": 1,
    "chiefComplaint": "Dolor torácico",
    "visitDate": "2024-03-15T00:00:00.000Z",
    "patientId": 1,
    "patientDocument": "CC10203040"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "chiefComplaint": ""
}
```

```json
{
  "success": false,
  "message": "chiefComplaint: El motivo de la consulta no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `La fecha de la visita no puede ser superior a la fecha actual`
- `Error al actualizar registro médico: {message}`
- `Clinical Record no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Eliminar

`DELETE {{baseUrl}}/api/clinical-records/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Desvincula sus imágenes (no las borra) y elimina sus datos y diagnósticos clínicos.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Registro médico eliminado correctamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Violacion de integridad en la base de datos: {message}`
- `Error al eliminar registro médico: {message}`
- `Clinical Record no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Cambiar el paciente de una historia clínica

`PUT {{baseUrl}}/api/clinical-records/{clinicalRecordId}/patient/{newPatientId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `clinicalRecordId` | ruta | Integer | obligatorio |
| `newPatientId` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `ClinicalRecordUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `chiefComplaint` | String | obligatorio, obligatorio (no vacío) |
| `visitDate` | Date | obligatorio |

✅ Ejemplo válido:

```json
{
  "chiefComplaint": "Dolor torácico",
  "visitDate": "2024-03-15"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Paciente del registro médico cambiado exitosamente",
  "data": {
    "id": 1,
    "chiefComplaint": "Dolor torácico",
    "visitDate": "2024-03-15T00:00:00.000Z",
    "patientId": 1,
    "patientDocument": "CC10203040"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al cambiar paciente del registro médico: {message}`
- `Clinical Record no encontrado con ID: {clinicalRecordId}`
- `Paciente no encontrado con ID: {newPatientId}`
- `El paciente nuevo no puede ser el mismo que el paciente actual`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Diagnósticos de la historia clínica

### Listar (paginado)

`GET {{baseUrl}}/api/diagnosis`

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
  "message": "Diagnosticos obtenidos exitosamente",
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

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/diagnosis/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de diagnósticos",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/diagnosis/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnosis encontrado exitosamente",
  "data": {
    "id": 1,
    "medicalDiagnostic": {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    },
    "clinicalrecord": {
      "id": 1,
      "chiefComplaint": "Dolor torácico",
      "visitDate": "2024-03-15T00:00:00.000Z"
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Diagnosis no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Listar por historia clínica

`GET {{baseUrl}}/api/diagnosis/clinical-record/{clinicalRecordId}`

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

- `Clinical Record no encontrado con ID: {clinicalRecordId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/diagnosis`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Cuerpo (`application/json`, `DiagnosisCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `clinicalRecordId` | Integer | obligatorio |
| `medicalDiagnosticId` | Integer | obligatorio |

✅ Ejemplo válido:

```json
{
  "clinicalRecordId": 1,
  "medicalDiagnosticId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Diagnosis creado exitosamente",
  "data": {
    "id": 1,
    "medicalDiagnostic": {
      "id": 1,
      "diagnosticCode": "I21",
      "diagnosticName": "Infarto agudo de miocardio",
      "active": true
    },
    "clinicalrecord": {
      "id": 1,
      "chiefComplaint": "Dolor torácico",
      "visitDate": "2024-03-15T00:00:00.000Z"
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
  "message": "clinicalRecordId: El clinicalRecordId no puede ser nulo, medicalDiagnosticId: El medicalDiagnosticId no puede ser nulo",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `El diagnóstico {diagnosticCode} está retirado del catálogo`
- `Clinical Record no encontrado con ID: {clinicalRecordId}`
- `Medical Diagnostic no encontrado con ID: {medicalDiagnosticId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Eliminar

`DELETE {{baseUrl}}/api/diagnosis/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Diagnosis eliminado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Violacion a integridad de la base de datos: {message}`
- `Diagnosis no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Valores de datos clínicos del paciente

### Listar (paginado)

`GET {{baseUrl}}/api/patient-datums`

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
  "message": "Patient Datum obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "description": "72",
        "primitiveDatumId": 1,
        "clinicalRecordId": 1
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

`GET {{baseUrl}}/api/patient-datums/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de Patient Datum",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/patient-datums/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Patient Datum encontrado exitosamente",
  "data": {
    "id": 1,
    "description": "72",
    "primitiveDatum": {
      "id": 1,
      "name": "Frecuencia cardíaca",
      "type": "INTEGER",
      "unit": "BPM"
    },
    "clinicalRecordId": 1
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Patient Datum no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Listar por historia clínica

`GET {{baseUrl}}/api/patient-datums/clinical-record/{clinicalRecordId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `clinicalRecordId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "No se encontraron datos del paciente para esta visita medica: {clinicalRecordId}",
  "data": [
    {
      "id": 1,
      "description": "72",
      "primitiveDatum": {
        "id": 1,
        "name": "Frecuencia cardíaca",
        "type": "INTEGER",
        "unit": "BPM"
      },
      "clinicalRecordId": 1
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

Otros mensajes de éxito posibles: `Patient Datum encontrados exitosamente para el Clinical Record`

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se encontre un clinicalRecord con id : {clinicalRecordId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Valores de un dato primitivo

`GET {{baseUrl}}/api/patient-datums/primitive-datum/{primitiveDatumId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `primitiveDatumId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "No se encontraron Patient Datum para el Primitive Datum con ID: {primitiveDatumId}",
  "data": [
    {
      "id": 1,
      "description": "72",
      "primitiveDatumId": 1,
      "clinicalRecordId": 1
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

Otros mensajes de éxito posibles: `Patient Datum encontrados exitosamente para el Primitive Datum`

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se encontre un primitiveDatum con id : {primitiveDatumId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/patient-datums`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** El valor (`description`) debe ser compatible con el tipo del dato primitivo (p. ej. `INTEGER` → número entero). Un valor en blanco se acepta.

**Cuerpo (`application/json`, `PatientDatumCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `description` | String | obligatorio |
| `clinicalRecordId` | Integer | obligatorio |
| `primitiveDatumId` | Integer | obligatorio |

✅ Ejemplo válido:

```json
{
  "description": "72",
  "clinicalRecordId": 1,
  "primitiveDatumId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Patient Datum creado exitosamente",
  "data": {
    "id": 1,
    "description": "72",
    "primitiveDatum": {
      "id": 1,
      "name": "Frecuencia cardíaca",
      "type": "INTEGER",
      "unit": "BPM"
    },
    "clinicalRecordId": 1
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
  "message": "description: La descripcion dada por el medico no puede ser nula, clinicalRecordId: El clinicalRecordId no puede ser nulo, primitiveDatumId: El primitiveDatumId no puede ser nulo",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Clinical Record no encontrado con ID: {clinicalRecordId}`
- `Primitive Datum no encontrado con ID: {primitiveDatumId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/patient-datums/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `PatientDatumUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `description` | String | obligatorio |

✅ Ejemplo válido:

```json
{
  "description": "72"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Patient Datum actualizado exitosamente",
  "data": {
    "id": 1,
    "description": "72",
    "primitiveDatum": {
      "id": 1,
      "name": "Frecuencia cardíaca",
      "type": "INTEGER",
      "unit": "BPM"
    },
    "clinicalRecordId": 1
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
  "message": "description: La descripcion dada por el medico no puede ser nula",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Patient Datum no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Eliminar

`DELETE {{baseUrl}}/api/patient-datums/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Patient Datum eliminado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Violacion a integridad de la base de datos: {message}`
- `Patient Datum no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Datos primitivos (definición de datos clínicos)

### Listar (paginado)

`GET {{baseUrl}}/api/primitive-datums`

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
  "message": "Datos primitivos obtenidos exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "name": "Frecuencia cardíaca",
        "type": "INTEGER",
        "unit": "BPM"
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

- `Error al listar datos primitivos: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/primitive-datums/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de datos primitivos",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/primitive-datums/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Dato primitivo encontrado exitosamente",
  "data": {
    "id": 1,
    "name": "Frecuencia cardíaca",
    "type": "INTEGER",
    "unit": "BPM"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al buscar dato primitivo: {message}`
- `Dato primitivo no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/primitive-datums`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Cuerpo (`application/json`, `PrimitiveDatumCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `name` | String | obligatorio, obligatorio (no vacío) |
| `type` | PrimitiveType | obligatorio |
| `unit` | PrimitiveUnit | obligatorio |

✅ Ejemplo válido:

```json
{
  "name": "Frecuencia cardíaca",
  "type": "INTEGER",
  "unit": "BPM"
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Dato primitivo creado exitosamente",
  "data": {
    "id": 1,
    "name": "Frecuencia cardíaca",
    "type": "INTEGER",
    "unit": "BPM"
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
  "message": "name: El nombre no puede estar vacío, type: El tipo no puede ser nulo, unit: La unidad no puede ser nula",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un dato primitivo con el nombre: {name}`
- `Violacion a integridad de la base de datos: {message}`
- `Error al crear dato primitivo: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/primitive-datums/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** El tipo solo se puede cambiar si no hay valores de pacientes registrados.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `PrimitiveDatumUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `name` | String | obligatorio, obligatorio (no vacío) |
| `type` | PrimitiveType | obligatorio |
| `unit` | PrimitiveUnit | obligatorio |

✅ Ejemplo válido:

```json
{
  "name": "Frecuencia cardíaca",
  "type": "INTEGER",
  "unit": "BPM"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Dato primitivo actualizado exitosamente",
  "data": {
    "id": 1,
    "name": "Frecuencia cardíaca",
    "type": "INTEGER",
    "unit": "BPM"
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
  "message": "name: El nombre del dato primitivo no puede estar vacío, type: El tipo del dato primitivo no puede ser nulo, unit: La unidad del dato primitivo no puede ser nula",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un dato primitivo con el nombre: {name}`
- `No se puede cambiar el tipo del dato primitivo '{name}': tiene {valores} valores registrados`
- `Violacion a integridad de la base de datos: {message}`
- `Error al actualizar dato primitivo: {message}`
- `Dato primitivo no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Eliminar

`DELETE {{baseUrl}}/api/primitive-datums/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Se rechaza si hay valores de pacientes registrados con ese dato.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Dato primitivo eliminado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se puede eliminar el dato primitivo '{name}': tiene {valores} valores registrados en historias clínicas`
- `Violacion a integridad de la base de datos: {message}`
- `Error al eliminar dato primitivo: {message}`
- `Dato primitivo no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---
