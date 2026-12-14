# Endpoints internos (ms-security)

> Generado a partir del código de `main`; actualizado con el [ADR-015](../adr/ADR-015-registro-de-pacientes-por-el-canal-interno.md): `register/doctor` y `register/patient` ya no existen. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).

## Índice

**Internos**

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/public/internal/exist-relation/{userId}` | ¿El usuario es doctor o paciente? (`secretKey`) |
| `GET` | `/api/public/internal/exist-relation-doctor/{userId}` | ¿El usuario es doctor? |
| `GET` | `/api/public/internal/exist-relation-patient/{userId}` | ¿El usuario es paciente? |
| `GET` | `/api/public/internal/exists-doctor-in-area/{doctorId}/{evaluationAreaId}` | ¿El doctor pertenece al área? |
| `POST` | `/api/public/internal/patients` | Crear el paciente de un usuario recién registrado (`secretKey`, lo llama ms-security) |

## Internos

### ¿El usuario es doctor o paciente?

`GET {{baseUrl}}/api/public/internal/exist-relation/{userId}`

- **Autenticación:** cabecera `secretKey` (la llama ms-security antes de borrar un usuario). Sin ella o distinta: `401` "Acceso interno no autorizado"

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

### Crear el paciente de un usuario recién registrado

`POST {{baseUrl}}/api/public/internal/patients`

- **Autenticación:** cabecera `secretKey`. La llama ms-security dentro de su registro público ([ADR-015](../adr/ADR-015-registro-de-pacientes-por-el-canal-interno.md)); no asigna el rol `patient`, que ms-security ya asignó.

**Cuerpo (`application/json`, `PatientCreateDTO`):**

| Campo | Tipo | Reglas |
|---|---|---|
| `document` | String | obligatorio (no vacío), patrón `^(TI|CC)\d{6,11}$` |
| `dob` | Date | obligatorio, fecha `yyyy-MM-dd`, no futura |
| `sex` | String | obligatorio (no vacío) |
| `userId` | String | obligatorio (no vacío); debe existir en ms-security y no tener paciente |

✅ Ejemplo válido:

```json
{
  "document": "CC10203040",
  "dob": "1990-05-10",
  "sex": "F",
  "userId": "69e1b37c482e1e8bb42296f4"
}
```

**Respuesta exitosa — `201`:** `ApiResponse` con el `PatientSummaryDTO` y el mensaje "Paciente registrado exitosamente.".

**Errores:** `400` con el motivo ("Ya existe un paciente con el documento: …", "La fecha de nacimiento no puede ser futura", validación del cuerpo…); `401` sin `secretKey`.

---
