# Doctores y áreas de evaluación

> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Doctores**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/doctors` | Listar (paginado) |
| `GET` | `/api/doctors/search/by-code` | Buscar por código (coincidencia parcial) |
| `GET` | `/api/doctors/count` | Contar |
| `GET` | `/api/doctors/{id}` | Obtener por ID |
| `GET` | `/api/doctors/user-id/{userId}` | Obtener por userId (ms-security) |
| `GET` | `/api/doctors/code/{code}` | Obtener por código exacto |
| `POST` | `/api/doctors` | Crear |
| `PUT` | `/api/doctors/{id}` | Actualizar |
| `DELETE` | `/api/doctors/{id}` | Eliminar |

**Áreas de evaluación**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/evaluation-areas` | Listar (paginado) |
| `GET` | `/api/evaluation-areas/search/by-name` | Buscar por nombre (coincidencia parcial) |
| `GET` | `/api/evaluation-areas/search/by-code` | Buscar por código (coincidencia parcial) |
| `GET` | `/api/evaluation-areas/count` | Contar |
| `GET` | `/api/evaluation-areas/{id}` | Obtener por ID |
| `POST` | `/api/evaluation-areas` | Crear |
| `PUT` | `/api/evaluation-areas/{id}` | Actualizar |
| `DELETE` | `/api/evaluation-areas/{id}` | Eliminar |

**Asignación doctor–área**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/doctor-areas` | Listar (paginado) |
| `GET` | `/api/doctor-areas/count` | Contar |
| `GET` | `/api/doctor-areas/{id}` | Obtener por ID |
| `GET` | `/api/doctor-areas/doctor/{doctorId}` | Listar por doctor |
| `GET` | `/api/doctor-areas/area/{evaluationAreaId}` | Listar por área de evaluación |
| `POST` | `/api/doctor-areas` | Asignar un doctor a un área |
| `DELETE` | `/api/doctor-areas/{id}` | Quitar una asignación doctor–área por ID |
| `DELETE` | `/api/doctor-areas/doctor/{doctorId}/area/{evaluationAreaId}` | Quitar un doctor de un área |

## Doctores

### Listar (paginado)

`GET {{baseUrl}}/api/doctors`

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
  "message": "Doctores encontrados exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "code": "MED-01",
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

### Buscar por código (coincidencia parcial)

`GET {{baseUrl}}/api/doctors/search/by-code`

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
        "code": "MED-01",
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

- `Error al buscar doctores por código: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/doctors/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de doctores",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/doctors/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Incluye `userInfo` (nombre y email) desde ms-security; si ms-security falla responde 503.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Doctor encontrado exitosamente",
  "data": {
    "id": 1,
    "code": "MED-01",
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

- `Doctor no encontrado con ID: {id}`

**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por userId (ms-security)

`GET {{baseUrl}}/api/doctors/user-id/{userId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `userId` | ruta | String | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Doctor encontrado exitosamente",
  "data": {
    "id": 1,
    "code": "MED-01",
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

- `Doctor no encontrado con userId: {userId}`

**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por código exacto

`GET {{baseUrl}}/api/doctors/code/{code}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `code` | ruta | String | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Doctor encontrado exitosamente",
  "data": {
    "id": 1,
    "code": "MED-01",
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

- `Doctor no encontrado con código: {code}`

**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/doctors`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Verifica el `userId` en ms-security y le asigna el rol `doctor` como último paso. Si ms-security falla responde 503 y no se guarda nada.

**Cuerpo (`application/json`, `DoctorCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `code` | String | obligatorio (no vacío) |
| `userId` | String | obligatorio (no vacío), obligatorio |

✅ Ejemplo válido:

```json
{
  "code": "MED-01",
  "userId": "69e1b37c482e1e8bb42296f4"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Doctor creado exitosamente. Rol 'doctor' asignado correctamente al usuario.",
  "data": {
    "id": 1,
    "code": "MED-01",
    "userId": "69e1b37c482e1e8bb42296f4"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "code": "",
  "userId": ""
}
```

```json
{
  "success": false,
  "message": "code: El código del doctor no puede estar vacío, userId: El userId del doctor no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un doctor con el código: {code}. El código debe ser único.`
- `No existe un usuario con el userId: {userId}. No se puede crear el doctor sin un usuario asociado.`
- `Ya existe un doctor asociado al userId: {userId}. Un usuario solo puede estar asociado a un doctor.`

**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/doctors/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `DoctorUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `code` | String | obligatorio (no vacío), obligatorio |

✅ Ejemplo válido:

```json
{
  "code": "MED-01"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Doctor actualizado exitosamente",
  "data": {
    "id": 1,
    "code": "MED-01",
    "userId": "69e1b37c482e1e8bb42296f4"
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "code": ""
}
```

```json
{
  "success": false,
  "message": "code: El código del doctor no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un doctor con el código: {code}. El código debe ser único.`
- `Doctor no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Eliminar

`DELETE {{baseUrl}}/api/doctors/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Se rechaza si el doctor tiene clasificaciones. Quita sus asignaciones a áreas (descuenta `doctorsCount`).

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Doctor eliminado exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se puede eliminar el doctor porque tiene diagnosticos asociados`
- `Violacion de integridad en la base de datos: {message}`
- `Error al eliminar doctor: {message}`
- `Doctor no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Áreas de evaluación

### Listar (paginado)

`GET {{baseUrl}}/api/evaluation-areas`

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
  "message": "Areas de evaluacion obtenidas exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "codeArea": "CARDIO",
        "name": "Cardiología",
        "doctorsCount": 3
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

`GET {{baseUrl}}/api/evaluation-areas/search/by-name`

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
        "codeArea": "CARDIO",
        "name": "Cardiología",
        "doctorsCount": 3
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

- `Error al buscar áreas de evaluación por nombre: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Buscar por código (coincidencia parcial)

`GET {{baseUrl}}/api/evaluation-areas/search/by-code`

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
        "codeArea": "CARDIO",
        "name": "Cardiología",
        "doctorsCount": 3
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

- `Error al buscar áreas de evaluación por código: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Contar

`GET {{baseUrl}}/api/evaluation-areas/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de áreas de evaluación",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/evaluation-areas/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Area de Evaluacion encontrada exitosamente",
  "data": {
    "id": 1,
    "codeArea": "CARDIO",
    "name": "Cardiología",
    "doctorsCount": 3
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Area de Evaluacion no encontrado con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Crear

`POST {{baseUrl}}/api/evaluation-areas`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Cuerpo (`application/json`, `EvaluationAreaCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `codeArea` | String | longitud máx. 10, obligatorio (no vacío), obligatorio |
| `name` | String | obligatorio (no vacío), obligatorio |

✅ Ejemplo válido:

```json
{
  "codeArea": "CARDIO",
  "name": "Cardiología"
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Área de evaluación creada exitosamente",
  "data": {
    "id": 1,
    "codeArea": "CARDIO",
    "name": "Cardiología",
    "doctorsCount": 3
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "codeArea": "",
  "name": ""
}
```

```json
{
  "success": false,
  "message": "codeArea: El código del área de evaluación no puede estar vacío, name: El nombre del área de evaluación no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un área de evaluación con el nombre: {name}`
- `Ya existe un área de evaluación con el código: {codeArea}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Actualizar

`PUT {{baseUrl}}/api/evaluation-areas/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Cuerpo (`application/json`, `EvaluationAreaUpdateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `codeArea` | String | longitud máx. 10, obligatorio (no vacío), obligatorio |
| `name` | String | obligatorio (no vacío), obligatorio |

✅ Ejemplo válido:

```json
{
  "codeArea": "CARDIO",
  "name": "Cardiología"
}
```

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Área de evaluación actualizada exitosamente",
  "data": {
    "id": 1,
    "codeArea": "CARDIO",
    "name": "Cardiología",
    "doctorsCount": 3
  },
  "timestamp": "2026-11-28T15:01:16.343"
}
```

❌ Ejemplo inválido (validación del cuerpo) — `400`:

```json
{
  "codeArea": "",
  "name": ""
}
```

```json
{
  "success": false,
  "message": "codeArea: El código del área de evaluación no puede estar vacío, name: El nombre del área de evaluación no puede estar vacío",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Ya existe un área de evaluación con el nombre: {name}`
- `Ya existe un área de evaluación con el código: {codeArea}`
- `Área de evaluación no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Eliminar

`DELETE {{baseUrl}}/api/evaluation-areas/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`
- **Reglas:** Se rechaza si el área tiene tipos de imagen activos. Si tiene doctores, se borra igual y el mensaje indica cuántas asignaciones se quitaron.

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Área de evaluación eliminada exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se puede eliminar el área de evaluación porque tiene tipos de imágenes médicas asociadas`
- `Violacion de integridad de la base de datos: {message}`
- `Error al eliminar área de evaluación: {message}`
- `Área de evaluación no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

## Asignación doctor–área

### Listar (paginado)

`GET {{baseUrl}}/api/doctor-areas`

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
  "message": "Relaciones DoctorArea obtenidas exitosamente",
  "data": {
    "content": [
      {
        "id": 1,
        "doctorId": 1,
        "evaluationAreaId": 1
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

`GET {{baseUrl}}/api/doctor-areas/count`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Total de relaciones DoctorArea",
  "data": 13,
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Obtener por ID

`GET {{baseUrl}}/api/doctor-areas/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Relacion encontrada exitosamente",
  "data": {
    "id": 1,
    "doctor": {
      "id": 1,
      "code": "MED-01",
      "userId": "69e1b37c482e1e8bb42296f4"
    },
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

- `Relación DoctorArea no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Listar por doctor

`GET {{baseUrl}}/api/doctor-areas/doctor/{doctorId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `doctorId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "No se encontraron áreas de evaluación para este doctor",
  "data": [
    {
      "id": 1,
      "doctorId": 1,
      "evaluationAreaId": 1
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

Otros mensajes de éxito posibles: `Relaciones encontradas exitosamente`

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se encontro un doctor con id : {doctorId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Listar por área de evaluación

`GET {{baseUrl}}/api/doctor-areas/area/{evaluationAreaId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `evaluationAreaId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "No se encontraron doctores para esta área de evaluación",
  "data": [
    {
      "id": 1,
      "doctorId": 1,
      "evaluationAreaId": 1
    }
  ],
  "timestamp": "2026-11-28T15:01:16.343"
}
```

Otros mensajes de éxito posibles: `Relaciones encontradas exitosamente`

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No se encontro un area de evaluacion con id : {evaluationAreaId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Asignar un doctor a un área

`POST {{baseUrl}}/api/doctor-areas`

- **Autenticación:** `Authorization: Bearer <JWT>`

**Cuerpo (`application/json`, `DoctorAreaCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `doctorId` | Integer | obligatorio, mínimo 1 |
| `evaluationAreaId` | Integer | obligatorio, mínimo 1 |

✅ Ejemplo válido:

```json
{
  "doctorId": 1,
  "evaluationAreaId": 1
}
```

**Respuesta exitosa — `201`:**

```json
{
  "success": true,
  "message": "Doctor asociado al área de evaluación exitosamente",
  "data": {
    "id": 1,
    "doctor": {
      "id": 1,
      "code": "MED-01",
      "userId": "69e1b37c482e1e8bb42296f4"
    },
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
{}
```

```json
{
  "success": false,
  "message": "doctorId: El ID del doctor no puede ser nulo, evaluationAreaId: El ID del área de evaluación no puede ser nulo",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.

**Errores de negocio — `400`** (`success: false`, en `message`):

- `El DTO no puede ser nulo`
- `Este doctor ya está asociado a esta área de evaluación`
- `Doctor no encontrado con ID: {doctorId}`
- `Área de evaluación no encontrada con ID: {evaluationAreaId}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Quitar una asignación doctor–área por ID

`DELETE {{baseUrl}}/api/doctor-areas/{id}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `id` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Relación DoctorArea eliminada exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `Relación DoctorArea no encontrada con ID: {id}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---

### Quitar un doctor de un área

`DELETE {{baseUrl}}/api/doctor-areas/doctor/{doctorId}/area/{evaluationAreaId}`

- **Autenticación:** `Authorization: Bearer <JWT>`

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `doctorId` | ruta | Integer | obligatorio |
| `evaluationAreaId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
{
  "success": true,
  "message": "Doctor disociado del área de evaluación exitosamente",
  "timestamp": "2026-11-28T15:01:16.343"
}
```

**Errores de negocio — `400`** (`success: false`, en `message`):

- `No existe relación entre este doctor y esta área de evaluación`
- `Error al disociar doctor del área de evaluación: {message}`

**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).

---
