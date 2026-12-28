from pathlib import Path

root = Path(__file__).resolve().parent / "res" / "drawable"
poses = ["idle", "look", "happy", "sleep", "eat", "hungry"]


def eyes(pose: str, look_dx: int, ink: str) -> str:
    if pose in ("happy", "sleep"):
        return (
            f'        <path android:fillColor="{ink}" '
            f'android:pathData="M{36 + look_dx},50c2,-3 8,-3 10,0c-2,2 -8,2 -10,0z'
            f'M{54 + look_dx},50c2,-3 8,-3 10,0c-2,2 -8,2 -10,0z" />\n'
        )
    if pose == "hungry":
        return (
            f'        <path android:fillColor="{ink}" '
            f'android:pathData="M{40 + look_dx},48a3.2,4 0 1,0 0.1,0z'
            f'M{58 + look_dx},48a3.2,4 0 1,0 0.1,0z" />\n'
            f'        <path android:fillColor="#FFFFFF" '
            f'android:pathData="M{41.6 + look_dx},47a1.2,1.2 0 1,0 0.1,0z'
            f'M{59.6 + look_dx},47a1.2,1.2 0 1,0 0.1,0z" />\n'
        )
    return (
        f'        <path android:fillColor="{ink}" '
        f'android:pathData="M{40 + look_dx},46a4,5 0 1,0 0.1,0z'
        f'M{58 + look_dx},46a4,5 0 1,0 0.1,0z" />\n'
        f'        <path android:fillColor="#FFFFFF" '
        f'android:pathData="M{42 + look_dx},45a1.4,1.4 0 1,0 0.1,0z'
        f'M{60 + look_dx},45a1.4,1.4 0 1,0 0.1,0z" />\n'
    )


def mouth(pose: str, ink: str) -> str:
    if pose == "eat":
        return f'        <path android:fillColor="{ink}" android:pathData="M42,64c4,8 16,8 20,0 -4,3 -16,3 -20,0z" />\n'
    if pose == "happy":
        return f'        <path android:fillColor="{ink}" android:pathData="M43,63c4,5 14,5 18,0 -3,2 -15,2 -18,0z" />\n'
    if pose == "hungry":
        return f'        <path android:fillColor="{ink}" android:pathData="M44,63c2,3 8,3 10,0 -2,1.4 -8,1.4 -10,0z" />\n'
    return f'        <path android:fillColor="{ink}" android:pathData="M46,64h12v3h-12z" />\n'


def pudding(pose: str) -> str:
    look_dx = 3 if pose == "look" else 0
    opacity = "0.74" if pose == "sleep" else "1"
    return f"""    <group android:alpha="{opacity}">
        <path android:fillColor="#E2CFA3" android:pathData="M28,78h40c2,0 4,2 4,4s-2,4 -4,4H28c-2,0 -4,-2 -4,-4s2,-4 4,-4z" />
        <path android:fillColor="#F4E7C8" android:pathData="M48,28c18,0 30,12 30,28 0,16 -12,28 -30,28S18,72 18,56c0,-16 12,-28 30,-28z" />
        <path android:fillColor="#C9846A" android:pathData="M30,36c8,-10 28,-10 36,0 2,6 -4,10 -18,10s-20,-4 -18,-10z" />
        <path android:fillColor="#C9846A" android:pathData="M60,40c2,8 -2,14 -6,16 6,-1 10,-8 8,-16z" />
{eyes(pose, look_dx, "#3A2A24")}        <path android:fillColor="#F0B7A4" android:pathData="M30,58a6,3.5 0 1,0 0.1,0zM66,58a6,3.5 0 1,0 0.1,0z" />
{mouth(pose, "#3A2A24")}    </group>
"""


def biscuit(pose: str) -> str:
    look_dx = 3 if pose == "look" else 0
    opacity = "0.74" if pose == "sleep" else "1"
    return f"""    <group android:alpha="{opacity}">
        <path android:fillColor="#8C4E2A" android:pathData="M22,30c-2,10 2,24 10,28 2,-8 0,-20 -4,-28 -2,-2 -4,-2 -6,0zM74,30c2,10 -2,24 -10,28 -2,-8 0,-20 4,-28 2,-2 4,-2 6,0z" />
        <path android:fillColor="#D9A066" android:pathData="M48,26c16,0 28,12 28,28 0,16 -12,28 -28,28S20,70 20,54c0,-16 12,-28 28,-28z" />
        <path android:fillColor="#F3D7B0" android:pathData="M48,52c8,0 14,5 14,10s-6,10 -14,10 -14,-5 -14,-10 6,-10 14,-10z" />
        <path android:fillColor="#3B2416" android:pathData="M46,58a3,2.4 0 1,0 0.1,0z" />
{eyes(pose, look_dx, "#3B2416")}        <path android:fillColor="#E7B089" android:pathData="M28,56a5,3 0 1,0 0.1,0zM68,56a5,3 0 1,0 0.1,0z" />
{mouth(pose, "#3B2416")}        <path android:fillColor="#B57945" android:pathData="M70,70c8,2 12,-4 10,-10 -6,2 -8,6 -10,10z" />
    </group>
"""


def momo(pose: str) -> str:
    look_dx = 3 if pose == "look" else 0
    opacity = "0.74" if pose == "sleep" else "1"
    return f"""    <group android:alpha="{opacity}">
        <path android:fillColor="#C9B09A" android:pathData="M26,34 L34,12 L44,32 Z M70,34 L62,12 L52,32 Z" />
        <path android:fillColor="#E7A8B0" android:pathData="M32,30 L36,18 L42,30 Z M64,30 L60,18 L54,30 Z" />
        <path android:fillColor="#E8D5C4" android:pathData="M48,28c16,0 28,12 28,27 0,16 -12,27 -28,27S20,71 20,55c0,-15 12,-27 28,-27z" />
{eyes(pose, look_dx, "#2F2420")}        <path android:fillColor="#E7A8B0" android:pathData="M28,56a5,3 0 1,0 0.1,0zM68,56a5,3 0 1,0 0.1,0z" />
        <path android:fillColor="#2F2420" android:pathData="M18,54h12v1.6H18zM66,54h12v1.6H66zM20,60h10v1.6H20zM66,60h10v1.6H66z" />
{mouth(pose, "#2F2420")}        <path android:fillColor="#7A5A4A" android:pathData="M70,72c10,4 14,-6 8,-12 -4,4 -6,8 -8,12z" />
    </group>
"""


def byte(pose: str) -> str:
    look_dx = 3 if pose == "look" else 0
    opacity = "0.74" if pose == "sleep" else "1"
    return f"""    <group android:alpha="{opacity}">
        <path android:fillColor="#4F7C72" android:pathData="M46,10a4,4 0 1,0 0.1,0z" />
        <path android:fillColor="#8FA58A" android:pathData="M47,16h4v10h-4z" />
        <path android:fillColor="#C5D4C0" android:pathData="M28,28h40c6,0 10,4 10,10v32c0,6 -4,10 -10,10H28c-6,0 -10,-4 -10,-10V38c0,-6 4,-10 10,-10z" />
        <path android:fillColor="#E7F0E4" android:pathData="M30,40h36c3,0 5,2 5,5v16c0,3 -2,5 -5,5H30c-3,0 -5,-2 -5,-5V45c0,-3 2,-5 5,-5z" />
{eyes(pose, look_dx, "#1E2A24")}        <path android:fillColor="#A9C7D6" android:pathData="M28,60a5,3 0 1,0 0.1,0zM68,60a5,3 0 1,0 0.1,0z" />
{mouth(pose, "#1E2A24")}        <path android:fillColor="#8FA58A" android:pathData="M26,82h16v5H26zM54,82h16v5H54z" />
    </group>
"""


draw = {
    "pudding": pudding,
    "biscuit": biscuit,
    "momo": momo,
    "byte": byte,
}

for kind, maker in draw.items():
    for pose in poses:
        xml = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="96dp"
    android:height="96dp"
    android:viewportWidth="96"
    android:viewportHeight="96">
{maker(pose)}</vector>
"""
        (root / f"{kind}_{pose}.xml").write_text(xml, encoding="utf-8")

print(f"wrote {len(draw) * len(poses)} drawables")
