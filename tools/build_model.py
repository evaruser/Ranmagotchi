# Construye shampoo.glb (con accesorios de evolucion, esqueleto y animaciones) y renders PNG
# a partir del FBX + carpeta textures.
# Uso: blender -b --factory-startup --python build_model.py -- ShampooCat.fbx textures/ salida.glb carpeta_png/
import bpy, sys, os, math, mathutils, json
args = sys.argv[sys.argv.index("--")+1:]
fbx, texdir, out_glb, out_png_dir = args
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.fbx(filepath=fbx)
bpy.data.objects.remove(bpy.data.objects["environement"], do_unlink=True)

def img(name):
    p = os.path.join(texdir, name)
    i = bpy.data.images.load(p, check_existing=True)
    i.pack()
    return i

def make_mat(mat, color=None, image=None, alpha_from_image=False, cull=False):
    """Material 'unlit': Background shader (exportado como KHR_materials_unlit)."""
    mat.use_nodes = True
    nt = mat.node_tree; nt.nodes.clear()
    out = nt.nodes.new('ShaderNodeOutputMaterial')
    bg = nt.nodes.new('ShaderNodeBackground')
    bg.name = "UNLIT"
    if image:
        tex = nt.nodes.new('ShaderNodeTexImage'); tex.image = image
        tex.interpolation = 'Closest'
        nt.links.new(tex.outputs['Color'], bg.inputs['Color'])
    else:
        bg.inputs['Color'].default_value = color
    if alpha_from_image:
        # mezcla con transparente para que el exportador detecte alpha
        tr = nt.nodes.new('ShaderNodeBsdfTransparent')
        mix = nt.nodes.new('ShaderNodeMixShader')
        nt.links.new(tex.outputs['Alpha'], mix.inputs['Fac'])
        nt.links.new(tr.outputs[0], mix.inputs[1])
        nt.links.new(bg.outputs[0], mix.inputs[2])
        nt.links.new(mix.outputs[0], out.inputs['Surface'])
        mat.surface_render_method = 'BLENDED'
    else:
        nt.links.new(bg.outputs[0], out.inputs['Surface'])
    mat.use_backface_culling = cull
    return mat

body_img = img("ShampooCat.png")
eyes_img = img("Eyes.png")
M = bpy.data.materials
make_mat(M["ShampooBase"], image=body_img, cull=True)
make_mat(M["Outline"], color=(0.08, 0.04, 0.05, 1), cull=True)
make_mat(M["ShampooEyes"], image=eyes_img, alpha_from_image=True)

def new_mat(name, rgba):
    m = bpy.data.materials.new(name); make_mat(m, color=rgba, cull=True); return m
gold = new_mat("AccGold", (0.95, 0.72, 0.15, 1))
red = new_mat("AccRed", (0.80, 0.10, 0.12, 1))
wood = new_mat("AccWood", (0.45, 0.25, 0.10, 1))
white = new_mat("AccWhite", (0.97, 0.97, 0.95, 1))
bowl_red = new_mat("AccBowl", (0.70, 0.08, 0.10, 1))
noodle = new_mat("AccNoodle", (0.98, 0.86, 0.55, 1))

def add_outline(o, th=0.035):
    o.data.materials.append(M["Outline"])
    mod = o.modifiers.new("ol", 'SOLIDIFY')
    mod.thickness = th; mod.offset = 1; mod.use_flip_normals = True
    mod.material_offset = len(o.data.materials) - 1
    mod.use_rim = False
    bpy.context.view_layer.objects.active = o
    bpy.ops.object.modifier_apply(modifier=mod.name)

def finish(o, mat, name, parent, outline=True):
    o.name = name; o.data.materials.clear(); o.data.materials.append(mat)
    bpy.ops.object.shade_smooth()
    if outline: add_outline(o)
    return o

def join(objs, name):
    bpy.ops.object.select_all(action='DESELECT')
    for o in objs: o.select_set(True)
    bpy.context.view_layer.objects.active = objs[0]
    bpy.ops.object.join(); objs[0].name = name
    return objs[0]

# --- busca la altura del lomo con raycast ---
dg = bpy.context.evaluated_depsgraph_get()
body = bpy.data.objects["CatBody"]
def surface_z(x, y):
    hit, loc, *_ = bpy.context.scene.ray_cast(dg, mathutils.Vector((x, y, 10)), mathutils.Vector((0, 0, -1)))
    return loc.z if hit else None
back_z = surface_z(-0.45, -0.6); print("BACK_Z", back_z)
head_top = surface_z(0.13, 1.3); print("HEAD_Z", head_top)

# --- Guerrera Amazona: dos bonbori cruzados en la espalda ---
warrior = []
for side in (-1, 1):
    bpy.ops.mesh.primitive_cylinder_add(vertices=12, radius=0.07, depth=2.0)
    h = finish(bpy.context.object, wood, f"tmp_h{side}", None)
    bpy.ops.mesh.primitive_uv_sphere_add(segments=20, ring_count=12, radius=0.38, location=(0, 0, 1.05))
    s = finish(bpy.context.object, gold, f"tmp_s{side}", None)
    bpy.ops.mesh.primitive_torus_add(major_radius=0.36, minor_radius=0.06, location=(0, 0, 1.05))
    t = finish(bpy.context.object, red, f"tmp_t{side}", None)
    g = join([h, s, t], f"Acc_Warrior_Bonbori{side}")
    g.location = (-0.45, -0.6, (back_z or 0.5) + 0.35)
    g.rotation_euler = (math.radians(-25), math.radians(35 * side), 0)
    warrior.append(g)

# --- Gata del Neko-Hanten: gorro de chef + tazon de ramen ---
hz = head_top or 2.2
bpy.ops.mesh.primitive_cylinder_add(vertices=24, radius=0.42, depth=0.55, location=(0.13, 1.25, hz + 0.2))
c1 = finish(bpy.context.object, white, "tmp_hat1", None)
bpy.ops.mesh.primitive_uv_sphere_add(segments=24, ring_count=12, radius=0.55, location=(0.13, 1.25, hz + 0.62))
c2 = bpy.context.object; c2.scale = (1, 1, 0.6); bpy.ops.object.transform_apply(scale=True)
c2 = finish(c2, white, "tmp_hat2", None)
bpy.ops.mesh.primitive_cylinder_add(vertices=24, radius=0.44, depth=0.12, location=(0.13, 1.25, hz - 0.02))
c3 = finish(bpy.context.object, red, "tmp_hat3", None)
hat = join([c1, c2, c3], "Acc_Chef_Hat")
hat.rotation_euler = (math.radians(-12), math.radians(8), 0)


# --- Renders PNG (fondo transparente) ---
sc = bpy.context.scene
sc.render.engine = 'BLENDER_EEVEE'
sc.render.film_transparent = True
sc.view_settings.view_transform = 'Standard'
sc.render.resolution_x = sc.render.resolution_y = 512
sc.world = bpy.data.worlds.new("w"); sc.world.color = (0, 0, 0)
cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam")); sc.collection.objects.link(cam); sc.camera = cam
cam.data.lens = 70
def frame():
    pts = [o.matrix_world @ mathutils.Vector(c) for o in bpy.data.objects if o.type == 'MESH' and not o.hide_render for c in o.bound_box]
    mn = mathutils.Vector([min(p[k] for p in pts) for k in range(3)]); mx = mathutils.Vector([max(p[k] for p in pts) for k in range(3)])
    ctr = (mn + mx) / 2; size = (mx - mn).length
    cam.rotation_euler = (math.radians(78), 0, math.radians(150))
    bpy.context.view_layer.update()
    d = cam.rotation_euler.to_matrix() @ mathutils.Vector((0, 0, 1))
    cam.location = ctr + d * size * 1.75
def show(prefix_on):
    for o in bpy.data.objects:
        if o.name.startswith("Acc_"):
            o.hide_render = not any(o.name.startswith(p) for p in prefix_on)
for name, on in [("shampoo_base", []), ("shampoo_warrior", ["Acc_Warrior"]), ("shampoo_chef", ["Acc_Chef"])]:
    show(on); frame()
    sc.render.filepath = os.path.join(out_png_dir, name + ".png")
    bpy.ops.render.render(write_still=True)
for o in bpy.data.objects: o.hide_render = False

# =====================================================================================
# --- Rig sencillo: esqueleto, pesos y animaciones (Reposo, Caminar, Parpadear, Mirar) ---
# =====================================================================================
V = mathutils.Vector

def clamp01(x):
    return max(0.0, min(1.0, x))

def suave(x, a, b):
    """0 en a, 1 en b (curva suave)."""
    t = clamp01((x - a) / (b - a))
    return t * t * (3 - 2 * t)

# 1) Todas las mallas en coordenadas de mundo, sin padres (requisito para skinning en glTF)
mallas = [o for o in bpy.data.objects if o.type == 'MESH']
for o in mallas:
    mw = o.matrix_world.copy()
    o.parent = None
    o.matrix_world = mw
bpy.ops.object.select_all(action='DESELECT')
for o in mallas: o.select_set(True)
bpy.context.view_layer.objects.active = mallas[0]
bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)

body = bpy.data.objects["CatBody"]
vs = [v.co.copy() for v in body.data.vertices]

# 2) Medidas del cuerpo a partir de la geometría
bajos = [v for v in vs if v.z < -1.2]
del_ = [v for v in bajos if v.y > 0]
tra = [v for v in bajos if v.y <= 0]
def separar(lista):
    xs = sorted(v.x for v in lista); med = xs[len(xs) // 2]
    a = [v for v in lista if v.x <= med]; b = [v for v in lista if v.x > med]
    c = lambda L: sum(L, V()) / len(L)
    return c(a), c(b)   # (x menor, x mayor)
fd_r, fd_l = separar(del_)   # del modelo: x mayor = izquierda del personaje
ft_r, ft_l = separar(tra)
piso = min(v.z for v in vs)
print("PATAS", fd_l, fd_r, ft_l, ft_r, "piso", piso)

cola_vs = [v for v in vs if v.y < -1.75 and v.z > -0.4]
puntos_cola = []
for z0 in (0.0, 0.5, 1.0, 1.5, 2.0):
    capa = [v for v in cola_vs if abs(v.z - z0) < 0.25]
    if len(capa) > 20: puntos_cola.append(sum(capa, V()) / len(capa))
base_cola = V((puntos_cola[0].x + 0.1, -1.6, puntos_cola[0].z))
cadena_cola = [base_cola] + puntos_cola
print("COLA", [tuple(round(c, 2) for c in p) for p in cadena_cola])

ojo_l = sum((V(c) for c in bpy.data.objects["L.Eye"].bound_box), V()) / 8
ojo_r = sum((V(c) for c in bpy.data.objects["R.Eye"].bound_box), V()) / 8

cadera_c = (ft_l + ft_r) / 2; cadera_c.z = 0.25
pecho_c = (fd_l + fd_r) / 2; pecho_c.z = 0.25

# 3) Esqueleto
arm_data = bpy.data.armatures.new("RigShampoo")
arm = bpy.data.objects.new("RigShampoo", arm_data)
bpy.context.scene.collection.objects.link(arm)
bpy.context.view_layer.objects.active = arm
bpy.ops.object.mode_set(mode='EDIT')
eb = arm_data.edit_bones
def hueso(nombre, cabeza, cola, padre=None):
    b = eb.new(nombre); b.head = cabeza; b.tail = cola; b.roll = 0
    if padre: b.parent = eb[padre]
    return b
medio = (cadera_c + pecho_c) / 2
hueso("cadera", cadera_c, medio)
hueso("pecho", medio, pecho_c, "cadera")
hueso("cabeza", pecho_c + V((0, 0.05, 0.3)), pecho_c + V((0.05, 0.45, 1.3)), "pecho")
for nombre, pie, padre in [("pata_del.L", fd_l, "pecho"), ("pata_del.R", fd_r, "pecho"),
                           ("pata_tra.L", ft_l, "cadera"), ("pata_tra.R", ft_r, "cadera")]:
    hueso(nombre, V((pie.x, pie.y, -0.35)), V((pie.x, pie.y, piso)), padre)
padre = "cadera"
for i in range(len(cadena_cola) - 1):
    hueso("cola.%d" % i, cadena_cola[i], cadena_cola[i + 1], padre); padre = "cola.%d" % i
for lado, c in (("L", ojo_l), ("R", ojo_r)):
    hueso("ojo_mira." + lado, c, c + V((0, 0, 0.15)), "cabeza")
    hueso("ojo_parpado." + lado, c, c + V((0, 0, 0.15)), "ojo_mira." + lado)
    hueso("ojo_blanco." + lado, c, c + V((0, 0, 0.15)), "cabeza")
bpy.ops.object.mode_set(mode='OBJECT')

# 4) Pesos
def dist_segmento(p, a, b):
    ab = b - a; t = clamp01((p - a).dot(ab) / ab.length_squared)
    return (p - (a + ab * t)).length

patas = {"pata_del.L": fd_l, "pata_del.R": fd_r, "pata_tra.L": ft_l, "pata_tra.R": ft_r}
segs_cola = [("cola.%d" % i, cadena_cola[i], cadena_cola[i + 1]) for i in range(len(cadena_cola) - 1)]

# Islas conectadas bajo la panza: cada pata (y su contorno) es una isla => sin mezclar patas vecinas
UMBRAL_PATA = -0.55
bajo = set(v.index for v in body.data.vertices if v.co.z < UMBRAL_PATA)
vecinos = {i: [] for i in bajo}
for e in body.data.edges:
    a, b = e.vertices
    if a in bajo and b in bajo:
        vecinos[a].append(b); vecinos[b].append(a)
pata_de = {}
pendientes = set(bajo)
while pendientes:
    ini = pendientes.pop(); isla = [ini]; pila = [ini]
    while pila:
        for n in vecinos[pila.pop()]:
            if n in pendientes:
                pendientes.discard(n); isla.append(n); pila.append(n)
    piso_isla = sorted(isla, key=lambda i: vs[i].z)[:max(1, len(isla) // 5)]
    c = sum((vs[i] for i in piso_isla), V()) / len(piso_isla)
    nombre_p = min(patas, key=lambda n: (V((c.x, c.y)) - V((patas[n].x, patas[n].y))).length)
    for i in isla: pata_de[i] = nombre_p

def pesos_cuerpo(p, idx=None):
    w = {}
    # patas: columna vertical bajo el tronco
    nombre, pie = min(patas.items(), key=lambda kv: (V((p.x, p.y)) - V((kv[1].x, kv[1].y))).length)
    if idx in pata_de:
        nombre = pata_de[idx]; pie = patas[nombre]
    dxy = (V((p.x, p.y)) - V((pie.x, pie.y))).length
    wp = suave(-p.z, 0.35, 0.8) if (dxy < 0.55 or idx in pata_de) else 0.0
    if wp > 0: w[nombre] = wp
    resto = 1 - wp
    # cola
    wc = suave(-p.y, 1.6, 1.85) * suave(p.z, -0.5, -0.2) * resto
    if wc > 0:
        ds = [(dist_segmento(p, a, b), n) for n, a, b in segs_cola]
        ds.sort()
        if len(ds) > 1 and ds[1][0] < ds[0][0] + 0.25:
            k = 0.5 + 0.5 * (ds[1][0] - ds[0][0]) / 0.25
            w[ds[0][1]] = wc * k; w[ds[1][1]] = w.get(ds[1][1], 0) + wc * (1 - k)
        else:
            w[ds[0][1]] = wc
    resto -= wc
    # cabeza
    wh = suave(p.z, 0.2, 0.6) * suave(p.y, 0.75, 1.15) * resto
    if wh > 0: w["cabeza"] = wh
    resto -= wh
    # tronco: cadera -> pecho a lo largo de Y
    k = suave(p.y, cadera_c.y + 0.4, pecho_c.y - 0.3)
    if resto > 0:
        w["pecho"] = w.get("pecho", 0) + resto * k
        w["cadera"] = w.get("cadera", 0) + resto * (1 - k)
    return w

def preparar(o):
    for n in [b.name for b in arm_data.bones]:
        if n not in o.vertex_groups: o.vertex_groups.new(name=n)
    mod = o.modifiers.new("Rig", 'ARMATURE'); mod.object = arm
    o.parent = arm

preparar(body)
# Blanco de los ojos: caras del cuerpo cuyo UV cae en el cuadro blanco de ShampooCat.png
uv = body.data.uv_layers.active.data
blancos = set()
for f in body.data.polygons:
    if all(0.0 <= uv[li].uv.x <= 0.094 and 0.5 <= uv[li].uv.y <= 0.594 for li in f.loop_indices):
        blancos.update(f.vertices)
blancos = {i for i in blancos if min((vs[i] - ojo_l).length, (vs[i] - ojo_r).length) < 0.45}
pos_blancos = [vs[i] for i in blancos]
# el contorno (casco invertido) duplica los vértices: también se incluyen los cercanos
for v in body.data.vertices:
    if v.index not in blancos and min((v.co - ojo_l).length, (v.co - ojo_r).length) < 0.45:
        if any((v.co - q).length < 0.03 for q in pos_blancos):
            blancos.add(v.index)
print("BLANCO_OJOS", len(blancos))
for v in body.data.vertices:
    if v.index in blancos:
        lado = "L" if (v.co - ojo_l).length < (v.co - ojo_r).length else "R"
        body.vertex_groups["ojo_blanco." + lado].add([v.index], 1.0, 'REPLACE')
        continue
    for n, w in pesos_cuerpo(v.co, v.index).items():
        if w > 1e-4: body.vertex_groups[n].add([v.index], w, 'REPLACE')

rigidos = {"Hair": "cabeza", "EarRight": "cabeza", "BellLeft": "pecho", "BellsRight": "pecho",
           "L.Eye": "ojo_parpado.L", "EyeLashL": "ojo_parpado.L", "Shinelefta": "ojo_parpado.L",
           "Shineleftb": "ojo_parpado.L", "UnderEyelineL": "ojo_parpado.L",
           "R.Eye": "ojo_parpado.R", "EyeLashR": "ojo_parpado.R", "Shinerighta": "ojo_parpado.R",
           "Shinerightb": "ojo_parpado.R", "UnderEyeLineR": "ojo_parpado.R",
           "Acc_Chef_Hat": "cabeza", "Acc_Warrior_Bonbori1": "cadera", "Acc_Warrior_Bonbori-1": "cadera"}
for nombre, b in rigidos.items():
    o = bpy.data.objects[nombre]; preparar(o)
    o.vertex_groups[b].add([v.index for v in o.data.vertices], 1.0, 'REPLACE')

# 5) Animaciones (24 fps). Cada acción sólo anima sus propios huesos para poder mezclarlas en la app:
#    base = Reposo o Caminar (tronco, patas, cabeza, cola); encima Parpadear (escala del párpado)
#    y Mirar (posición de los ojos).
sc.render.fps = 24
pb = arm.pose.bones
for b in pb: b.rotation_mode = 'XYZ'
arm.animation_data_create()
TRONCO = ["cadera", "pecho", "cabeza"] + list(patas) + [n for n, _, _ in segs_cola]

def accion(nombre, n_frames, pose, huesos, canal):
    act = bpy.data.actions.new(nombre); act.use_fake_user = True
    arm.animation_data.action = act
    for f in range(0, n_frames + 1):
        t = f / n_frames
        for b in pb:
            b.rotation_euler = (0, 0, 0); b.location = (0, 0, 0); b.scale = (1, 1, 1)
        pose(t)
        for h in huesos:
            pb[h].keyframe_insert(canal, frame=f + 1)
    tr = arm.animation_data.nla_tracks.new(); tr.name = nombre
    tr.strips.new(nombre, 1, act)
    arm.animation_data.action = None

S2 = lambda t, k=1, fase=0.0: math.sin(2 * math.pi * (k * t + fase))

def pose_reposo(t):
    pb["pecho"].rotation_euler.x = 0.03 * S2(t)
    pb["cadera"].rotation_euler.x = -0.01 * S2(t)
    pb["cabeza"].rotation_euler.z = 0.10 * S2(t, 1, 0.25)
    pb["cabeza"].rotation_euler.x = 0.04 * S2(t, 2)
    for n in patas: pb[n].rotation_euler.x = 0.01 * S2(t)
    for i, (n, _, _) in enumerate(segs_cola):
        pb[n].rotation_euler.z = 0.18 * S2(t, 1, -0.12 * i)

def pose_caminar(t):
    A = 0.42
    pb["pata_del.L"].rotation_euler.x = A * S2(t)
    pb["pata_tra.R"].rotation_euler.x = A * S2(t)
    pb["pata_del.R"].rotation_euler.x = -A * S2(t)
    pb["pata_tra.L"].rotation_euler.x = -A * S2(t)
    pb["pecho"].rotation_euler.z = 0.05 * S2(t)
    pb["cadera"].rotation_euler.z = -0.05 * S2(t)
    pb["cabeza"].rotation_euler.x = 0.06 * S2(t, 2)
    for i, (n, _, _) in enumerate(segs_cola):
        pb[n].rotation_euler.z = 0.25 * S2(t, 1, -0.15 * i)

def pose_parpadeo(t):
    # abierto -> cerrado (t 0.35-0.6) -> abierto
    c = suave(t, 0.0, 0.35) * (1 - suave(t, 0.6, 1.0))
    for l in "LR":
        pb["ojo_parpado." + l].scale = (1, 1 - 0.92 * c, 1)
        pb["ojo_blanco." + l].scale = (1, 1 - 0.92 * c, 1)

def pose_mirar(t):
    x = 0.04 * (suave(t, 0.05, 0.2) - 2 * suave(t, 0.45, 0.6) + suave(t, 0.85, 1.0))
    for l in "LR": pb["ojo_mira." + l].location = (x, 0, 0)

accion("Reposo", 48, pose_reposo, TRONCO, "rotation_euler")
accion("Caminar", 24, pose_caminar, TRONCO, "rotation_euler")
accion("Parpadear", 8, pose_parpadeo, ["ojo_parpado.L", "ojo_parpado.R", "ojo_blanco.L", "ojo_blanco.R"], "scale")
accion("Mirar", 72, pose_mirar, ["ojo_mira.L", "ojo_mira.R"], "location")

# Renders de verificación del rig (caminar y parpadeo)
if os.environ.get("RIG_CHECK"):
    for o in bpy.data.objects:
        if o.name.startswith("Acc_"): o.hide_render = True
    for tr in arm.animation_data.nla_tracks: tr.mute = True
    for nombre, f, rot in [("Caminar", 7, 90), ("Caminar", 19, 90), ("Parpadear", 1, 165), ("Parpadear", 3, 165), ("Parpadear", 5, 165), ("Mirar", 15, 165)]:
        for b in pb:
            b.rotation_euler = (0, 0, 0); b.location = (0, 0, 0); b.scale = (1, 1, 1)
        arm.animation_data.action = bpy.data.actions[nombre]
        sc.frame_set(f); frame(); cam.rotation_euler.z = math.radians(rot)
        bpy.context.view_layer.update()
        ctr = sum((V(c) for c in body.bound_box), V()) / 8
        d = cam.rotation_euler.to_matrix() @ V((0, 0, 1))
        cam.location = (ctr + d * 9) if rot == 90 else ((ojo_l + ojo_r) / 2 + d * 4.5)
        sc.render.filepath = os.path.join(out_png_dir, "check_%s_%d.png" % (nombre, f))
        bpy.ops.render.render(write_still=True)
    arm.animation_data.action = None
    for tr in arm.animation_data.nla_tracks: tr.mute = False
    for o in bpy.data.objects: o.hide_render = False

# --- Export GLB ---
bpy.ops.object.select_all(action='DESELECT')
opciones = dict(filepath=out_glb, export_format='GLB', export_apply=False,
                export_materials="EXPORT", export_cameras=False, export_lights=False, export_yup=True,
                export_skins=True, export_animations=True, export_animation_mode='ACTIONS',
                export_force_sampling=True, export_optimize_animation_size=True,
                export_optimize_animation_keep_anim_armature=False)
try:
    bpy.ops.export_scene.gltf(**opciones)
except TypeError as e:
    print("AVISO opciones de exportación:", e)
    opciones.pop("export_optimize_animation_keep_anim_armature", None)
    bpy.ops.export_scene.gltf(**opciones)
print("EXPORTED", out_glb, os.path.getsize(out_glb))
