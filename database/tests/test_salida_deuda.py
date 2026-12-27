import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/co/registro/movimientos"

class SimuladorSalidaDeuda(unittest.TestCase):
    def test_menues_vinculan_la_simulacion_local_sin_registro(self):
        credito=(JAVA/"TandaCredito.java").read_text()
        reporte=(JAVA/"Inicio.java").read_text()
        self.assertIn("TandaCredito.disponible(this)",reporte)
        self.assertIn('"Cuándo salgo de esta deuda"',credito)
        self.assertIn("else if(i==4) salidaDeuda();",credito)
        gui=credito.split("private void salidaDeuda()",1)[1].split("private static final class OpcionMovimiento",1)[0]
        for no in ('Registro.', 'ContentValues', 'rawQuery', 'insertOrThrow', 'Intent', 'https://', 'db()'):
            self.assertNotIn(no,gui)
        self.assertIn("SalidaDeuda.calcular(s,q,r,inicio,0,0,0)",gui)
        self.assertIn("SalidaDeuda.calcular(s,q,r,inicio,recurrente,unico,numero)",gui)
        self.assertIn("No incluyas seguros",gui)
        self.assertIn("Estimación, no paz y salvo",gui)

    def test_dos_ediciones_no_cambian_y_esta_es_solo_independiente(self):
        gradle=(ROOT/"build.gradle").read_text()
        self.assertIn('versionCode = pruebasIndependientes ? 87 : 54',gradle)
        self.assertIn('versionName = pruebasIndependientes ? "1.7.74.5" : "1.7.34"',gradle)
        self.assertIn("versionName '1.7.10'",gradle)
        self.assertIn("versionCode 36",gradle)
        self.assertIn("minSdk 29",gradle)
        self.assertIn("'.prueba.independiente' : '.prueba'",gradle)


    def test_recursos_de_review_respetan_permisos_concedidos(self):
        actividad=(JAVA/"Inicio.java").read_text()
        rama=actividad.split("else if (requestCode == REQ_CARPETA_RESPALDO)",1)[1].split("else if (requestCode",1)[0]
        self.assertIn("data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION",rama)
        self.assertIn("(permisos & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == 0",rama)
        self.assertIn("takePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)",rama)
        self.assertIn("Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION",rama)
        self.assertNotIn("takePersistableUriPermission(uri, permisos)",rama)
        voz=(ROOT/"src/review/java/co/registro/movimientos/VozEmpaquetada.java").read_text()
        self.assertLess(voz.index("checkSelfPermission(Manifest.permission.RECORD_AUDIO)"),voz.index("new AudioRecord("))
