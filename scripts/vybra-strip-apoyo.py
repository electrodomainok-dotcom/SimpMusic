#!/usr/bin/env python3
"""Quita la pantalla Apoyame (solo Vybra Music) antes de compilar Vybra Go."""
import pathlib, re
root = pathlib.Path(__file__).resolve().parent.parent
files = [
 "composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/ui/navigation/graph/HomeScreenGraph.kt",
 "composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/ui/screen/home/SettingScreen.kt",
 "composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/ui/screen/other/CreditScreen.kt",
]
for rel in files:
    p = root/rel; s = p.read_text()
    s = re.sub(r"[^\n]*// VYBRA-APOYO-INICIO.*?// VYBRA-APOYO-FIN[^\n]*\n", "", s, flags=re.S)
    s = "\n".join(l for l in s.split("\n") if "VYBRA-APOYO-LINEA" not in l)
    assert "Apoyo" not in s, rel
    p.write_text(s); print("strip", rel)
for rel in [
 "composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/ui/screen/other/ApoyoScreen.kt",
 "composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/ui/navigation/destination/home/ApoyoDestination.kt",
 "composeApp/src/commonMain/composeResources/drawable/mathibostero.jpg",
]:
    (root/rel).unlink(missing_ok=True); print("rm", rel)
# Recursos Compose ya generados en el build de Music: sin esto la foto
# de Mathias queda cacheada en la APK de Go aunque se borre la fuente.
for gen in root.glob("**/build/**/mathibostero.jpg"):
    gen.unlink(); print("rm generado", gen.relative_to(root))
