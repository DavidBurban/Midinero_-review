import pathlib,re,unittest
R=pathlib.Path(__file__).resolve().parents[2]/'src/main/java/co/registro/movimientos'
INICIO=(R/'Inicio.java').read_text()
CRISTAL=(R/'EstiloCristal.java').read_text()
class Teclado(unittest.TestCase):
    def test_inicio_compartido_por_cinco_temas(self):
        home=INICIO.split('private void crearPortada()',1)[1].split('private void presentarLienzo(',1)[0]
        self.assertIn('navegacionPortada(Pagina.INICIO), esReview()',home)
        self.assertIn('!cristal.moderna',home)
        self.assertIn('editor.requestRectangleOnScreen(',home)
        self.assertIn('!editor.hasFocus()',home)
        self.assertIn('alto >= antesB - antesT',home)
    def test_asistente_y_otros_modales(self):
        chat=INICIO.split('private void chatAsistente()',1)[1].split('private void agregarTurno',1)[0]
        self.assertIn('presentarLienzo(cristal.pagina(marco, esReview()))',chat)
        self.assertIn('Pagina.INICIO || paginaActual == Pagina.ASISTENTE',INICIO)
        self.assertRegex(INICIO, r'SOFT_INPUT_ADJUST_RESIZE\s*:\s*modoTecladoInicial')
    def test_insets_sin_doble_relleno_y_android_10(self):
        self.assertIn('return pagina(contenido, false);',CRISTAL)
        self.assertIn('if (Build.VERSION.SDK_INT >= 30)',CRISTAL)
        self.assertIn('insets.getInsets(WindowInsets.Type.ime())',CRISTAL)
        self.assertIn('bordes = android.graphics.Insets.max(bordes, teclado)',CRISTAL)
        self.assertIn('insets.getSystemWindowInsetBottom()',CRISTAL)
