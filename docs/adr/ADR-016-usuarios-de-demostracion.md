# ADR-016: Usuarios de demostración en el script de inicialización

- **Estado:** Aceptado
- **Fecha:** 2026-12-16
- **Área:** Persistencia / Datos
- **Equivale a:** [ADR-026 de ms-security](https://github.com/xq25/ms-security/blob/feat/usuarios-fijos/docs/adr/ADR-026-usuarios-fijos.md) (usuarios fijos en `mongo-init.js`)
- **Extiende:** [ADR-011](ADR-011-soft-delete-y-esquema-versionado.md) (esquema y datos versionados en `docker/init/`)
- **Origen:** entrega final del proyecto

## Contexto
- Una instalación nueva quedaba sin médicos ni pacientes: había que registrarlos y crearles historias clínicas a mano antes de probar la clasificación o la consulta del paciente.
- ms-clasificator no tiene usuarios propios. `doctor.user_id` y `patient.user_id` guardan el `_id` de Mongo del usuario de ms-security, y `ActorDirectory` arma el `Actor` (ADR-014) buscando por ese valor.
- ms-security fija ahora los `_id` de seis usuarios en su `mongo-init.js` (ADR-026 de ms-security), así que ms-clasificator puede enlazarlos sin pasos manuales.

## Decisión
1. `docker/init/03-usuarios-demo.sql` corre después de `01-schema.sql` y `02-data.sql`, en el mismo `docker-entrypoint-initdb.d`. Crea:

   | `user_id` | Fila | Datos |
   |---|---|---|
   | `6b22fe2235a4f33640000003` | `doctor` `MED-FBC-01` (Felipe Buitrago Carmona) | Áreas NEURO y PULMON |
   | `6b22fe2235a4f33640000004` | `doctor` `MED-JQR-01` (Jacobo Quintero Ramirez) | Áreas CARDIO y OFTALMO |
   | `6b22fe2235a4f33640000005` | `patient` `CC9000000005` (Felipe, cuenta `+paciente`) | 3 historias clínicas |
   | `6b22fe2235a4f33640000006` | `patient` `CC9000000006` (Jacobo, cuenta `+paciente`) | 3 historias clínicas |

   Los administradores (`…0001` y `…0002`) no tienen fila en MySQL.
2. Los `_id` son un contrato con el `mongo-init.js` de ms-security: cambiar uno exige cambiarlo en los dos scripts.
3. Cada historia tiene motivo y fecha de consulta, datos clínicos (`patient_datum`) con signos vitales y laboratorios de los datos primitivos de `02-data.sql`, y diagnósticos CIE-10 del catálogo. Los datos son ficticios.
4. Los ids de catálogo (áreas, datos primitivos, diagnósticos) se buscan por código o nombre con `INSERT … SELECT`, nunca con ids numéricos supuestos.
5. Idempotente: `INSERT IGNORE` donde hay clave única (`doctor`, `doctor_area`, `patient`) y `WHERE NOT EXISTS` en historias (paciente + fecha de visita), datos (historia + dato primitivo) y diagnósticos (historia + diagnóstico). Usa `SET NAMES utf8mb4` (bug #29).
6. `evaluation_area.doctors_count`, que mantiene `DoctorAreaService`, se recalcula desde `doctor_area`, igual que si las áreas se hubieran asignado por la API.
7. Sin imágenes médicas: necesitan el archivo en MinIO y se suben desde el front.

## Alternativas consideradas
- **Crear médicos y pacientes por la API después de arrancar:** exige un administrador con sesión y varios pasos manuales en cada instalación. Descartada.
- **Ids numéricos fijos para áreas, datos y diagnósticos:** más corto, pero se rompe en silencio si el catálogo cambia. Descartada.
- **Incluir imágenes de ejemplo:** el script de MySQL no puede subir archivos a MinIO. Descartada.

## Consecuencias
- Una instalación nueva queda lista para entrar como médico o paciente y ver historias clínicas. La cola de clasificación sigue vacía hasta que se suban imágenes y exista un dataset activo.
- Contra una base existente el 03 se corre a mano (ver README). Si un `user_id` ya está ligado a otro doctor o paciente, o el documento o código ya existe, `INSERT IGNORE` lo omite y esa persona queda sin sus datos de demostración.
- Con el servicio en marcha, `ActorDirectory` puede tardar hasta 5 minutos (su caché) en reconocer a un usuario recién enlazado.
