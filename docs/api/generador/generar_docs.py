"""Genera docs/api/*.md y la colección de Postman a partir del código.
Uso (desde la raíz del repo): python docs/api/generador/generar_docs.py . mensajes.json
"""
import re, glob, os, sys, json, copy

REPO, MSGS = sys.argv[1], sys.argv[2]
os.chdir(REPO)
ROOT = 'src/main/java/backend/msclasificator/'
data = json.load(open(MSGS, encoding='utf-8'))
DTOS, SVCS = data['dtos'], data['services']

# ------------------------------------------------------------------ endpoints
def extract_endpoints():
    out = []
    for f in sorted(glob.glob(ROOT + '*/api/*Controller.java')):
        src = open(f, encoding='utf-8').read()
        base = re.search(r'@RequestMapping\("([^"]*)"\)', src).group(1)
        lines = src.split('\n')
        i = 0
        while i < len(lines):
            m = re.match(r'\s*@(Get|Post|Put|Delete|Patch)Mapping(?:\((?:value\s*=\s*)?"?([^",)]*)"?[^)]*\))?', lines[i])
            if not m:
                i += 1
                continue
            verb, path = m.group(1).upper(), (m.group(2) or '').strip()
            j, sig = i + 1, ''
            while j < len(lines) and '{' not in lines[j]:
                sig += lines[j].strip() + ' '
                j += 1
            sig += lines[j].strip()
            k, depth, body = j + 1, sig.count('{') - sig.count('}'), ''
            while k < len(lines) and depth > 0:
                depth += lines[k].count('{') - lines[k].count('}')
                body += lines[k] + '\n'
                k += 1
            rt = re.search(r'ResponseEntity<(.+?)>\s+\w+\s*\(', sig)
            ret = rt.group(1) if rt else ('boolean' if re.search(r'public\s+boolean', sig) else '?')
            svc = re.findall(r'(\w+)\.(\w+)\(', body)
            svc = [(a, b) for a, b in svc if a.endswith('Service') or a.endswith('service') or 'Service' in a]
            statuses = set(re.findall(r'HttpStatus\.(\w+)', body)) | set(re.findall(r'ResponseEntity\.(ok|badRequest|notFound)\(', body))
            params = re.findall(r'@(PathVariable|RequestParam|RequestBody|ModelAttribute|RequestPart|org\.springframework\.web\.bind\.annotation\.RequestBody)(\([^)]*\))?\s+(?:@\w+\s+)*([\w<>.]+)\s+(\w+)', sig)
            full = (base.rstrip('/') + '/' + path.lstrip('/')).rstrip('/') if path else base
            out.append({'ctrl': os.path.basename(f)[:-5], 'verb': verb, 'path': full,
                        'service': svc[0] if svc else None, 'ret': ret, 'valid': '@Valid' in sig,
                        'params': [(a.split('.')[-1], (b or '').strip('()'), c, d) for a, b, c, d in params],
                        'statuses': sorted(statuses)})
            i = k
    return out

EPS = extract_endpoints()

# ------------------------------------------------------------------ ejemplos
SAMPLE_NAMES = {
    'MedicalImageType': 'Electrocardiograma', 'EvaluationArea': 'Cardiología', 'Dataset': 'Arritmias ECG',
    'DatasetCategory': 'Patológico', 'PrimitiveDatum': 'Frecuencia cardíaca',
}
SAMPLES = {
    'code': 'MED-01', 'userId': '69e1b37c482e1e8bb42296f4', 'document': 'CC10203040', 'patientDocument': 'CC10203040',
    'sex': 'F', 'chiefComplaint': 'Dolor torácico', 'description': '72', 'codeArea': 'CARDIO',
    'diagnosticCode': 'I21', 'diagnosticName': 'Infarto agudo de miocardio', 'numValue': 1,
    'type': 'INTEGER', 'unit': 'BPM', 'imageKey': 'diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png',
    'imageUrl': None,  # obsoleto (ADR-014): siempre null; la imagen se pide a /{id}/content
    'provider': 'minio', 'contentType': 'image/png', 'fileSize': 48213, 'doctorsCount': 3, 'active': True,
    'medicalImageTypeName': 'Electrocardiograma', 'medicalImageTypeActive': True, 'folder': 'diagnostics',
}
DATE_IN = {'dob': '1990-05-10', 'visitDate': '2024-03-15'}
DATE_OUT = {'dob': '1990-05-10T00:00:00.000Z', 'visitDate': '2024-03-15T00:00:00.000Z'}
LDT = '2026-11-28T15:01:16.343'


def entity_of(dto):
    return re.sub(r'(Create|Update|Response|Summary)DTO$', '', dto)


def sample_value(field, typ, dto, request):
    n = field
    if n in DATE_IN and typ == 'Date':
        return DATE_IN[n] if request else DATE_OUT[n]
    if typ == 'LocalDateTime':
        return LDT
    if n == 'name':
        return SAMPLE_NAMES.get(entity_of(dto), 'Ejemplo')
    if n in SAMPLES:
        return SAMPLES[n]
    if n == 'id' or n.endswith('Id'):
        return 1
    if typ in ('Integer', 'int', 'Long', 'long'):
        return 1
    if typ in ('Boolean', 'boolean'):
        return True
    if typ == 'UserInfo':
        return {'name': 'Laura Gómez', 'email': 'laura.gomez@example.com'}
    return 'texto'


def build(dto, request=False, depth=0):
    if dto not in DTOS:
        return None
    d = DTOS[dto]
    fields = list(d['fields'])
    if d['extends'] and d['extends'] in DTOS:
        fields = DTOS[d['extends']]['fields'] + fields
    obj = {}
    for f in fields:
        t = f['type']
        lm = re.match(r'List<(\w+)>', t)
        if lm:
            inner = build(lm.group(1), request, depth + 1) if depth < 2 else None
            obj[f['name']] = [inner] if inner is not None else []
        elif t in DTOS:
            obj[f['name']] = build(t, request, depth + 1) if depth < 2 else None
        else:
            obj[f['name']] = sample_value(f['name'], t, dto, request)
    return obj


def response_example(ret, message, status=200):
    m = re.match(r'ApiResponse<(.+)>$', ret)
    if not m:
        return 'false' if ret == 'boolean' else None
    inner = m.group(1)
    if inner == 'Void':
        payload = None
    elif inner == 'Long':
        payload = 13
    elif inner == 'MedicalImageUrlDTO':
        payload = {'url': 'http://localhost/api/minio/medical-images/diagnostics/3f8a1b2c-4d5e-6f7a-8b9c-0d1e2f3a4b5c.png?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Expires=60&X-Amz-Signature=...', 'expiresInSeconds': 60}
    elif inner.startswith('PagedResponse<'):
        it = inner[len('PagedResponse<'):-1]
        payload = {'content': [build(it)], 'page': 0, 'size': 10, 'totalElements': 1, 'totalPages': 1, 'last': True}
    elif inner.startswith('List<'):
        payload = [build(inner[5:-1])]
    else:
        payload = build(inner)
    res = {'success': True, 'message': message}
    if payload is not None:
        res['data'] = payload
    res['timestamp'] = LDT
    return res


def error_example(message):
    return {'success': False, 'message': message, 'timestamp': LDT}


def pretty(o):
    return json.dumps(o, ensure_ascii=False, indent=2)


def clean_msg(m):
    m = m.replace('{hijosActivos}{}', '{n} sub-diagnóstico(s) activo(s).')
    m = re.sub(r'\{(\w+)\}', lambda x: '{' + x.group(1)[0].lower() + x.group(1)[1:] + '}', m)
    return m.strip()


def service_messages(ep):
    if not ep['service']:
        return [], []
    _, mname = ep['service']
    cls = re.sub(r'Controller$', 'Service', ep['ctrl'])
    info = SVCS.get(cls, {}).get(mname)
    if not info:
        return [], []
    errs = [clean_msg(e) for e in info['errors'] if e not in ('{Message}', '{message}')]
    succ = [clean_msg(s) for s in info['success']]
    # el extractor asigna los mensajes de un helper privado al método público anterior
    for e in HELPER_ERRORS.get((cls, mname), []):
        if e not in errs:
            errs.append(e)
    errs = [e for e in errs if e not in NOT_ERRORS.get((cls, mname), []) and not e.startswith('{nO_')]
    if (cls, mname) in DELEGATES:
        errs, succ = DELEGATES[(cls, mname)]
    return errs, succ


HELPER_ERRORS = {
    ('MedicalImageService', 'openContent'): ['Imagen médica no encontrada con ID: {id}'],
    ('MedicalImageService', 'temporaryUrl'): ['Imagen médica no encontrada con ID: {id}'],
}
NOT_ERRORS = {
    ('MedicalImageService', 'countUndiagnosedByDoctorAndMedicalImageType'): ['Imagen médica no encontrada con ID: {id}'],
    ('MedicalImageService', 'countUndiagnosedForCurrentDoctor'): ['Imagen médica no encontrada con ID: {id}'],
}
# Métodos que delegan en otro (rutas doctor/me, ADR-014): mensajes completos
_TIPO = 'No se encontró el tipo de imagen médica con ID: {medicalImageTypeId}'
DELEGATES = {
    ('MedicalImageService', 'findUndiagnosedForCurrentDoctor'):
        (['Doctor no encontrado para el usuario actual', _TIPO], ['Imágenes médicas no diagnosticadas obtenidas exitosamente']),
    ('MedicalImageService', 'countUndiagnosedForCurrentDoctor'):
        (['Doctor no encontrado para el usuario actual', _TIPO], ['Imágenes médicas pendientes de clasificar']),
}

# ------------------------------------------------------------------ metadatos
FEATURES = [
    ('pacientes', 'Pacientes', ['PatientController']),
    ('doctores-y-areas', 'Doctores y áreas de evaluación', ['DoctorController', 'EvaluationAreaController', 'DoctorAreaController']),
    ('historias-clinicas', 'Historias clínicas y datos clínicos', ['ClinicalRecordController', 'DiagnosisController', 'PatientDatumController', 'PrimitiveDatumController']),
    ('catalogo-cie10', 'Catálogo CIE-10 (diagnósticos médicos)', ['MedicalDiagnosticController']),
    ('imagenes', 'Tipos de imagen e imágenes médicas', ['MedicalImageTypeController', 'MedicalImageController']),
    ('datasets', 'Datasets, categorías y diagnósticos de categoría', ['DatasetController', 'DatasetCategoryController', 'CategoryDiagnosticController']),
    ('clasificacion', 'Clasificación de imágenes (deslizamiento)', ['ImageClassificationController', 'ClassificationDiagnosisController']),
    ('interno', 'Endpoints internos (ms-security)', ['InternalController']),
]
CTRL_TITLE = {
    'PatientController': 'Pacientes', 'DoctorController': 'Doctores', 'EvaluationAreaController': 'Áreas de evaluación',
    'DoctorAreaController': 'Asignación doctor–área', 'ClinicalRecordController': 'Historias clínicas',
    'DiagnosisController': 'Diagnósticos de la historia clínica', 'PatientDatumController': 'Valores de datos clínicos del paciente',
    'PrimitiveDatumController': 'Datos primitivos (definición de datos clínicos)', 'MedicalDiagnosticController': 'Diagnósticos CIE-10',
    'MedicalImageTypeController': 'Tipos de imagen', 'MedicalImageController': 'Imágenes médicas',
    'DatasetController': 'Datasets', 'DatasetCategoryController': 'Categorías de dataset',
    'CategoryDiagnosticController': 'Diagnósticos de categoría', 'ImageClassificationController': 'Clasificaciones (deslizamientos)',
    'ClassificationDiagnosisController': 'Sub-diagnósticos de una clasificación', 'InternalController': 'Internos',
}
SOFT = {'MedicalImageTypeController', 'MedicalImageController', 'MedicalDiagnosticController',
        'DatasetController', 'DatasetCategoryController', 'CategoryDiagnosticController'}
GENERIC = {'findAll': 'Listar (paginado)', 'count': 'Contar', 'findById': 'Obtener por ID', 'create': 'Crear',
           'update': 'Actualizar', 'delete': 'Eliminar'}
SPECIFIC = {
    'searchByName': 'Buscar por nombre (coincidencia parcial)', 'searchByCode': 'Buscar por código (coincidencia parcial)',
    'searchByDocument': 'Buscar por documento (coincidencia parcial)', 'findByUserId': 'Obtener por userId (ms-security)',
    'findByDocument': 'Obtener por documento exacto', 'findByCode': 'Obtener por código exacto',
    'findByPatientId': 'Historias clínicas de un paciente', 'changePatient': 'Cambiar el paciente de una historia clínica',
    'findByClinicalRecordId': 'Listar por historia clínica', 'findByPrimitiveDatumId': 'Valores de un dato primitivo',
    'findByParentDiagnosticId': 'Sub-diagnósticos de un diagnóstico', 'addSubDiagnostic': 'Asignar un sub-diagnóstico a un padre',
    'removeSubDiagnostic': 'Separar un sub-diagnóstico de su padre', 'findByDoctorId': 'Listar por doctor',
    'findByEvaluationAreaId': 'Listar por área de evaluación', 'deleteByDoctorAndArea': 'Quitar un doctor de un área',
    'findByMedicalDiagnosticId': 'Datasets de un diagnóstico padre', 'findByMedicalImageTypeId': 'Dataset activo de un tipo de imagen',
    'findByDatasetId': 'Categorías de un dataset', 'findByDatasetCategoryId': 'Diagnósticos de una categoría',
    'findByMedicalImgId': 'Clasificaciones de una imagen', 'findByImageDiagnosticId': 'Sub-diagnósticos de una clasificación',
    'uploadImage': 'Subir una imagen (multipart)', 'findByMedicalImageType': 'Imágenes de un tipo',
    'findByClinicalRecord': 'Imágenes de una historia clínica',
    'findUndiagnosedByDoctorAndMedicalImageType': 'Cola del doctor: imágenes de un tipo que aún no clasificó',
    'openContent': 'Contenido de la imagen (bytes)', 'temporaryUrl': 'URL temporal firmada (60 s)',
    'countUndiagnosedByDoctorAndMedicalImageType': 'Cola del doctor: cuántas imágenes de un tipo le faltan',
    'findUndiagnosedForCurrentDoctor': 'Mi cola: imágenes de un tipo que aún no clasifiqué',
    'countUndiagnosedForCurrentDoctor': 'Mi cola: cuántas imágenes de un tipo me faltan',
    'assignEvaluationArea': 'Asignar área de evaluación', 'removeEvaluationArea': 'Quitar área de evaluación',
    'existRelation': '¿El usuario es doctor o paciente?', 'existRelationWithDoctor': '¿El usuario es doctor?',
    'existRelationWithPatient': '¿El usuario es paciente?', 'existsDoctorInArea': '¿El doctor pertenece al área?',
}
NOTES = {
    ('MedicalImageController', 'uploadImage'): 'Formato `multipart/form-data`. Tipos permitidos: `image/jpeg`, `image/png`, `image/webp`, `image/tiff`, `application/dicom`; tamaño máximo 10 MB. El tipo de imagen debe estar activo.',
    ('MedicalImageController', 'delete'): 'Soft delete (ADR-013): la imagen se **retira** aunque tenga clasificaciones; su archivo se conserva y sus clasificaciones quedan congeladas. Sale de la cola y de los listados.',
    ('MedicalImageController', 'findById'): 'Devuelve también imágenes retiradas (`active: false`). `imageUrl` es obsoleto y llega `null` (ADR-014): la imagen se pide a `GET /api/medical-images/{id}/content`.',
    ('MedicalImageController', 'openContent'): 'Responde los **bytes** de la imagen (no JSON), con su `Content-Type` y las cabeceras `Cache-Control: no-store, private`, `Content-Disposition: inline` y `X-Content-Type-Options: nosniff`. Pídala con el token (p. ej. `HttpClient` con `responseType: \'blob\'`) y muéstrela con un `blob:`; un `<img src>` directo no envía el token. Sirve también imágenes retiradas. Los errores sí son JSON (`ApiResponse`). Si el almacenamiento falla responde 503.',
    ('MedicalImageController', 'temporaryUrl'): 'Opcional, para casos que necesiten una URL directa (p. ej. un visor externo). La URL deja de servir a los 60 segundos y no se guarda. Prefiera `/content`. Si el almacenamiento falla responde 503.',
    ('MedicalImageController', 'countUndiagnosedByDoctorAndMedicalImageType'): 'Mismo criterio que la cola, pero devuelve solo el número, sin URLs ni imágenes. Un doctor solo puede pedir el suyo; prefiera la ruta `doctor/me`.',
    ('MedicalImageController', 'findUndiagnosedByDoctorAndMedicalImageType'): 'Solo imágenes activas del tipo que el doctor no ha clasificado. Es la cola del "Tinder médico". Un doctor solo puede pedir la suya (otro id: "Doctor no encontrado con ID"); admin, la de cualquiera. Prefiera la ruta `doctor/me`.',
    ('MedicalImageController', 'findUndiagnosedForCurrentDoctor'): 'La cola del doctor que hace la petición (ADR-014). Si el usuario no es doctor: "Doctor no encontrado para el usuario actual".',
    ('MedicalImageController', 'countUndiagnosedForCurrentDoctor'): 'Conteo de la cola del doctor que hace la petición (ADR-014), para los contadores del menú. Si el usuario no es doctor: "Doctor no encontrado para el usuario actual".',
    ('MedicalImageTypeController', 'delete'): 'Soft delete: retira el tipo (pierde su área). Se rechaza si tiene un dataset activo.',
    ('MedicalImageTypeController', 'findById'): 'Devuelve también tipos retirados (`active: false`).',
    ('MedicalDiagnosticController', 'delete'): 'Soft delete: retira el diagnóstico. Se rechaza con sub-diagnósticos activos, si define categorías activas o si es padre de un dataset activo.',
    ('MedicalDiagnosticController', 'findById'): 'Devuelve también diagnósticos retirados (`active: false`).',
    ('MedicalDiagnosticController', 'create'): 'El código CIE-10 es único entre todos los diagnósticos, incluidos los retirados.',
    ('DatasetController', 'delete'): 'Soft delete: retira el dataset y sus categorías. Las clasificaciones se conservan.',
    ('DatasetCategoryController', 'delete'): 'Soft delete: retira la categoría. Su `numValue` nunca se reutiliza.',
    ('CategoryDiagnosticController', 'delete'): 'Soft delete: retira el diagnóstico de la categoría; queda en la definición histórica.',
    ('ImageClassificationController', 'create'): 'Un deslizamiento = un POST. El tipo de la imagen debe tener dataset activo y área de evaluación; el doctor debe pertenecer a esa área; la categoría debe ser del dataset activo; un doctor clasifica una imagen una sola vez; la imagen no puede estar retirada; un doctor solo clasifica con su propio `doctorId` (admin puede hacerlo por otro, ADR-014). La respuesta trae en `diagnostics` la definición de la categoría vigente al deslizar.',
    ('ImageClassificationController', 'delete'): 'No se puede borrar si la imagen está retirada (clasificación congelada). Un doctor solo borra las suyas (ADR-014).',
    ('ClassificationDiagnosisController', 'create'): 'Detalle opcional: el diagnóstico debe estar en la definición de la categoría vigente al deslizar. No se permite si la imagen está retirada.',
    ('ClassificationDiagnosisController', 'delete'): 'No se permite si la imagen de la clasificación está retirada.',
    ('PatientController', 'create'): 'Verifica el `userId` en ms-security y le asigna el rol `patient` como último paso. Si ms-security falla responde 503 y no se guarda nada.',
    ('DoctorController', 'create'): 'Verifica el `userId` en ms-security y le asigna el rol `doctor` como último paso. Si ms-security falla responde 503 y no se guarda nada.',
    ('PatientController', 'findById'): 'Incluye `userInfo` (nombre y email) desde ms-security; si ms-security falla responde 503.',
    ('DoctorController', 'findById'): 'Incluye `userInfo` (nombre y email) desde ms-security; si ms-security falla responde 503.',
    ('DoctorController', 'delete'): 'Se rechaza si el doctor tiene clasificaciones. Quita sus asignaciones a áreas (descuenta `doctorsCount`).',
    ('EvaluationAreaController', 'delete'): 'Se rechaza si el área tiene tipos de imagen activos. Si tiene doctores, se borra igual y el mensaje indica cuántas asignaciones se quitaron.',
    ('PrimitiveDatumController', 'delete'): 'Se rechaza si hay valores de pacientes registrados con ese dato.',
    ('PrimitiveDatumController', 'update'): 'El tipo solo se puede cambiar si no hay valores de pacientes registrados.',
    ('PatientDatumController', 'create'): 'El valor (`description`) debe ser compatible con el tipo del dato primitivo (p. ej. `INTEGER` → número entero). Un valor en blanco se acepta.',
    ('ClinicalRecordController', 'create'): 'La fecha de visita no puede ser futura.',
    ('ClinicalRecordController', 'update'): 'La fecha de visita no puede ser futura.',
    ('ClinicalRecordController', 'delete'): 'Desvincula sus imágenes (no las borra) y elimina sus datos y diagnósticos clínicos.',
    ('PatientController', 'delete'): 'Desvincula las imágenes de sus historias clínicas y elimina sus historias clínicas.',
}
HTTP_SUCCESS = {'CREATED': 201}


OVERRIDES = {
    ('ImageClassificationController', 'create'): 'Clasificar una imagen (deslizamiento)',
    ('ImageClassificationController', 'delete'): 'Eliminar una clasificación',
    ('ClassificationDiagnosisController', 'create'): 'Agregar un sub-diagnóstico a una clasificación',
    ('ClassificationDiagnosisController', 'delete'): 'Quitar un sub-diagnóstico de una clasificación',
    ('DoctorAreaController', 'create'): 'Asignar un doctor a un área',
    ('DoctorAreaController', 'delete'): 'Quitar una asignación doctor–área por ID',
    ('CategoryDiagnosticController', 'create'): 'Agregar un diagnóstico a una categoría',
    ('InternalController', 'create'): 'Registrar (lo llama ms-security)',
}


def summary(ep):
    mname = ep['service'][1] if ep['service'] else ''
    if (ep['ctrl'], mname) in OVERRIDES:
        return OVERRIDES[(ep['ctrl'], mname)]
    if ep['ctrl'] in SOFT and mname == 'delete':
        return 'Retirar (soft delete)'
    return SPECIFIC.get(mname) or GENERIC.get(mname) or mname


def success_status(ep):
    if ep['ctrl'] == 'InternalController':
        return 200
    return 201 if 'CREATED' in ep['statuses'] else 200


def body_dto(ep):
    for kind, _, typ, _ in ep['params']:
        if kind == 'RequestBody':
            return typ
    # ClinicalRecordController usa la anotación con nombre completo
    if ep['ctrl'] == 'ClinicalRecordController' and ep['verb'] in ('POST', 'PUT') and ep['service']:
        return 'ClinicalRecordCreateDTO' if ep['verb'] == 'POST' else 'ClinicalRecordUpdateDTO'
    return None


def dto_fields(dto):
    d = DTOS[dto]
    fs = list(d['fields'])
    if d['extends'] and d['extends'] in DTOS:
        fs = DTOS[d['extends']]['fields'] + fs
    return fs


def rules_text(f):
    parts = []
    for r in f['rules']:
        if r['rule'] in ('NotNull', 'NotBlank'):
            parts.append('obligatorio' + (' (no vacío)' if r['rule'] == 'NotBlank' else ''))
        elif r['rule'] == 'Size':
            parts.append('longitud ' + r['args'].replace('min = ', 'mín. ').replace('max = ', 'máx. '))
        elif r['rule'] == 'Pattern':
            parts.append('patrón `' + re.search(r'"(.*)"', r['args']).group(1).replace('\\\\', '\\') + '`')
        elif r['rule'] == 'Min':
            parts.append('mínimo ' + re.sub(r'value\s*=\s*', '', r['args']))
        elif r['rule'] == 'DateTimeFormat':
            parts.append('fecha `yyyy-MM-dd`')
    seen = []
    for p in parts:
        if p not in seen:
            seen.append(p)
    return ', '.join(seen) or 'opcional'


def validation_messages(dto):
    msgs = []
    for f in dto_fields(dto):
        for r in f['rules']:
            if r['message']:
                msgs.append(f"{f['name']}: {r['message']}")
    return msgs


def param_rows(ep):
    rows = []
    for kind, args, typ, name in ep['params']:
        if kind == 'PathVariable':
            rows.append((f'`{name}`', 'ruta', typ, 'obligatorio'))
        elif kind == 'RequestParam':
            pname = re.search(r'"(\w+)"', args).group(1) if '"' in args else name
            req = 'opcional' if 'required = false' in args else ('opcional, por defecto `' + re.search(r'defaultValue\s*=\s*"([^"]*)"', args).group(1) + '`' if 'defaultValue' in args else 'obligatorio')
            rows.append((f'`{pname}`', 'query' if ep['verb'] == 'GET' else 'form-data', typ, req))
        elif kind == 'RequestPart':
            rows.append(('`file`', 'form-data', 'archivo', 'obligatorio'))
        elif kind == 'ModelAttribute':
            rows += [('`page`', 'query', 'int', 'opcional, por defecto `0` (mín. 0)'),
                     ('`size`', 'query', 'int', 'opcional, por defecto `10` (1–100)'),
                     ('`sortBy`', 'query', 'String', 'opcional, por defecto `id` (campo de la entidad)'),
                     ('`direction`', 'query', 'String', 'opcional, `asc` (defecto) o `desc`')]
    return rows


def example_path(ep):
    def repl(m):
        n = m.group(1)
        return {'userId': '69e1b37c482e1e8bb42296f4', 'code': 'MED-01', 'document': 'CC10203040'}.get(n, '1')
    p = re.sub(r'\{(\w+)\}', repl, ep['path'])
    for kind, args, typ, name in ep['params']:
        if kind == 'RequestParam' and ep['verb'] == 'GET':
            pname = re.search(r'"(\w+)"', args).group(1) if '"' in args else name
            p += ('&' if '?' in p else '?') + f'{pname}=' + {'query': 'infarto'}.get(pname, 'valor')
    return p


def invalid_body(dto):
    body = build(dto, request=True)
    bad = {}
    for f in dto_fields(dto):
        rules = [r['rule'] for r in f['rules']]
        if 'Pattern' in rules:
            bad[f['name']] = '123'
        elif 'NotBlank' in rules:
            bad[f['name']] = ''
        elif 'NotNull' in rules:
            continue
        else:
            bad[f['name']] = body.get(f['name'])
    return bad


def invalid_messages(dto, bad):
    msgs = []
    for f in dto_fields(dto):
        v = bad.get(f['name'], None)
        for r in f['rules']:
            if not r['message']:
                continue
            if r['rule'] == 'NotNull' and v is None:
                msgs.append(f"{f['name']}: {r['message']}")
            elif r['rule'] == 'NotBlank' and (v is None or v == ''):
                msgs.append(f"{f['name']}: {r['message']}")
            elif r['rule'] == 'Pattern' and v not in (None, '') and not re.match(re.search(r'"(.*)"', r['args']).group(1).replace('\\\\', '\\'), str(v)):
                msgs.append(f"{f['name']}: {r['message']}")
            elif r['rule'] == 'Size' and isinstance(v, str) and v != '':
                mn = re.search(r'min\s*=\s*(\d+)', r['args'])
                if mn and len(v) < int(mn.group(1)):
                    msgs.append(f"{f['name']}: {r['message']}")
    return msgs

# ------------------------------------------------------------------ markdown
def anchor(ep):
    return (ep['verb'] + '-' + ep['path']).lower().replace('/', '-').replace('{', '').replace('}', '')


def render_endpoint(ep):
    out = []
    mname = ep['service'][1] if ep['service'] else ''
    public = ep['path'].startswith('/api/public')
    out.append(f"### {summary(ep)}\n")
    out.append(f"`{ep['verb']} {{{{baseUrl}}}}{ep['path']}`\n")
    out.append(f"- **Autenticación:** {'ninguna (endpoint público para ms-security)' if public else '`Authorization: Bearer <JWT>`'}")
    note = NOTES.get((ep['ctrl'], mname))
    if note:
        out.append(f"- **Reglas:** {note}")
    out.append('')
    rows = param_rows(ep)
    if rows:
        out.append('| Parámetro | Ubicación | Tipo | Requerido |')
        out.append('|---|---|---|---|')
        for r in rows:
            out.append('| ' + ' | '.join(r) + ' |')
        out.append('')
    dto = body_dto(ep)
    if dto and dto in DTOS:
        out.append(f"**Cuerpo (`application/json`, `{dto}`):**\n")
        out.append('| Campo | Tipo | Reglas |')
        out.append('|---|---|---|')
        for f in dto_fields(dto):
            out.append(f"| `{f['name']}` | {f['type']} | {rules_text(f)} |")
        out.append('')
        out.append('✅ Ejemplo válido:\n')
        out.append('```json\n' + pretty(build(dto, request=True)) + '\n```\n')
    errs, succ = service_messages(ep)
    status = success_status(ep)
    msg = succ[0] if succ else 'OK'
    ex = response_example(ep['ret'], msg, status)
    out.append(f"**Respuesta exitosa — `{status}`:**\n")
    if ep['ret'] == 'boolean':
        out.append('```json\ntrue\n```\n')
    elif ep['ret'] == 'InputStreamResource':
        out.append('```http\nHTTP/1.1 200\nContent-Type: image/png\nContent-Length: 48213\nCache-Control: no-store, private\nContent-Disposition: inline\nX-Content-Type-Options: nosniff\n\n<bytes de la imagen>\n```\n')
    elif ex is not None:
        out.append('```json\n' + pretty(ex) + '\n```\n')
    if len(succ) > 1:
        out.append('Otros mensajes de éxito posibles: ' + '; '.join(f'`{s}`' for s in succ[1:]) + '\n')
    # errores
    errors = []
    if dto and dto in DTOS and (ep['valid'] or ep['ctrl'] != 'InternalController'):
        bad = invalid_body(dto)
        msgs = invalid_messages(dto, bad)
        if msgs and ep['valid']:
            out.append('❌ Ejemplo inválido (validación del cuerpo) — `400`:\n')
            out.append('```json\n' + pretty(bad) + '\n```\n')
            out.append('```json\n' + pretty(error_example(', '.join(msgs))) + '\n```\n')
            out.append('> Con varios campos inválidos el mensaje los concatena con `, `; el orden puede variar.\n')
    if errs:
        out.append('**Errores de negocio — `400`** (`success: false`, en `message`):\n')
        for e in errs:
            out.append(f'- `{e}`')
        out.append('')
    if ep['path'].startswith('/api/patients') or ep['path'].startswith('/api/doctors'):
        if mname in ('create', 'findById', 'findByUserId', 'findByDocument', 'findByCode'):
            out.append('**`503`:** ms-security no responde o responde incompleto (mensaje propio del servicio de identidad).\n')
    if mname in ('openContent', 'temporaryUrl', 'uploadImage'):
        out.append('**`503`:** el almacenamiento de imágenes (MinIO/S3) no responde.\n')
    if not public:
        out.append('**Seguridad:** `401` sin token o token inválido · `403` sin permiso para esta ruta (o paciente que intenta modificar datos clínicos) · `503` si ms-security no responde. Datos ajenos al usuario: `400` "no encontrado" (README, sección 2.1).\n')
    out.append('---\n')
    return '\n'.join(out)


def render_feature(slug, title, ctrls):
    out = [f'# {title}\n', '> Generado a partir del código de `main`. Convenciones comunes (autenticación, formato de respuesta, paginación, fechas y códigos de error) en [README.md](README.md).\n']
    eps = [e for e in EPS if e['ctrl'] in ctrls]
    out.append('## Índice\n')
    for c in ctrls:
        out.append(f'**{CTRL_TITLE[c]}**\n')
        out.append('| Método | Ruta | Acción |')
        out.append('|---|---|---|')
        for e in [x for x in eps if x['ctrl'] == c]:
            out.append(f"| `{e['verb']}` | `{e['path']}` | {summary(e)} |")
        out.append('')
    for c in ctrls:
        out.append(f'## {CTRL_TITLE[c]}\n')
        for e in [x for x in eps if x['ctrl'] == c]:
            out.append(render_endpoint(e))
    return '\n'.join(out)


os.makedirs('docs/api', exist_ok=True)
for slug, title, ctrls in FEATURES:
    open(f'docs/api/{slug}.md', 'w', encoding='utf-8', newline='\r\n').write(render_feature(slug, title, ctrls))

# ------------------------------------------------------------------ postman
def pm_url(ep):
    path = ep['path']
    segs, variables = [], []
    for s in path.strip('/').split('/'):
        m = re.match(r'\{(\w+)\}', s)
        if m:
            segs.append(':' + m.group(1))
            variables.append({'key': m.group(1), 'value': {'userId': '69e1b37c482e1e8bb42296f4', 'code': 'MED-01', 'document': 'CC10203040'}.get(m.group(1), '1')})
        else:
            segs.append(s)
    query = []
    for kind, args, typ, name in ep['params']:
        if kind == 'ModelAttribute':
            query += [{'key': 'page', 'value': '0'}, {'key': 'size', 'value': '10'},
                      {'key': 'sortBy', 'value': 'id', 'disabled': True}, {'key': 'direction', 'value': 'asc', 'disabled': True}]
        elif kind == 'RequestParam' and ep['verb'] == 'GET':
            pname = re.search(r'"(\w+)"', args).group(1) if '"' in args else name
            query.append({'key': pname, 'value': 'infarto'})
    raw = '{{baseUrl}}/' + '/'.join(segs)
    if query:
        raw += '?' + '&'.join(f"{q['key']}={q['value']}" for q in query if not q.get('disabled'))
    u = {'raw': raw, 'host': ['{{baseUrl}}'], 'path': segs}
    if query:
        u['query'] = query
    if variables:
        u['variable'] = variables
    return u


def pm_request(ep, body=None, name=None):
    req = {'method': ep['verb'], 'header': [], 'url': pm_url(ep)}
    if ep['path'].startswith('/api/public'):
        req['auth'] = {'type': 'noauth'}
    mname = ep['service'][1] if ep['service'] else ''
    if mname == 'uploadImage':
        req['body'] = {'mode': 'formdata', 'formdata': [
            {'key': 'file', 'type': 'file', 'src': []},
            {'key': 'medicalImageTypeId', 'value': '1', 'type': 'text'},
            {'key': 'folder', 'value': 'diagnostics', 'type': 'text'},
            {'key': 'clinicalRecordId', 'value': '1', 'type': 'text', 'disabled': True}]}
    elif body is not None:
        req['header'].append({'key': 'Content-Type', 'value': 'application/json'})
        req['body'] = {'mode': 'raw', 'raw': pretty(body), 'options': {'raw': {'language': 'json'}}}
    note = NOTES.get((ep['ctrl'], mname))
    req['description'] = summary(ep) + ('. ' + note if note else '')
    return req


def pm_response(name, req, code, body):
    return {'name': name, 'status': {200: 'OK', 201: 'Created', 400: 'Bad Request'}[code],
            'code': code, '_postman_previewlanguage': 'json', 'header': [{'key': 'Content-Type', 'value': 'application/json'}],
            'body': body if isinstance(body, str) else pretty(body)}


folders = []
for slug, title, ctrls in FEATURES:
    sub = []
    for c in ctrls:
        items = []
        for ep in [x for x in EPS if x['ctrl'] == c]:
            dto = body_dto(ep)
            body = build(dto, request=True) if dto and dto in DTOS else None
            req = pm_request(ep, body)
            errs, succ = service_messages(ep)
            status = success_status(ep)
            ok = 'true' if ep['ret'] == 'boolean' else response_example(ep['ret'], succ[0] if succ else 'OK', status)
            if ep['ret'] == 'InputStreamResource':
                responses = [{'name': 'Éxito (bytes de la imagen)', 'status': 'OK', 'code': 200, '_postman_previewlanguage': 'text',
                              'header': [{'key': 'Content-Type', 'value': 'image/png'}, {'key': 'Cache-Control', 'value': 'no-store, private'},
                                         {'key': 'Content-Disposition', 'value': 'inline'}, {'key': 'X-Content-Type-Options', 'value': 'nosniff'}],
                              'body': '<bytes de la imagen>'}]
            else:
                responses = [pm_response('Éxito', req, status, ok)]
            if errs:
                responses.append(pm_response('Error de negocio', req, 400, error_example(errs[0])))
            item = {'name': f"{summary(ep)} — {ep['verb']} {ep['path']}", 'request': req, 'response': responses}
            items.append(item)
            if dto and dto in DTOS and ep['valid']:
                bad = invalid_body(dto)
                msgs = invalid_messages(dto, bad)
                if msgs:
                    breq = pm_request(ep, bad)
                    items.append({'name': f"❌ Inválido (validación) — {ep['verb']} {ep['path']}", 'request': breq,
                                  'response': [pm_response('Validación', breq, 400, error_example(', '.join(msgs)))]})
        sub.append({'name': CTRL_TITLE[c], 'item': items})
    folders.append({'name': title, 'item': sub})

collection = {
    'info': {'name': 'ms-clasificator', 'description': 'API de ms-clasificator (clasificación de imágenes médicas). Generada desde el código de main. Ver docs/api/README.md para convenciones y códigos de error.',
             'schema': 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json'},
    'auth': {'type': 'bearer', 'bearer': [{'key': 'token', 'value': '{{token}}', 'type': 'string'}]},
    'variable': [{'key': 'baseUrl', 'value': 'http://localhost/api/clasificator', 'type': 'string'},
                 {'key': 'token', 'value': '', 'type': 'string'}],
    'item': folders,
}
json.dump(collection, open('docs/api/ms-clasificator.postman_collection.json', 'w', encoding='utf-8', newline='\n'), ensure_ascii=False, indent=2)
print('endpoints:', len(EPS))
for slug, title, ctrls in FEATURES:
    print(slug, sum(1 for e in EPS if e['ctrl'] in ctrls))
missing = [e['ctrl'] for e in EPS if not any(e['ctrl'] in c for _, _, c in FEATURES)]
print('sin feature:', missing)
