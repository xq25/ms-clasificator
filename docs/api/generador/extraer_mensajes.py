"""Extrae mensajes de validación (DTOs) y de negocio (servicios) a JSON.
Uso (desde la raíz del repo): python docs/api/generador/extraer_mensajes.py . mensajes.json
"""
import re, glob, os, sys, json

os.chdir(sys.argv[1])
ROOT = 'src/main/java/backend/msclasificator/'

# --- DTOs: campos, tipo, reglas y mensajes ---
dtos = {}
for f in glob.glob(ROOT + '*/api/dto/*.java'):
    src = open(f, encoding='utf-8').read()
    name = os.path.basename(f)[:-5]
    ext = re.search(r'class \w+ extends (\w+)', src)
    fields, pending = [], []
    for line in src.split('\n'):
        s = line.strip()
        a = re.match(r'@(NotNull|NotBlank|Size|Pattern|Min|Max|DateTimeFormat)(\((.*)\))?', s)
        if a:
            args = a.group(3) or ''
            msg = re.search(r'message\s*=\s*"([^"]*)"', args)
            rule = re.sub(r',?\s*message\s*=\s*"[^"]*"', '', args).strip(', ')
            pending.append({'rule': a.group(1), 'args': rule, 'message': msg.group(1) if msg else None})
            continue
        m = re.match(r'private\s+([\w<>, ]+)\s+(\w+)\s*(=.*)?;', s)
        if m:
            fields.append({'name': m.group(2), 'type': m.group(1).strip(), 'rules': pending})
            pending = []
    dtos[name] = {'extends': ext.group(1) if ext else None, 'fields': fields}

# --- servicios: mensajes de error y de éxito por método ---
svc = {}
for f in glob.glob(ROOT + '*/application/*Service.java'):
    src = open(f, encoding='utf-8').read()
    name = os.path.basename(f)[:-5]
    lines = src.split('\n')
    starts = [i for i, l in enumerate(lines) if re.match(r'\s+public\s+[\w<>\[\], ?]+\s+\w+\s*\(', l)]
    methods = {}
    for k, i in enumerate(starts):
        mname = re.search(r'public\s+[\w<>\[\], ?]+\s+(\w+)\s*\(', lines[i]).group(1)
        body = '\n'.join(lines[i:(starts[k + 1] if k + 1 < len(starts) else len(lines))])
        def lits(pattern):
            res = []
            for m in re.finditer(pattern, body, flags=re.S):
                expr = re.sub(r'\s+', ' ', m.group(1))
                # convierte concatenaciones en plantillas legibles
                parts = re.split(r'\s*\+\s*', expr)
                txt = ''
                for p in parts:
                    p = p.strip()
                    if p.startswith('"') and p.endswith('"'):
                        txt += p[1:-1]
                    elif p:
                        txt += '{' + re.sub(r'\W+', '', p.split('.')[-1].replace('get', '', 1))[:30] + '}'
                res.append(txt)
            return res
        errors = lits(r'ApiResponse\.error\(((?:"[^"]*"|[^;])*?)\)\s*;') + \
                 lits(r'new IllegalArgumentException\(((?:"[^"]*"|[^;])*?)\)\s*\)?;')
        success = lits(r'ApiResponse\.success\([^;]*?,\s*((?:"[^"]*"\s*\+?\s*[\w().]*\s*\+?\s*)+)\)\s*;') + \
                  lits(r'ApiResponse\.success\(("(?:[^"\\]|\\.)*")\)\s*;')
        methods.setdefault(mname, {'errors': [], 'success': []})
        for e in errors:
            if e not in methods[mname]['errors']:
                methods[mname]['errors'].append(e)
        for s_ in success:
            if s_ not in methods[mname]['success']:
                methods[mname]['success'].append(s_)
    svc[name] = methods

json.dump({'dtos': dtos, 'services': svc}, open(sys.argv[2], 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print(len(dtos), 'DTOs;', sum(len(v) for v in svc.values()), 'métodos de servicio')
