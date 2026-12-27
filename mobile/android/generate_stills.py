from pathlib import Path

root = Path(__file__).resolve().parent / "res" / "drawable"
kinds = {
    "pudding": dict(body="#F4E7C8", shade="#E2CFA3", blush="#F0B7A4", ink="#3A2A24", accent="#C9846A", ears=False, byte=False),
    "biscuit": dict(body="#D9A066", shade="#B57945", blush="#E7B089", ink="#3B2416", accent="#8C4E2A", ears=True, byte=False),
    "momo": dict(body="#E8D5C4", shade="#C9B09A", blush="#E7A8B0", ink="#2F2420", accent="#7A5A4A", ears=True, byte=False),
    "byte": dict(body="#C5D4C0", shade="#8FA58A", blush="#A9C7D6", ink="#1E2A24", accent="#4F7C72", ears=False, byte=True),
}
poses = ["idle", "look", "happy", "sleep", "eat"]

for kind, p in kinds.items():
    for pose in poses:
        look_dx = 3 if pose == "look" else 0
        eye_ry = 1.0 if pose in ("happy", "sleep") else 3.0
        mouth_w = 10 if pose == "eat" else 6
        opacity = "0.72" if pose == "sleep" else "1"
        ears = ""
        if p["ears"]:
            ear_color = p["accent"] if kind == "biscuit" else p["shade"]
            ears = (
                f'        <path android:fillColor="{ear_color}" '
                'android:pathData="M28,28c0-8 6-12 8-8 2 6-2 10-8 8zM64,20c2-4 8,0 8,8-6,2-10-2-8-8z" />\n'
            )
        if p["byte"]:
            ears = (
                f'        <path android:fillColor="{p["accent"]}" '
                'android:pathData="M34,22a3,3 0 1,0 0.1,0zM68,22a3,3 0 1,0 0.1,0z" />\n'
            )
        body_path = (
            "M36,32h36c6,0 10,4 10,10v28c0,6-4,10-10,10H36c-6,0-10-4-10-10V42c0-6 4-10 10-10z"
            if p["byte"]
            else "M54,30c16,0 28,11 28,26 0,15-12,26-28,26S26,71 26,56c0-15 12-26 28-26z"
        )
        xml = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="72dp"
    android:height="72dp"
    android:viewportWidth="96"
    android:viewportHeight="96">
    <group android:alpha="{opacity}">
{ears}        <path android:fillColor="{p["body"]}" android:pathData="{body_path}" />
        <path android:fillColor="{p["ink"]}" android:pathData="M{38 + look_dx},48a3,{eye_ry} 0 1,0 0.1,0zM{56 + look_dx},48a3,{eye_ry} 0 1,0 0.1,0z" />
        <path android:fillColor="{p["blush"]}" android:pathData="M32,58a5,3 0 1,0 0.1,0zM62,58a5,3 0 1,0 0.1,0z" />
        <path android:fillColor="{p["ink"]}" android:pathData="M{48 - mouth_w / 2:.0f},66h{mouth_w}v3h-{mouth_w}z" />
    </group>
</vector>
"""
        (root / f"{kind}_{pose}.xml").write_text(xml, encoding="utf-8")

print(f"wrote {len(kinds) * len(poses)} drawables")
