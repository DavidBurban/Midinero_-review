from pathlib import Path
import unittest
import re
import zipfile
R=Path(__file__).resolve().parents[2]
P=R/'src/main/java/co/registro/movimientos'
def texto(n): return (P/n).read_text()
class Privacidad(unittest.TestCase):
    def test_ocho_pasos_y_lectura_separada(self):
        c=texto('ConfiguracionReview.java')
        self.assertIn('de 8',c)
        self.assertIn('Esto no activa permisos opcionales',c)
        self.assertIn('politicaLeida = valor',c)
        self.assertIn('avisos = valor',c)
        self.assertIn('paso == 6 || paso == 7',c)
        self.assertIn('PrivacidadReview.REVISION_POLITICA',c)
    def test_consentimiento_previo_y_revocacion(self):
        a=texto('Avisos.java'); c=texto('ConsentimientoAvisos.java')
        self.assertLess(a.index('if (review && !ConsentimientoAvisos.puedeLeer(this)) return;'),a.index('aviso.getNotification()'))
        self.assertIn('synchronized (ConsentimientoAvisos.class)',a)
        self.assertIn('if (ConsentimientoAvisos.puedeLeer(this)) procesar',a)
        self.assertIn('consentimientoVigente(aceptado, preferencias.getInt("revision_privacidad", 0))',c)
        self.assertIn('concede ? PrivacidadReview.REVISION_AVISOS : 0',c)
        self.assertIn('return concedido(contexto) && permitidoPorAndroid(contexto)',c)
        self.assertNotIn('No se pudo registrar el aviso", error',a)
    def test_privacidad_distingue_motores_y_respaldo(self):
        p=texto('PrivacidadReview.java')
        for s in ['alphacephei.com','dirección IP','proveedor del sistema puede recibir audio','El CSV no tiene ese cifrado','mientras Mi Dinero no está abierta','registros se guardan en el teléfono']:
            self.assertIn(s,p)
        i=texto('Inicio.java')
        for s in ['Privacidad y tratamiento de datos','PrivacidadReview.VOZ_ANDROID','R.raw.licencias_voz','No se activó ningún permiso']:
            self.assertIn(s,i)
        a=texto('Actualizaciones.java')
        self.assertIn('return review && conectada && (!independiente || manual)',a)
        self.assertIn('return conectada && !independiente',a)
    def test_modelo_local_y_licencia(self):
        v=(R/'src/review/java/co/registro/movimientos/VozEmpaquetada.java').read_text()
        self.assertIn('texto.acceptWaveForm(datos, leidos)',v)
        self.assertNotRegex(v,r'HttpURLConnection|https?://|Socket')
        l=(R/'src/main/res/raw/licencias_voz.txt').read_text()
        self.assertIn('Copyright 2022-2050 AC Technologies LLC',l)
        self.assertIn('Apache License',l)
        self.assertIn('JNA 5.13.0',l)
        self.assertIn('vosk-model-small-es-0.42',l)
    def test_sin_cambios_esquema_y_variantes(self):
        g=(R/'build.gradle').read_text()
        self.assertIn('versionCode = pruebasIndependientes ? 88 : 54',g)
        self.assertIn('versionName \'1.7.10\'',g)
        self.assertIn('minSdk 29',g)
        self.assertIn('applicationIdSuffix = pruebasIndependientes ? \' .prueba.independiente\''.replace("' .","'."),g)
if __name__=='__main__': unittest.main()
