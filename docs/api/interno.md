# Endpoints internos (ms-security)

> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Internos**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/public/internal/exist-relation/{userId}` | ¿El usuario es doctor o paciente? |
| `GET` | `/api/public/internal/exist-relation-doctor/{userId}` | ¿El usuario es doctor? |
| `GET` | `/api/public/internal/exist-relation-patient/{userId}` | ¿El usuario es paciente? |
| `GET` | `/api/public/internal/exists-doctor-in-area/{doctorId}/{evaluationAreaId}` | ¿El doctor pertenece al área? |
| `POST` | `/api/public/internal/register/doctor` | Registrar (lo llama ms-security) |
| `POST` | `/api/public/internal/register/patient` | Registrar (lo llama ms-security) |

## Internos

### ¿El usuario es doctor o paciente?

`GET {{baseUrl}}/api/public/internal/exist-relation/{userId}`

- **Autenticación:** ninguna (endpoint público para ms-security)

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `userId` | ruta | String | obligatorio |

**Respuesta exitosa — `200`:**

```json
true
```

---

### ¿El usuario es doctor?

`GET {{baseUrl}}/api/public/internal/exist-relation-doctor/{userId}`

- **Autenticación:** ninguna (endpoint público para ms-security)

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `userId` | ruta | String | obligatorio |

**Respuesta exitosa — `200`:**

```json
true
```

---

### ¿El usuario es paciente?

`GET {{baseUrl}}/api/public/internal/exist-relation-patient/{userId}`

- **Autenticación:** ninguna (endpoint público para ms-security)

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `userId` | ruta | String | obligatorio |

**Respuesta exitosa — `200`:**

```json
true
```

---

### ¿El doctor pertenece al área?

`GET {{baseUrl}}/api/public/internal/exists-doctor-in-area/{doctorId}/{evaluationAreaId}`

- **Autenticación:** ninguna (endpoint público para ms-security)

| Parámetro | Ubicación | Tipo | Requerido |
|---|---|---|---|
| `doctorId` | ruta | Integer | obligatorio |
| `evaluationAreaId` | ruta | Integer | obligatorio |

**Respuesta exitosa — `200`:**

```json
true
```

---

### Registrar (lo llama ms-security)

`POST {{baseUrl}}/api/public/internal/register/doctor`

- **Autenticación:** ninguna (endpoint público para ms-security)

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
true
```

---

### Registrar (lo llama ms-security)

`POST {{baseUrl}}/api/public/internal/register/patient`

- **Autenticación:** ninguna (endpoint público para ms-security)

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

**Respuesta exitosa — `200`:**

```json
true
```

---
