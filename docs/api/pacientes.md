# Pacientes

> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Pacientes**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/patients` | Listar (paginado) |
| `GET` | `/api/patients/search/by-document` | Buscar por documento (coincidencia parcial) |
| `GET` | `/api/patients/count` | Contar |
| `GET` | `/api/patients/{id}` | Obtener por ID |
| `GET` | `/api/patients/user-id/{userId}` | Obtener por userId (ms-security) |
| `GET` | `/api/patients/document/{document}` | Obtener por documento exacto |
| `POST` | `/api/patients` | Crear |
| `PUT` | `/api/patients/{id}` | Actualizar |
| `DELETE` | `/api/patients/{id}` | Eliminar |

## Pacientes

### Listar (paginado)

`GET {{baseUrl}}/api/patients`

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
  "message": "Pacientes encontrados exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "document": "CC10203040",
        "dob": "1990-05-10T00:00:00.000Z",
        "sex": "F",
        "userId": "69e1b37c482e1e8bb42296f4"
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

### Buscar por documento (coincidencia parcial)

`GET {{baseUrl}}/api/patients/search/by-document`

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
  "message": "Resultados de búsqueda por documento",
  "data": {
    "content": [
      {
        "id": 1,
        "document": "CC10203040",
        "dob": "1990-05-10T00:00:00.000Z",
        "sex": "F",
        "userId": "69e1b37c482e1e8bb42296f4"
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

- `Error al buscar pacientes por documento: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/patients/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de pacientes",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/patients/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Incluye `userInfo` (nombre y email) desde ms-security; si ms-security falla responde 503.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Paciente encontrado exitosamente",
  "data": {
    "id": 1,
    "document": "CC10203040",
    "dob": "1990-05-10T00:00:00.000Z",
    "sex": "F",
    "userId": "69e1b37c482e1e8bb42296f4",
    "userInfo": {
      "name": "Laura Gómez",
      "email": "laura.gomez@example.com"
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al buscar paciente: {message}`
- `Paciente no encontrado con ID: {id}`

**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por userId (ms-security)

`GET {{baseUrl}}/api/patients/user-id/{userId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `userId` | ruta | String | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Paciente encontrado exitosamente",
  "data": {
    "id": 1,
    "document": "CC10203040",
    "dob": "1990-05-10T00:00:00.000Z",
    "sex": "F",
    "userId": "69e1b37c482e1e8bb42296f4",
    "userInfo": {
      "name": "Laura Gómez",
      "email": "laura.gomez@example.com"
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al buscar paciente por userId: {message}`
- `No se encontro paciente con el userId: {userId}`

**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por documento exacto

`GET {{baseUrl}}/api/patients/document/{document}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `document` | ruta | String | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Pacientes encontrados exitosamente",
  "data": {
    "id": 1,
    "document": "CC10203040",
    "dob": "1990-05-10T00:00:00.000Z",
    "sex": "F",
    "userId": "69e1b37c482e1e8bb42296f4",
    "userInfo": {
      "name": "Laura Gómez",
      "email": "laura.gomez@example.com"
    }
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Error al buscar pacientes por documento: {message}`
- `No se encontro paciente con el documento: {document}`

**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/patients`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Verifica el `userId` en ms-security y le asigna el rol `patient` como último paso. Si ms-security falla responde 503 y no se guarda nada.

**Cuerpo (`application/json`, `PatientCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `document` | String | obligatorio (no vacío), patrón `^(TI|CC)\d{6,11}$` |
| `dob` | Date | obligatorio, fecha `yyyy-MM-dd` |
| `sex` | String | obligatorio, obligatorio (no vacío) |
| `userId` | String | obligatorio, obligatorio (no vacío) |

✅ Ejemplo válido:

```json
{
  "document": "CC10203040",
  "dob": "1990-05-10",
  "sex": "F",
  "userId": "69e1b37c482e1e8bb42296f4"
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Paciente creado exitosamente. Rol 'patient' asignado correctamente al usuario.",
  "data": {
    "id": 1,
    "document": "CC10203040",
    "dob": "1990-05-10T00:00:00.000Z",
    "sex": "F",
    "userId": "69e1b37c482e1e8bb42296f4"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "document": "123",
  "sex": "",
  "userId": ""
}
```

```json
{
  "success": false,
  "message": "document: El documento debe comenzar con TI o CC seguido de 6 a 11 dígitos (ejemplo: TI123456, CC12345678901), dob: La edad del paciente no puede ser nula, sex: La información de sexo del paciente no puede estar vacía, userId: El userId no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un paciente con el documento: {document}`
- `La fecha de nacimiento no puede ser futura`
- `No existe un usuario con el userId: {userId}. No se puede crear el paciente sin un usuario asociado.`
- `Ya existe un paciente con el userId: {userId}. El userId debe ser único.`
- `Error al crear paciente: {message}`

**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/patients/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `PatientUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `dob` | Date | obligatorio, fecha `yyyy-MM-dd` |
| `sex` | String | obligatorio, obligatorio (no vacío) |
| `document` | String | obligatorio, patrón `^(TI|CC)\d{6,11}$` |

✅ Ejemplo válido:

```json
{
  "dob": "1990-05-10",
  "sex": "F",
  "document": "CC10203040"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Paciente actualizado exitosamente",
  "data": {
    "id": 1,
    "document": "CC10203040",
    "dob": "1990-05-10T00:00:00.000Z",
    "sex": "F",
    "userId": "69e1b37c482e1e8bb42296f4"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "sex": "",
  "document": "123"
}
```

```json
{
  "success": false,
  "message": "document: El documento debe comenzar con TI o CC seguido de 6 a 11 dígitos (ejemplo: TI123456, CC12345678901)",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un paciente con el documento: {document}`
- `Error al actualizar paciente: {message}`
- `Paciente no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Eliminar

`DELETE {{baseUrl}}/api/patients/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Desvincula las imágenes de sus historias clínicas y elimina sus historias clínicas.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Paciente eliminado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Violacion a integridad de la base de datos: {message}`
- `Error al eliminar paciente: {message}`
- `Paciente no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---
