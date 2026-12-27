import json
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ANDROID = "http://schemas.android.com/apk/res/android"
TOOLS = "http://schemas.android.com/tools"


class PruebaIconoReview(unittest.TestCase):
    def test_dos_alias_solo_clasico_habilitado_por_defecto_y_launcher_review(self):
        root = ET.parse(ROOT / "src/review/AndroidManifest.xml").getroot()
        app = root.find("application")
        aliases = [n for n in app.findall("activity-alias") if n.get("{" + ANDROID + "}name", "").endswith(("InicioClasico", "InicioCiruela"))]
        self.assertEqual(len(aliases), 2)
        estado = {n.get("{" + ANDROID + "}name").split(".")[-1]: n.get("{" + ANDROID + "}enabled") for n in aliases}
        self.assertEqual(estado, {"InicioClasico": "true", "InicioCiruela": "false"})
        filtros = [n for n in app.findall("activity") if n.get("{" + ANDROID + "}name") == "co.registro.movimientos.Inicio"]
        self.assertEqual(len(filtros), 1)
        remove = filtros[0].find("intent-filter")
        self.assertEqual(remove.get("{" + TOOLS + "}node"), "remove")
        self.assertEqual(remove.find("action").get("{" + ANDROID + "}name"), "android.intent.action.MAIN")
        self.assertEqual(remove.find("category").get("{" + ANDROID + "}name"), "android.intent.category.LAUNCHER")

    def test_asset_azul_y_alias_heredado(self):
        res = ROOT / "src/main/res"
        ns = "{" + ANDROID + "}"
        icon = ET.parse(res / "mipmap-anydpi-v26/ic_launcher_azul.xml").getroot()
        self.assertEqual(icon.tag, "adaptive-icon")
        self.assertEqual(icon.find("foreground").get(ns + "drawable"), "@drawable/ic_launcher_azul_frente")
        self.assertTrue((res / "drawable-xxxhdpi/ic_launcher_azul_arte.webp").is_file())
        self.assertFalse((res / "mipmap-anydpi-v26/ic_launcher_ciruela.xml").exists())
        aliases = ET.parse(ROOT / "src/review/AndroidManifest.xml").findall("./application/activity-alias")
        alt = next(a for a in aliases if a.get(ns + "name").endswith("InicioCiruela"))
        self.assertEqual(alt.get(ns + "icon"), "@mipmap/ic_launcher_azul")
        self.assertEqual(alt.get(ns + "roundIcon"), "@mipmap/ic_launcher_azul")
        java = (ROOT / "src/main/java/co/registro/movimientos/IconoLanzador.java").read_text()
        self.assertIn('CIRUELA = "ciruela"', java)
        for name in ("SelectorIconoLanzador", "ConfiguracionReview", "Inicio"):
            src = (ROOT / f"src/main/java/co/registro/movimientos/{name}.java").read_text()
            self.assertIn("Moneda Azul", src)
            self.assertNotIn("Moneda Ciruela", src)

    def test_cambio_icono_es_review_y_preserva_default(self):
        java = (ROOT / "src/main/java/co/registro/movimientos/IconoLanzador.java").read_text()
        cfg = (ROOT / "src/main/java/co/registro/movimientos/ConfiguracionReview.java").read_text()
        inicio = (ROOT / "src/main/java/co/registro/movimientos/Inicio.java").read_text()
        self.assertIn('"clasico"', java)
        self.assertIn('getString(CLAVE, CLASICO)', java)
        self.assertIn('IconoLanzador.CLASICO : IconoLanzador.seleccionado(app)', cfg)
        self.assertIn('SelectorIconoLanzador.mostrar(this, cristal)', inicio)
        self.assertIn('if (esReview()) IconoLanzador.reparar(this)', inicio)
        self.assertIn('Inicio.class.getPackage().getName()', java)
        self.assertNotIn('context.getPackageName() + (CIRUELA.equals(opcion)', java)

    def test_version_review_actualizada_sin_tocar_estable(self):
        gradle = (ROOT / "build.gradle").read_text()
        json_review = json.loads((ROOT / "distribucion/review.json").read_text())
        self.assertIn("versionCode 36\n            versionName '1.7.10'", gradle)
        self.assertIn('versionCode = pruebasIndependientes ? 83 : 54', gradle)
        self.assertIn('versionName = pruebasIndependientes ? "1.7.72.5" : "1.7.34"', gradle)
        self.assertIn("manifestPlaceholders = [nombreReview: 'Mi Dinero Review']", gradle)
        self.assertEqual((json_review["codigo"], json_review["version"]), (54, "1.7.34"))
        self.assertEqual(json_review["paquete"], "co.registro.movimientos.prueba")
        self.assertIn("estable {\n            assets.setSrcDirs(['src/review/assets', 'src/review/modelos'])", gradle)
        self.assertIn("review {\n            assets.setSrcDirs(['src/review/assets'])\n            assets.exclude 'voz/**'\n            assets.include 'ocr/**'", gradle)
