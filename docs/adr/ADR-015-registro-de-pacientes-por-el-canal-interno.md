# ADR-015: Registro de pacientes por el canal interno

- **Estado:** Aceptado (junto con el ADR-016 de ms-security)
- **Fecha:** 2026-12-14
- **Área:** Seguridad / Arquitectura
- **Equivale a:** [ADR-016 de ms-security](https://github.com/xq25/ms-security/blob/feat/re-estructuracion/docs/adr/ADR-016-registros-publicos-de-ms-clasificator.md)
- **Extiende:** [ADR-014](ADR-014-pertenencia-de-datos-y-entrega-protegida-de-imagenes.md) (el paciente solo consulta)

## Contexto
- `POST /api/public/internal/register/doctor` y `/register/patient` eran públicas (también a través de nginx) y no pedían `secretKey`. Cualquiera podía ligar cualquier `userId` a un doctor o paciente, y el alta le pedía a ms-security el rol `doctor` o `patient`: una escalada de privilegios.
- `exist-relation/{userId}` era pública y revelaba si un `userId` es doctor o paciente.
- El registro de pacientes del front fallaba siempre: ms-security ya asigna `patient` al registrar y el alta lo pedía otra vez.

## Decisión
1. Se quitan `register/doctor` y `register/patient`.
2. **Paciente:** lo crea ms-security dentro de su registro público, con `POST /api/public/internal/patients` y la cabecera `secretKey` (`InternalSecret`, comparación en tiempo constante).
   - Mismas validaciones que `POST /api/patients` (`PatientService.createForRegistration`), pero sin `AccessPolicy` (lo autoriza el secreto) y sin pedir el rol, que ms-security ya asignó.
   - Responde `201`, `400` con el motivo o `401` sin secreto.
3. **Doctor:** solo lo crea `admin` con `POST /api/doctors`.
4. `exist-relation/{userId}`, que llama ms-security antes de borrar un usuario, exige `secretKey`.
5. `exist-relation-doctor`, `exist-relation-patient` y `exists-doctor-in-area` siguen públicas porque las usa el front. Cerrarlas es una mejora futura.
6. Sin `ms.secret.key` el servicio no arranca: la variable es `MS_SECRET_KEY`, con el mismo valor que en ms-security.

## Alternativas consideradas
- **Crear el paciente con el token del propio usuario.** Haría que el paciente escriba datos clínicos, en contra del ADR-014.
- **Mantener `register/patient` con `secretKey`.** El front no puede guardar el secreto, así que la llamada tendría que pasar por ms-security de todos modos.

## Consecuencias
- Se despliega después de ms-security, que ya envía `secretKey` y usa la ruta nueva. El front deja de llamar a los registros (F-6 de ms-security).
- Un `401` en `patients` es un secreto mal configurado: ms-security responde `503` y deshace el registro.
