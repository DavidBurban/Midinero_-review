# Mi Dinero · Contexto técnico para continuar el desarrollo

**Corte revisado** · 13 de diciembre de 2026. **Código de trabajo** · Review 1.6.1, compilación Android 27. El árbol local `/workspace/work/MiDinero` coincide byte a byte con los 72 archivos del ZIP de código 1.6.1. Este informe describe ese árbol. El directorio local se verificó como una copia de trabajo sin metadatos Git. El estado de ramas y publicaciones de GitHub queda fuera de la comprobación.

El informe se divide en dos partes dentro de este archivo. La primera cubre las secciones 1 a 3. La segunda cubre las secciones 4 a 6. Para usar las rutas relativas, copia este archivo a la raíz del proyecto.

## 1. Resumen General y Stack Tecnológico:

| Dato | Review | Estable |
|---|---|---|
| Nombre visible | Mi Dinero Review | Mi Dinero |
| `versionName` / `versionCode` | `1.6.1` / `27` | `1.4` / `16` |
| `applicationId` instalado | `co.registro.movimientos.prueba` | `co.registro.movimientos` |
| `namespace` Java y de recursos | `co.registro.movimientos` | `co.registro.movimientos` |
| Android mínimo / objetivo / compilación | `minSdk 29` (Android 10), `targetSdk 34` (Android 14), `compileSdk 35` (Android 15) | Los mismos valores |
| SQLite | `user_version=8` | `user_version=4` |
| Código compilado | `src/main/` y recursos de `src/review/` | Instantánea `src/estable/congelado/` y recursos de `src/estable/` |

- **Lenguaje y compilación.** Java nativo. `build.gradle` aplica `com.android.application` 8.7.3 y el wrapper fija Gradle 8.9. `settings.gradle` nombra el proyecto `MiDinero` y configura Google, Maven Central y, para resolver plugins, Gradle Plugin Portal. Se recomienda JDK 17 como entorno de Gradle. El módulo de aplicación vive en la raíz. El manifiesto común está en `src/comun/AndroidManifest.xml`. Su conjunto principal declara directorios Java y de recursos vacíos. Las variantes toman explícitamente sus fuentes, sus manifiestos y sus migraciones como assets. La dimensión de variantes se llama `distribucion`.
- **Interfaz.** Android Views construidas en Java por `Inicio extends Activity`. Usa `LinearLayout`, `ScrollView`, `TextView`, `EditText`, `Button`, `RadioGroup`, `Spinner`, `AlertDialog`, `DatePickerDialog` y `ProgressBar`. Los gráficos e iconos usan Views, `Drawable`, `Canvas`, `Paint` y `Path`. Los XML de Review son estilos y recursos visuales. `TemaCristal` hereda de Material nativo y tiene una variante `values-night`. Conteo de layouts XML y pantallas Compose en este árbol · cero.
- **Arquitectura.** Actividad única y navegación interna por enum. La capa de aplicación está formada por clases Java estáticas, con `Registro` como fachada de operaciones y consultas. `CatalogoLocal` y `CuentasLocales` complementan esa fachada. `BaseLocal` abre la base con `SQLiteOpenHelper`. `CalculadoraGmf`, `Movimiento`, `MontoRapido`, `Compromiso` y `Patrimonio` encapsulan reglas y modelos. Los avisos de cambio viajan por `Registro.OBSERVADORES` y un `Handler` del hilo principal. La estructura efectiva es Activity + repositorio y utilidades estáticas. Gradle no declara ViewModels, capas de implementación Clean, un contenedor de inyección ni un módulo de red de negocio.
- **Dependencias de aplicación.** El archivo Gradle carece de bloque `dependencies`. La persistencia usa `android.database.sqlite`, `Cursor` y `ContentValues`. La serialización usa `org.json` de Android y `BigDecimal` para parsear y presentar montos. Dependencias declaradas de Room, Hilt, Koin, Gson, Kotlinx Serialization, MPAndroidChart, Compose, AndroidX y WorkManager · ninguna. Los servicios periódicos usan `android.app.job`.
- **Datos locales y conectividad.** Cada paquete tiene su propio espacio de datos. El registro funciona con SQLite local. Los destinos del selector de documentos de Android dependen de los proveedores que el usuario tenga instalados. La consulta opcional de novedades usa HTTPS. El enlace de aportes, si se configura, abre una página externa. La app no contiene un cliente de banca en línea ni procesa cobros.

### Manifiesto y puntos de entrada

| Componente o permiso | Comportamiento definido |
|---|---|
| `co.registro.movimientos.Inicio` | Actividad exportada, `singleTop`, entradas `MAIN` / `LAUNCHER` y `ACTION_SEND` de `text/plain`. También procesa sus propios intents de atajos y de avisos. |
| `co.registro.movimientos.Avisos` | Servicio exportado protegido con `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE`. Registra el filtro `android.service.notification.NotificationListenerService`. El acceso lo concede el usuario desde el sistema. |
| `co.registro.movimientos.Actualizaciones` y `RespaldoSemanal` | `JobService` exportados, protegidos con `android.permission.BIND_JOB_SERVICE`. |
| Permisos solicitados | `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `INTERNET`, `ACCESS_NETWORK_STATE`. El permiso de publicación de avisos se pide en Android 13 o posterior desde la configuración correspondiente. |
| Configuración de aplicación | `android:allowBackup="false"`, icono y round icon `@mipmap/ic_launcher`, etiqueta `@string/nombre_app`. Review usa `@style/TemaCristal`. Estable usa `@android:style/Theme.Material.Light.NoActionBar`. |

Los APK de Review y Estable deben actualizarse sobre el mismo identificador y un certificado que Android acepte para esa instalación. Una compilación local debug puede usar otra firma. La clave de lanzamiento queda fuera del ZIP y de este informe.

## 2. Estructura de Carpetas y Archivos Clave:

### Árbol completo del código principal de Review

La ruta equivalente a `app/src/main/` es `src/main/` porque el módulo Android está en la raíz.

```text
src/main/
├── AndroidManifest.xml
├── java/
│   └── co/registro/movimientos/
│       ├── Actualizaciones.java
│       ├── Avisos.java
│       ├── BaseLocal.java
│       ├── CatalogoLocal.java
│       ├── Compromiso.java
│       ├── CuentasLocales.java
│       ├── EstiloCristal.java
│       ├── FondoLiquidoDrawable.java
│       ├── IconoPortada.java
│       ├── Inicio.java
│       ├── MontoRapido.java
│       ├── Movimiento.java
│       ├── Patrimonio.java
│       ├── Registro.java
│       ├── Respaldo.java
│       ├── RespaldoSemanal.java
│       └── fiscal/
│           └── CalculadoraGmf.java
└── res/
    ├── drawable/
    │   └── icono_billetera.xml
    ├── mipmap-anydpi-v26/
    │   └── ic_launcher.xml
    ├── values/
    │   ├── apoyo.xml
    │   └── cristal.xml
    └── values-night/
        └── cristal.xml
```

| Archivo | Responsabilidad |
|---|---|
| `AndroidManifest.xml` | Declara la actividad, servicios, intents, permisos, icono, tema y niveles de SDK. |
| `Actualizaciones.java` | Programa la lectura del canal HTTPS, valida su JSON y emite avisos con enlace. Contiene `Version`. |
| `Avisos.java` | Selecciona y lee notificaciones compatibles, registra transacciones para revisar y publica recordatorios de motivo. |
| `BaseLocal.java` | Define `mi-dinero.sqlite`, versiones, claves foráneas y ejecución de migraciones desde assets. |
| `CatalogoLocal.java` | Entidades, productos, monedas, creación de cuentas, vigencias de la marca GMF y alta de UVT. |
| `Compromiso.java` | Modelo de pagos mensuales y cuotas con cálculo de fechas y pendiente. |
| `CuentasLocales.java` | Orden, favoritas, sugerencia de cuenta, archivo, saldos e historial diario, apertura, límite y bolsillos. Contiene `Saldo`, `Dia` y `Bolsillo`. |
| `EstiloCristal.java` | Paletas clara y oscura, superficies, animaciones táctiles, ondas de pulsación y `Reflejo` para dibujo. |
| `FondoLiquidoDrawable.java` | Fondo decorativo dibujado por código para superficies de Review. |
| `IconoPortada.java` | Dibujo vectorial en Canvas de los iconos de navegación y acciones. Contiene el enum `Tipo`. |
| `Inicio.java` | Actividad única de 3.365 líneas en este corte. Crea las páginas, formularios y diálogos, y conecta la UI, archivos, notificaciones y casos de uso. Contiene `Pagina`, `DialogoPrivado`, `GraficoCuenta` y `Borrador`. |
| `MontoRapido.java` | Conversión estricta de montos y expresiones de suma/resta a centavos. |
| `Movimiento.java` | Modelo del aviso interpretado y analizador de banco, monto, sentido, comercio y medio de pago. El modelo de SQLite vive en las migraciones. |
| `Patrimonio.java` | Importes anotados manualmente en «Mis fondos» y validación de su rango. |
| `Registro.java` | Operaciones y transacciones SQLite, catálogo legado, avisos, duplicados, conciliación, cierres, GMF, resúmenes y datos JSON de la UI. Contiene `Opcion`, `Simulacion`, `ResumenMensual`, `GastoCategoria`, `Presupuesto` y `Alias`. |
| `Respaldo.java` | Copia SQLite validada, vista previa, restauración con reemplazo y escritura CSV. Contiene `Vista`. |
| `RespaldoSemanal.java` | Trabajo persistente de copia a una carpeta elegida por el usuario y control del último resultado. |
| `fiscal/CalculadoraGmf.java` | Motor puro de cálculo. Contiene los enums `Base`, `Estado` y el objeto `Resultado`. |
| `res/drawable/icono_billetera.xml` | Vector de la billetera, usado como primer plano del icono adaptativo. |
| `res/mipmap-anydpi-v26/ic_launcher.xml` | Composición del icono adaptativo para el lanzador. |
| `res/values/apoyo.xml` | Define `enlace_apoyo`, actualmente vacío. |
| `res/values/cristal.xml` y `res/values-night/cristal.xml` | Definen `TemaCristal` en configuración clara y oscura, con el acento correspondiente. |

### Archivos de proyecto, distribución y variante congelada

```text
./
├── .gitignore
├── HOJA-DE-RUTA.md
├── LICENSE
├── README.md
├── build.gradle
├── settings.gradle
├── gradlew
├── gradlew.bat
├── gradle/wrapper/
│   ├── gradle-wrapper.jar
│   └── gradle-wrapper.properties
├── database/
│   ├── migrations/
│   │   ├── 001_inicial.sql
│   │   ├── 002_catalogo.sql
│   │   ├── 003_vigencias.sql
│   │   ├── 004_android.sql
│   │   ├── 005_v15_presupuestos_reglas.sql
│   │   ├── 006_catalogo_monedas_gmf.sql
│   │   ├── 007_cuentas_rapidas.sql
│   │   └── 008_gestion_cuentas.sql
│   └── tests/
│       ├── PruebaActualizaciones.java
│       ├── PruebaAvisos15.java
│       ├── PruebaCompromiso.java
│       ├── PruebaJava.java
│       ├── PruebaMontoRapido.java
│       └── test_integracion.py
├── distribucion/
│   ├── estable.json
│   └── review.json
└── src/
    ├── comun/AndroidManifest.xml
    ├── main/ [árbol completo arriba]
    ├── review/res/values/edicion.xml
    └── estable/
        ├── res/values/edicion.xml
        └── congelado/
            ├── database/migrations/
            │   ├── 001_inicial.sql
            │   ├── 002_catalogo.sql
            │   ├── 003_vigencias.sql
            │   └── 004_android.sql
            └── src/main/
                ├── AndroidManifest.xml
                ├── java/co/registro/movimientos/
                │   ├── Actualizaciones.java
                │   ├── Avisos.java
                │   ├── BaseLocal.java
                │   ├── Compromiso.java
                │   ├── Inicio.java
                │   ├── MontoRapido.java
                │   ├── Movimiento.java
                │   ├── Patrimonio.java
                │   ├── Registro.java
                │   ├── Respaldo.java
                │   ├── RespaldoSemanal.java
                │   └── fiscal/CalculadoraGmf.java
                └── res/
                    ├── drawable/icono_billetera.xml
                    ├── mipmap-anydpi-v26/ic_launcher.xml
                    └── values/apoyo.xml
```

- `README.md` acumula documentación histórica. Para identificar la versión vigente y su esquema, la fuente de verdad es `build.gradle` más el `BaseLocal.java` de la variante. `HOJA-DE-RUTA.md` contiene planes y estados de entregas. `LICENSE` declara MIT.
- Los dos `edicion.xml` declaran `nombre_app`. Los JSON de `distribucion` son ejemplos de publicación con URLs `example.invalid`, no fuentes cargadas por defecto. El archivo `gradle-wrapper.properties` fija también el SHA-256 de la distribución de Gradle.
- El directorio `database/tests/` aloja cinco ejecutables Java de pruebas y la suite de integración Python/SQLite. En el árbol auditado carece de configuración para ejecutar automáticamente estas pruebas desde una tarea Gradle, y no existen `src/test/`, `src/androidTest/` ni workflows de GitHub Actions.
- La copia de Estable conserva UI nativa propia, edición de movimientos, avisos del banco/SMS/Gmail, utilidades y servicios. Su esquema termina en `004_android.sql`. Los archivos Java con el mismo nombre pueden tener firmas y comportamiento distintos. Las funciones detalladas en las secciones siguientes pertenecen a Review salvo donde se indique Estable.

## 3. Esquema Completo de Base de Datos:

### Identidad de base y migraciones

`BaseLocal.APPLICATION_ID` es `0x4D4D3038` (`1296904248`). La base es `mi-dinero.sqlite` en el directorio privado de bases de datos de la instalación. `BaseLocal.VERSION` equivale a `MIGRACIONES.length`, actualmente 8 en Review. `onConfigure` activa las claves foráneas. `onCreate` ejecuta todas las migraciones y fija `application_id`. `SQLiteOpenHelper` mantiene `user_version`. `onUpgrade` aplica los archivos posteriores al índice de la versión anterior hasta el de la nueva. Review incorpora también `BaseLocal.aplicar(Context, SQLiteDatabase, int, int)` para la restauración. El lector UTF-8 ignora líneas vacías y comentarios que ocupan toda la línea, ejecuta una sentencia al encontrar `;` y espera `END;` en disparadores. Respeta ese formato al escribir futuras migraciones.

| Migración | Qué incorpora |
|---|---|
| `001_inicial.sql` | Catálogo base, movimientos, UVT, GMF, cierres anuales, preferencias, índices de movimientos y protección de snapshots/cierres. |
| `002_catalogo.sql` | Nequi, Bancolombia, Bold, Plata SA, siete tipos originales y cuatro reglas fiscales de demostración. |
| `003_vigencias.sql` | Disparadores que impiden superponer UVT globales o reglas del mismo tipo de cuenta. |
| `004_android.sql` | `claves_aviso_android`, siete cuentas `catalogo_<tipo_id>` y seis categorías originales. En Review se limita a sembrar esas siete cuentas aunque se repita la migración con el catálogo extendido. |
| `005_v15_presupuestos_reglas.sql` | Presupuestos, alias de avisos, pares de duplicados descartados e índice de búsquedas por aviso. |
| `006_catalogo_monedas_gmf.sql` | Catálogo ampliado de entidades y productos, moneda por cuenta y movimiento, vigencia de marca 350 UVT, y UVT oficial 2026. |
| `007_cuentas_rapidas.sql` | Favoritas, saldo de apertura, bolsillos, índice del lado destino y vista de apuntes de cuenta. |
| `008_gestion_cuentas.sql` | Preferencias por cuenta, referencias/comercios/conciliación, cierres mensuales, cuatro categorías y disparadores de cierre. |

La reconstrucción limpia con los SQL de Review deja **23 tablas de aplicación**, **una vista**, **seis índices explícitos** y **15 disparadores**. Previo a la inicialización Java, se sembraron 66 bancos, 463 tipos, siete cuentas, diez categorías, cuatro reglas DEMO y una UVT. `Registro.asegurarCatalogoEfectivo()` incorpora el banco y la cuenta de efectivo cuando corresponde. Estable tiene 11 tablas, tres índices, nueve disparadores y cero vistas de aplicación. Estable usa sus propias migraciones, que se deben preservar como instantánea. Las tablas internas de Android/SQLite quedan fuera de estos conteos.

**Convenciones de datos.** Las fechas civiles se manejan como `LocalDate` ISO `YYYY-MM-DD` en `America/Bogota`. Los meses usan `YearMonth`, `YYYY-MM`. Los valores `*_ms` son milisegundos Unix. Los `*_cent` son enteros con escala fija de dos decimales en la moneda de la operación. El código base comenta COP, pero desde SQLite 6 hay datos con otros códigos. Los montos se convierten con `BigDecimal` y `longValueExact()`. La ausencia de una fila de moneda significa COP. La contabilidad mantiene los importes en su moneda de origen. En SQL, una columna nullable queda sin `NOT NULL`, conforme al DDL siguiente.

### DDL de tablas, índices, vista y disparadores

Este bloque reúne las definiciones reales en orden de las migraciones. Se omiten los DML de catálogo y no hay instrucciones de uso como reemplazo del sistema de migraciones de Android. Las PK, FK, nulabilidad, valores por defecto, restricciones `CHECK` y claves únicas están en las sentencias originales. Las FK siguen el comportamiento predeterminado de SQLite, sin borrado en cascada declarado.

```sql
-- 001_inicial.sql
CREATE TABLE IF NOT EXISTS bancos (
    id TEXT PRIMARY KEY NOT NULL,
    nombre TEXT NOT NULL UNIQUE,
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0,1))
);

CREATE TABLE IF NOT EXISTS tipos_cuenta (
    id TEXT PRIMARY KEY NOT NULL,
    banco_id TEXT NOT NULL REFERENCES bancos(id),
    nombre TEXT NOT NULL,
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0,1)),
    UNIQUE (banco_id,nombre)
);

CREATE TABLE IF NOT EXISTS cuentas (
    id TEXT PRIMARY KEY NOT NULL,
    tipo_id TEXT NOT NULL REFERENCES tipos_cuenta(id),
    nombre TEXT NOT NULL,
    activa INTEGER NOT NULL DEFAULT 1 CHECK (activa IN (0,1))
);

CREATE TABLE IF NOT EXISTS categorias (
    id TEXT PRIMARY KEY NOT NULL,
    nombre TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS uvt (
    id TEXT PRIMARY KEY NOT NULL,
    anio INTEGER NOT NULL,
    desde TEXT NOT NULL,
    hasta TEXT NOT NULL CHECK (hasta > desde),
    valor_cent INTEGER NOT NULL CHECK (valor_cent > 0),
    fuente TEXT NOT NULL,
    verificada INTEGER NOT NULL DEFAULT 0 CHECK (verificada IN (0,1)),
    CHECK (desde >= printf('%04d-01-01',anio) AND hasta <= printf('%04d-01-01',anio+1)),
    UNIQUE (anio,desde,hasta)
);

CREATE TABLE IF NOT EXISTS reglas_gmf (
    id TEXT PRIMARY KEY NOT NULL,
    tipo_id TEXT NOT NULL REFERENCES tipos_cuenta(id),
    desde TEXT NOT NULL,
    hasta TEXT NOT NULL CHECK (hasta > desde),
    tope_cent INTEGER CHECK (tope_cent >= 0),
    tope_uvt INTEGER CHECK (tope_uvt >= 0),
    base TEXT NOT NULL CHECK (base IN ('exceso','debito','exencion_especial')),
    tarifa_por_mil INTEGER NOT NULL DEFAULT 4 CHECK (tarifa_por_mil BETWEEN 0 AND 1000),
    fuente TEXT NOT NULL,
    verificada INTEGER NOT NULL DEFAULT 0 CHECK (verificada IN (0,1)),
    CHECK ((tope_cent IS NULL OR tope_uvt IS NULL)
        AND (base != 'exceso' OR tope_cent IS NOT NULL OR tope_uvt IS NOT NULL)),
    UNIQUE (tipo_id,desde,hasta)
);

CREATE TABLE IF NOT EXISTS movimientos (
    id TEXT PRIMARY KEY NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('ingreso','gasto','transferencia')),
    fecha TEXT NOT NULL,
    registrado_ms INTEGER NOT NULL,
    monto_cent INTEGER NOT NULL CHECK (monto_cent BETWEEN 1 AND 99999999999999),
    cuenta_origen_id TEXT REFERENCES cuentas(id),
    cuenta_destino_id TEXT REFERENCES cuentas(id),
    categoria_id TEXT REFERENCES categorias(id),
    motivo TEXT,
    estado TEXT NOT NULL CHECK (estado IN ('completo','parcial','por_confirmar')),
    eliminado_ms INTEGER,
    fusionado_en_id TEXT REFERENCES movimientos(id),
    transferencia_id TEXT REFERENCES movimientos(id),
    banco_legacy TEXT,
    emisor_legacy TEXT,
    banco_origen_legacy TEXT,
    canal_legacy TEXT,
    medio_legacy TEXT,
    CHECK (cuenta_origen_id IS NULL OR cuenta_destino_id IS NULL OR cuenta_origen_id != cuenta_destino_id),
    CHECK (fusionado_en_id IS NULL OR (fusionado_en_id != id AND eliminado_ms IS NOT NULL)),
    CHECK (transferencia_id IS NULL OR (tipo = 'gasto' AND transferencia_id != id)),
    CHECK (estado != 'completo' OR
        ((tipo = 'ingreso' OR cuenta_origen_id IS NOT NULL)
         AND (tipo = 'gasto' OR cuenta_destino_id IS NOT NULL)))
);

CREATE INDEX IF NOT EXISTS movimientos_fecha ON movimientos(fecha) WHERE eliminado_ms IS NULL;

CREATE INDEX IF NOT EXISTS movimientos_origen ON movimientos(cuenta_origen_id,fecha) WHERE eliminado_ms IS NULL;

CREATE INDEX IF NOT EXISTS movimientos_cargos ON movimientos(transferencia_id);

CREATE TABLE IF NOT EXISTS snapshots_gmf (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id),
    regla_id TEXT REFERENCES reglas_gmf(id),
    uvt_id TEXT REFERENCES uvt(id),
    anio INTEGER NOT NULL,
    uvt_cent INTEGER,
    tope_cent INTEGER,
    acumulado_previo_cent INTEGER,
    base TEXT,
    base_gravable_cent INTEGER CHECK (base_gravable_cent >= 0),
    impuesto_cent INTEGER CHECK (impuesto_cent >= 0),
    tarifa_por_mil INTEGER,
    estado TEXT NOT NULL CHECK (estado IN ('exento','gravado','por_confirmar')),
    es_estimacion INTEGER NOT NULL CHECK (es_estimacion IN (0,1)),
    CHECK ((estado = 'por_confirmar' AND impuesto_cent IS NULL)
        OR (estado != 'por_confirmar' AND impuesto_cent IS NOT NULL))
);

CREATE TABLE IF NOT EXISTS cierres_anuales (
    anio INTEGER PRIMARY KEY,
    cerrado_ms INTEGER NOT NULL
);

CREATE TRIGGER IF NOT EXISTS snapshot_no_reescribir BEFORE UPDATE ON snapshots_gmf
BEGIN SELECT RAISE(ABORT,'El snapshot es histórico'); END;

CREATE TRIGGER IF NOT EXISTS snapshot_no_borrar BEFORE DELETE ON snapshots_gmf
BEGIN SELECT RAISE(ABORT,'El snapshot es histórico'); END;

CREATE TRIGGER IF NOT EXISTS cierre_no_editar BEFORE UPDATE ON cierres_anuales
BEGIN SELECT RAISE(ABORT,'El cierre es histórico'); END;

CREATE TRIGGER IF NOT EXISTS cierre_no_borrar BEFORE DELETE ON cierres_anuales
BEGIN SELECT RAISE(ABORT,'El cierre es histórico'); END;

CREATE TRIGGER IF NOT EXISTS cierre_snapshot_nuevo BEFORE INSERT ON snapshots_gmf
WHEN EXISTS (SELECT 1 FROM cierres_anuales WHERE anio = NEW.anio)
BEGIN SELECT RAISE(ABORT,'Año fiscal cerrado'); END;

CREATE TABLE IF NOT EXISTS preferencias (
    clave TEXT PRIMARY KEY NOT NULL,
    valor TEXT NOT NULL
);

-- 003_vigencias.sql
CREATE TRIGGER IF NOT EXISTS uvt_vigencia_insert BEFORE INSERT ON uvt
WHEN EXISTS (SELECT 1 FROM uvt WHERE id != NEW.id AND desde < NEW.hasta AND hasta > NEW.desde)
BEGIN SELECT RAISE(ABORT,'Vigencia UVT superpuesta'); END;

CREATE TRIGGER IF NOT EXISTS uvt_vigencia_update BEFORE UPDATE ON uvt
WHEN EXISTS (SELECT 1 FROM uvt WHERE id != OLD.id AND desde < NEW.hasta AND hasta > NEW.desde)
BEGIN SELECT RAISE(ABORT,'Vigencia UVT superpuesta'); END;

CREATE TRIGGER IF NOT EXISTS regla_vigencia_insert BEFORE INSERT ON reglas_gmf
WHEN EXISTS (SELECT 1 FROM reglas_gmf
    WHERE id != NEW.id AND tipo_id = NEW.tipo_id AND desde < NEW.hasta AND hasta > NEW.desde)
BEGIN SELECT RAISE(ABORT,'Vigencia GMF superpuesta'); END;

CREATE TRIGGER IF NOT EXISTS regla_vigencia_update BEFORE UPDATE ON reglas_gmf
WHEN EXISTS (SELECT 1 FROM reglas_gmf
    WHERE id != OLD.id AND tipo_id = NEW.tipo_id AND desde < NEW.hasta AND hasta > NEW.desde)
BEGIN SELECT RAISE(ABORT,'Vigencia GMF superpuesta'); END;

-- 004_android.sql
CREATE TABLE IF NOT EXISTS claves_aviso_android (
    clave TEXT PRIMARY KEY NOT NULL,
    movimiento_id TEXT NOT NULL REFERENCES movimientos(id)
);

-- 005_v15_presupuestos_reglas.sql
CREATE TABLE IF NOT EXISTS presupuestos (
    categoria_id TEXT NOT NULL REFERENCES categorias(id),
    mes TEXT NOT NULL CHECK (mes GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]' AND substr(mes,6,2) BETWEEN '01' AND '12'),
    limite_cent INTEGER NOT NULL CHECK (limite_cent BETWEEN 1 AND 99999999999999),
    PRIMARY KEY (categoria_id,mes)
);

CREATE TABLE IF NOT EXISTS alias_avisos (
    id TEXT PRIMARY KEY NOT NULL,
    palabra TEXT NOT NULL UNIQUE CHECK (length(palabra) BETWEEN 2 AND 80),
    categoria_id TEXT REFERENCES categorias(id),
    cuenta_id TEXT REFERENCES cuentas(id),
    CHECK (categoria_id IS NOT NULL OR cuenta_id IS NOT NULL)
);

CREATE TABLE IF NOT EXISTS duplicados_descartados (
    primero_id TEXT NOT NULL REFERENCES movimientos(id),
    segundo_id TEXT NOT NULL REFERENCES movimientos(id),
    PRIMARY KEY (primero_id,segundo_id),
    CHECK (primero_id < segundo_id)
);

CREATE INDEX IF NOT EXISTS claves_aviso_movimiento ON claves_aviso_android(movimiento_id);

-- 006_catalogo_monedas_gmf.sql
CREATE TABLE IF NOT EXISTS monedas_cuentas (
    cuenta_id TEXT PRIMARY KEY NOT NULL REFERENCES cuentas(id),
    moneda TEXT NOT NULL CHECK (length(moneda) BETWEEN 3 AND 8 AND moneda GLOB '[A-Z]*' AND moneda NOT GLOB '*[^A-Z0-9]*')
);

CREATE TABLE IF NOT EXISTS monedas_movimientos (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id),
    moneda TEXT NOT NULL CHECK (length(moneda) BETWEEN 3 AND 8 AND moneda GLOB '[A-Z]*' AND moneda NOT GLOB '*[^A-Z0-9]*')
);

CREATE TABLE IF NOT EXISTS gmf_cuentas_350 (
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    desde TEXT NOT NULL,
    hasta TEXT CHECK (hasta IS NULL OR hasta >= desde),
    PRIMARY KEY (cuenta_id,desde)
);

CREATE UNIQUE INDEX IF NOT EXISTS gmf_cuentas_350_vigente
    ON gmf_cuentas_350(cuenta_id) WHERE hasta IS NULL;

-- 007_cuentas_rapidas.sql
CREATE TABLE IF NOT EXISTS cuentas_favoritas (
    posicion INTEGER PRIMARY KEY CHECK (posicion BETWEEN 1 AND 5),
    cuenta_id TEXT NOT NULL UNIQUE REFERENCES cuentas(id)
);

CREATE TABLE IF NOT EXISTS cuentas_saldo_inicial (
    cuenta_id TEXT PRIMARY KEY NOT NULL REFERENCES cuentas(id),
    fecha TEXT NOT NULL,
    monto_cent INTEGER NOT NULL CHECK (monto_cent BETWEEN -99999999999999 AND 99999999999999)
);

CREATE TABLE IF NOT EXISTS bolsillos_cuenta (
    id TEXT PRIMARY KEY NOT NULL,
    cuenta_id TEXT NOT NULL REFERENCES cuentas(id),
    nombre TEXT NOT NULL COLLATE NOCASE,
    monto_cent INTEGER NOT NULL CHECK (monto_cent BETWEEN 0 AND 99999999999999),
    UNIQUE(cuenta_id,nombre)
);

CREATE INDEX IF NOT EXISTS movimientos_destino
    ON movimientos(cuenta_destino_id,fecha) WHERE eliminado_ms IS NULL;

CREATE VIEW IF NOT EXISTS apuntes_de_cuenta AS
SELECT m.cuenta_destino_id AS cuenta_id,m.fecha,m.monto_cent
FROM movimientos m
WHERE m.cuenta_destino_id IS NOT NULL AND m.tipo IN ('ingreso','transferencia')
  AND m.estado='completo' AND m.eliminado_ms IS NULL
UNION ALL
SELECT m.cuenta_origen_id,m.fecha,-m.monto_cent
FROM movimientos m
WHERE m.cuenta_origen_id IS NOT NULL AND m.tipo IN ('gasto','transferencia')
  AND m.estado='completo' AND m.eliminado_ms IS NULL;

-- 008_gestion_cuentas.sql
CREATE TABLE IF NOT EXISTS preferencias_cuenta (
    cuenta_id TEXT PRIMARY KEY NOT NULL REFERENCES cuentas(id),
    prioridad INTEGER CHECK (prioridad >= 0),
    secundaria INTEGER NOT NULL DEFAULT 0 CHECK (secundaria IN (0,1)),
    limite_cent INTEGER CHECK (limite_cent BETWEEN 1 AND 99999999999999)
);

CREATE TABLE IF NOT EXISTS datos_operacion (
    movimiento_id TEXT PRIMARY KEY NOT NULL REFERENCES movimientos(id),
    referencia TEXT NOT NULL DEFAULT '' CHECK (length(referencia)<=120),
    comercio TEXT NOT NULL DEFAULT '',
    saldo_real_cent INTEGER CHECK (saldo_real_cent BETWEEN -99999999999999 AND 99999999999999)
);

CREATE TABLE IF NOT EXISTS meses_cerrados (
    mes TEXT PRIMARY KEY NOT NULL CHECK (mes GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]'),
    cerrado_ms INTEGER NOT NULL
);

CREATE TRIGGER IF NOT EXISTS movimiento_mes_cerrado_insertar BEFORE INSERT ON movimientos
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes=substr(NEW.fecha,1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;

CREATE TRIGGER IF NOT EXISTS movimiento_mes_cerrado_editar BEFORE UPDATE ON movimientos
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes IN (substr(OLD.fecha,1,7),substr(NEW.fecha,1,7)))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;

CREATE TRIGGER IF NOT EXISTS movimiento_mes_cerrado_borrar BEFORE DELETE ON movimientos
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes=substr(OLD.fecha,1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;

CREATE TRIGGER IF NOT EXISTS apertura_mes_cerrado_insertar BEFORE INSERT ON cuentas_saldo_inicial
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes>=substr(NEW.fecha,1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;

CREATE TRIGGER IF NOT EXISTS apertura_mes_cerrado_editar BEFORE UPDATE ON cuentas_saldo_inicial
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes>=substr(min(NEW.fecha,OLD.fecha),1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;

CREATE TRIGGER IF NOT EXISTS apertura_mes_cerrado_borrar BEFORE DELETE ON cuentas_saldo_inicial
WHEN EXISTS (SELECT 1 FROM meses_cerrados WHERE mes>=substr(OLD.fecha,1,7))
BEGIN SELECT RAISE(ABORT,'Mes contable cerrado'); END;

```

### Relaciones y almacenamiento adicional

| Relación | Consecuencia en la app |
|---|---|
| `bancos → tipos_cuenta → cuentas` | Un banco admite varios productos y un producto varias cuentas. Los vínculos con movimientos se conservan al archivar una cuenta. `cuentas.activa` controla su uso normal. |
| `cuentas → movimientos.cuenta_origen_id / cuenta_destino_id` | El tipo determina qué lado afecta el saldo. Un traslado confirmado requiere dos cuentas distintas. En un gasto confirmado es obligatorio el origen y en un ingreso confirmado el destino. SQL permite un lado adicional en ingreso/gasto, pero `apuntes_de_cuenta` ignora ese lado. |
| `categorias → movimientos / presupuestos / alias_avisos` | La categoría es opcional en el registro. El presupuesto tiene identidad por categoría y mes, y el alias puede sugerir una categoría, una cuenta o ambas. |
| `movimientos → movimientos.transferencia_id / fusionado_en_id` | `transferencia_id` enlaza un cargo de tipo `gasto` con su movimiento padre desde Java. `fusionado_en_id` indica qué registro sobrevivió a una fusión y exige borrado lógico del candidato. |
| `movimientos → snapshots_gmf / monedas_movimientos / datos_operacion` | De cero a una fila de cada una. El snapshot apunta opcionalmente a `reglas_gmf` y `uvt`, además de conservar sus valores históricos. Una operación puede tener referencia, comercio y saldo real conciliado. |
| `movimientos → claves_aviso_android / duplicados_descartados` | Un movimiento admite varias claves de avisos. Los pares descartados se guardan en orden lexicográfico y suprimen esa sugerencia. |
| `cuentas → monedas_cuentas / cuentas_favoritas / cuentas_saldo_inicial / preferencias_cuenta` | Hasta una moneda adicional, una posición favorita, un saldo de apertura y un conjunto de preferencias por cuenta. |
| `cuentas → gmf_cuentas_350 / bolsillos_cuenta` | Varias vigencias de marca GMF y varios bolsillos. El índice parcial limita a una vigencia abierta por cuenta. El nombre de un bolsillo es único dentro de la cuenta con intercalación `NOCASE`. |

La tabla `preferencias` tiene pares clave/valor de texto. Estas son sus claves y formatos efectivos.

| Clave SQLite | Contenido |
|---|---|
| `login_google`, `sincronizacion_automatica` | Texto `false` sembrado por SQL. Sin implementación de inicio de sesión o sincronización asociada en este árbol. |
| `historial_07_importado` | Texto `true` tras importar el historial legado, o tras restaurar una copia SQLite. Evita repetir la importación. |
| `patrimonio_local` | JSON con `personal`, `ahorros`, `negocio` en centavos y `negocioActivo` booleano. |
| `compromisos_locales` | Array JSON de objetos `id`, `nombre`, `cuotaCent`, `primera` (fecha ISO), `cuotas`, `pagadas`. |

Los siguientes datos se almacenan en `SharedPreferences` de Android y se quedan fuera del respaldo SQLite.

| Archivo de preferencias | Claves |
|---|---|
| `movimientos` | `lista`, array JSON antiguo de 0.7/0.7.1. El importador lee `id`, `fecha` (ms), `ingreso`, `monto`, `motivo`, `banco`, `bancoReportante`, `bancoOrigen`, `medio`, `origen` y `clave`. |
| `privacidad_visual` | `ocultar_montos`, `bloquear_capturas`. Ambas empiezan en falso. |
| `respaldo_semanal` | `carpeta` (URI del árbol), `ultimo`, `ultimo_intento` en ms y `error`. |
| `actualizaciones` | `fuente` (URL HTTPS aportada por el usuario) y `avisada` (último código publicado al dispositivo). |

`Registro.importarAnterior` lee las preferencias legadas una vez tras abrir la base y lo hace dentro de una transacción. Conserva IDs, registra claves de aviso y convierte los registros a `parcial`. Solo puede leer las preferencias del mismo paquete y su directorio privado. Un traslado de datos entre Estable y Review requiere un archivo de respaldo compatible. Un cambio de identificador crea un espacio de datos diferente.

---

*Parte 2 · Comportamiento, interfaz y continuación del desarrollo.*

## 4. Lógica de Negocio ya Implementada (Detallada):

### Cuentas y Efectivo

**Alta y orden.** `CatalogoLocal.entidades`, `tipos` y `crearCuenta` usan los catálogos SQL. Se puede elegir un producto conocido o crear «Otra entidad» y un tipo de producto. Las entidades y tipos personalizados se reutilizan por nombre con `NOCASE`, limitado al banco para el tipo. Se usan prefijos `cta_` para cuentas nuevas y `local_` para entidades/productos nuevos, seguidos de UUID. El nombre se recorta y admite hasta 80 caracteres. `normalizarMoneda` acepta `[A-Z][A-Z0-9]{2,7}` tras convertir a mayúsculas. Un movimiento que especifica dos cuentas exige la misma moneda. El catálogo sirve para clasificar cuentas anotadas, independientemente de la oferta bancaria real.

**Efectivo.** `Registro.asegurarCatalogoEfectivo` crea el banco `efectivo`, tipo `efectivo_general` y cuenta `catalogo_efectivo_general`, de nombre interno `Principal`, presentada como «Efectivo · Billetera física». Una instalación nueva la inserta inactiva. Una actualización conserva el estado ya anotado. Se activa desde Cuentas archivadas. Las cuentas del banco `efectivo` se muestran siempre como secundarias. «Consignar efectivo» pasa de efectivo a cuenta y «Retirar a efectivo» hace el recorrido inverso. Ambos crean una `transferencia`. Al iniciar desde una cuenta bancaria, esa cuenta queda fijada en el lado correcto y se filtran las billeteras disponibles de la misma moneda. El usuario introduce la suma y confirma. Se puede guardar una nota de tienda o cajero, medio y referencia. El arqueo para efectivo COP multiplica cantidades enteras por denominaciones `100000, 50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50` y ofrece conciliar el total. Lleva al mismo flujo de ajuste de saldo.

**Favoritas y prioridad.** `CuentasLocales.opciones` limita los selectores ordinarios a cuenta, tipo y banco activos. Las posiciones favoritas válidas son 1 a 5. La primera posición libre se asigna al fijar. Archivar elimina la marca favorita. En selectores, las favoritas van primero. El orden restante usa grupo principal/secundario, `preferencias_cuenta.prioridad`, banco, producto, nombre e ID. En la página Cuentas se agrupa por estado y prioridad. «Subir» y «Bajar» intercambian la posición dentro del grupo activo. La sugerencia de registro rápido busca la última cuenta activa usada en un movimiento confirmado del mismo tipo y lado, por `registrado_ms` descendente, excluyendo comisiones hijas y conciliaciones. Si falta, usa la primera favorita activa. El detalle de un registro existente puede conservar una cuenta archivada como opción histórica.

**Saldo por cuenta.** `apuntes_de_cuenta` entrega créditos positivos de `ingreso` o `transferencia` en destino y débitos negativos de `gasto` o `transferencia` en origen. Solo participan filas `completo` con `eliminado_ms IS NULL`. `CuentasLocales.saldos` suma esos apuntes hasta el día de corte inclusive. Si existe una apertura aplicable, usa su monto y únicamente apuntes desde su fecha inclusive. El saldo de apertura representa el inicio de ese día. Los saldos anteriores a la apertura se calculan con los apuntes registrados. El total de portada agrupa estos saldos por moneda, incluidas las cuentas archivadas, y es independiente del mes mostrado en «Balance del mes». El historial carga el saldo anterior al primer día, agrega entradas y salidas por fecha, reinicia la base si cae el día de apertura dentro del mes y muestra el saldo de cada día hasta fin de mes o hoy. El gráfico de `GraficoCuenta` dibuja barras de entradas y salidas y una línea de saldo. Los flujos y el saldo tienen escalas propias y se pueden leer las cifras en el diálogo «Saldo por día».

**Bolsillos y límite.** Un bolsillo reserva parte del saldo, con nombre y monto. Se puede poner su monto en cero. Aumentarlo exige cuenta activa y un incremento menor o igual que el saldo que queda libre en el momento de guardar. Los movimientos posteriores pueden reducir ese saldo por debajo de lo reservado. El disponible visual es total menos suma de bolsillos. `limite_cent` es un máximo orientativo, con aviso en la ficha de cuenta cuando se supera y los montos están visibles. La app permite movimientos aunque el saldo local quede negativo.

**Conciliación.** `Registro.conciliar(Context, String, LocalDate, long, long, String)` recibe cuenta, fecha, saldo visto, saldo real y nota. Dentro de una transacción vuelve a calcular el saldo registrado para ese día y falla si cambió desde la vista que se confirmó. Si coincide con el saldo real devuelve `null`. De lo contrario calcula `real - registrado`, crea `ingreso` o `gasto` `completo` por el valor absoluto, marca `canal_legacy='Conciliación'`, guarda el saldo real en `datos_operacion.saldo_real_cent` y asigna el lado correspondiente. Es un ajuste que afecta los saldos de cuenta. Los resúmenes, categorías, presupuestos y acumulado GMF excluyen ese canal. El CSV representa su tipo como `ajuste`.

**Guardado y cargos.**

1. El formulario rápido requiere monto positivo, cuenta y categoría para ingresar/gastar y escribe `completo`. También hay un flujo detallado en tres pasos, también accesible por atajo o desde la revisión de un movimiento. `MontoRapido.centavos` admite hasta 200 caracteres y expresiones con `+`/ `-`, con primer término sin signo, separadores colombianos cuando coincide el patrón y máximo de dos decimales. El resultado debe estar entre 1 y 99.999.999.999.999 centavos. Otros campos monetarios usan `leerMonto` y esperan separador decimal de punto o coma sin separador de miles.
2. `Registro.guardarManual(Context, String, LocalDate, long, String, String, String, String, String, Long, long, String, String)` recibe tipo, fecha, importe, origen, destino, categoría, motivo, estado, acumulado previo GMF, comisión, medio y referencia. Inserta movimiento, moneda, comercio y referencia dentro de una transacción. La referencia admite 120 caracteres. Si hay comisión de traslado, `insertarComision` crea un gasto hijo en origen, en la misma moneda, con la fecha y el estado del traslado y categoría `comisiones_banco`. El traslado queda fuera del balance mensual de ingresos/gastos y el hijo confirmado entra como gasto. Las comisiones nuevas de traslados quedan en su propia categoría. Ediciones de versiones anteriores pueden conservar categorías antiguas en cargos históricos hasta que se vuelvan a registrar.
3. En SQLite el estado es `completo`, `parcial` o `por_confirmar`. Review los presenta como «Confirmado», «Borrador» y «Pendiente». El flujo detallado acepta borrador o pendiente, incluida la casilla «Todavía no se refleja en la cuenta». Un traslado propio con ambas cuentas puede confirmarse sin categoría si no se marca pendiente. Para confirmar gasto/ingreso desde el formulario detallado se comprueba la categoría y cuenta relevante. `Registro.confirmarPendiente` confirma por ID un pendiente de origen `Manual` con las cuentas necesarias, actualiza sus hijos activos en la misma transacción y guarda snapshot si corresponde. Los avisos importados se revisan con sus propios datos.
4. `Registro.actualizarManual` tiene una firma con medio y referencia, y otra que pasa `null` para dejarlos como están. Actualiza el movimiento y la moneda, marca la comisión anterior como eliminada y recrea el cargo si procede. `Registro.editar` cambia el motivo o hace borrado lógico por `eliminado_ms`. Al eliminar el padre también se eliminan lógicamente sus cargos vigentes. El botón «Duplicar para hoy» copia un ingreso o gasto corriente al formulario con fecha nueva y referencia vacía. Excluye traslados, cargos hijos y ajustes de saldo.
5. `Registro.cambiarCierre` cierra un mes pasado si carece de movimientos activos de estado distinto de `completo` en cualquier cuenta o moneda. Los disparadores impiden crear, editar, mover fechas hacia/desde o borrar movimientos de un mes cerrado. También impiden modificar aperturas cuyas fechas afectarían el cierre. Al reabrir se elimina la fila de `meses_cerrados`. El cierre se aplica a movimientos y aperturas. Es distinto del cierre anual fiscal.

### Reglas del 4x1000

1. **Punto de entrada.** `Registro.simular(Context, LocalDate, long, String, Long, boolean, String)` toma la fecha civil, monto en centavos, cuenta, acumulado opcional, bandera DEMO y un ID que se excluye del acumulado. Busca una UVT con `desde<=fecha AND hasta>fecha`. Las vigencias son de inicio inclusivo y fin exclusivo. Los disparadores de `003` impiden traslapes.
2. **Marca personal.** La pantalla «4×1000 y UVT» permite marcar varias cuentas COP habilitadas. La interfaz excluye efectivo. `CatalogoLocal.cambiarMarcas` abre una vigencia desde hoy o asigna hoy como fin exclusivo al desmarcar. El nombre de una entidad o de un producto no activa esta marca. Si la cuenta está marcada, la operación es COP y la simulación no es DEMO, se usa base `exceso`, tarifa 4 por mil y tope `350 × valor_cent` de una UVT verificada. La estimación trata ese tope como compartido entre las cuentas marcadas.
3. **Acumulado.** `Registro.acumuladoGmfLocal` toma desde el primer día del mes hasta la fecha incluida de la operación. Suma salidas `gasto` y `transferencia` confirmadas, vivas, en COP, con vigencia de marca en la fecha de cada débito. Excluye el ID que se simula/guarda, cargos hijos y conciliaciones. Un valor manual de acumulado en el formulario sustituye el cálculo automático para ese caso. La vista de progreso usa la suma local y el tope del año vigente. El historial puede quedar incompleto si faltan retiros del banco o si la marca se activó a mitad de mes.
4. **Regla por producto.** En los demás casos, se busca la fila vigente de `reglas_gmf` por `cuentas.tipo_id`. La base puede ser `exceso`, `debito` o `exencion_especial`. El tope puede venir de `tope_cent` o `tope_uvt × UVT`. Se exige verificación de regla y, cuando usa UVT, también de ésta. DEMO omite esa exigencia de verificación con datos de ejemplo disponibles. `002_catalogo.sql` aporta `demo_nequi` y `demo_bold` con 1.800.000.000 centavos, `demo_bancolombia` con 350 UVT y `demo_plata` con exención especial, todos en vigencia 2026 y con `verificada=0` por defecto. El SQL auditado no trae una regla genérica de débito verificada para todos los bancos.
5. **Motor puro.** `CalculadoraGmf.calcular(long montoCent, Long acumuladoCent, Long topeCent, Base base, int tarifaPorMil, boolean reglaConfirmada)` vuelve `POR_CONFIRMAR` y monto/base nulos si falta confirmar la regla, falta base o la regla de exceso tiene datos incompletos. Para `DEBITO`, la base gravable es todo el débito. Para `EXCESO`, usa `disponible = max(0, tope - acumulado)` y `gravable = monto - min(monto, disponible)`. `EXENCION_ESPECIAL` deja la base en cero. Calcula `(gravable * tarifaPorMil + 500) / 1000` con enteros, redondeando a centavos. Marca `GRAVADO` cuando la base y la tarifa son positivas, o `EXENTO` en el otro caso confirmado. `cercaDelTope` se activa si la salida alcanza el 90 % del tope positivo de exceso o si el acumulado ya llegó a ese punto.
6. **Registro histórico.** Se guarda como estimación en `snapshots_gmf` al confirmar salidas en COP, excepto salidas desde efectivo o con cierre fiscal anual registrado. Crear o confirmar un ingreso, conciliar o registrar el gasto hijo de una comisión no escribe un snapshot nuevo por esos actos. Una edición conserva el snapshot existente. Los disparadores impiden su modificación o borrado. Guardar el movimiento ejecuta la simulación con `demo=false`, incluso si la vista previa fue DEMO. El impuesto calculado se muestra como dato del snapshot y no se genera un gasto automático por ese valor. Una comisión introducida por el usuario y un GMF estimado son conceptos diferentes en el esquema.
7. **UVT concreta y cierre fiscal.** `006` usa la Resolución DIAN 000238 de 2025, `valor_cent=5237400` ($52.374 COP), que produce un tope de **$18.330.900 COP** para 350 UVT en 2026. Si ya hay una vigencia oficial exacta la conserva. Puede elevar a verificada la fila anual exacta sin verificar. A partir de 2027 la pantalla permite registrar el valor del año calendario en curso en pesos enteros, con referencia a una resolución. `guardarUvtAnual` exige un valor positivo hasta 100.000.000 centavos y fecha del año actual. Los valores de años futuros requieren registro. `cierres_anuales` y sus disparadores existen, aunque la interfaz solo gestiona el cierre contable mensual. La decisión fiscal y los supuestos de redondeo, exención y acumulación necesitan corroboración con entidad/contador antes de fijarse como hechos tributarios.

### Importador de Notificaciones

**Fuentes aceptadas.** `Avisos.onNotificationPosted(StatusBarNotification)` descarta resúmenes de grupos. `Movimiento.bancoDePaquete` admite específicamente `com.todo1.mobile` como Bancolombia y, para otros bancos, busca un segmento del nombre del paquete que coincida por completo con `BANCO_MENCIONADO`. No existe una lista de IDs exactos por banco para todas las entidades del catálogo. Después de intentar reconocer un banco, se admiten `com.google.android.gm` (Gmail), la app SMS por defecto de `Telephony.Sms.getDefaultSmsPackage`, `com.google.android.apps.messaging`, `com.samsung.android.messaging` y `com.android.messaging`. Las demás notificaciones se descartan. Se usa `EXTRA_BIG_TEXT` o, si falta, `EXTRA_TEXT`, precedido por `EXTRA_TITLE` y un salto de línea. El listener limita la entrada a 12.000 caracteres. Gmail y SMS aportan únicamente su notificación visible. El servicio usa un ejecutor de un hilo para persistir, y para presentar recordatorios revisa el permiso de notificaciones en SDK 33+.

**Patrones compilados.** Se presenta el fragmento Java exacto de `Movimiento.java`. Las dobles barras son las del literal Java. Al pasar la cadena al motor quedan las barras propias de Regex.

```java
    private static final Pattern MONTO = Pattern.compile(
        "(?:COP\\s*\\$?\\s*|\\$\\s*)"
            + "(?:([0-9]+(?:\\.[0-9]{3})*(?:,[0-9]{1,2})?)"
            + "|([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?))"
            + "(?![0-9]|[.,][0-9.,])", Pattern.CASE_INSENSITIVE);
    private static final Pattern MONTO_NEGATIVO = Pattern.compile(
        "[-−]\\s*(?:COP\\s*\\$?|\\$)\\s*[0-9]|(?:COP\\s*\\$?|\\$)\\s*[-−]\\s*[0-9]",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern INGRESO = Pattern.compile(
        "\\b(recibiste|recibio|recibido|recibida|te enviaron|consignacion recibida|abono recibido)\\b");
    private static final Pattern GASTO = Pattern.compile(
        "\\b(pagaste|pago exitoso|pago exitosamente|compra exitosa|compra aprobada|realizaste una compra|compraste|enviaste|retiraste|transferiste|transferencia enviada)\\b");
    private static final String ENTIDAD =
        "(?:banco bogota|banco de bogota|banco caja social|banco falabella|banco popular"
        + "|banco de occidente|banco agrario|banco av villas|bancoomeva|bancolombia|nequi"
        + "|bbva|davivienda|daviplata|nubank|nu colombia|lulo bank|lulo|finandina"
        + "|scotiabank colpatria|colpatria|itau|banco union|banco pichincha|banco serfinanza"
        + "|banco santander|santander|movii|dale|rappi(?:pay)?|ual[aá])";
    private static final Pattern BANCO_MENCIONADO = Pattern.compile("\\b" + ENTIDAD + "\\b");
    private static final Pattern BANCO_EMISOR = Pattern.compile(
        "(?m)^[ \\t]*(" + ENTIDAD + "|banco [a-z][a-z ]{1,44})[ \\t]*(?=[:\\n])");
    private static final Pattern BANCO_CUENTA = Pattern.compile(
        "\\b(?:a tu (?:cuenta|billetera)(?: en| de)?|en tu (?:cuenta|billetera)(?: en| de)?"
        + "|a tu|(?:con|desde) tu tarjeta(?: de (?:credito|debito))?(?: de)?)\\s+(" + ENTIDAD + ")\\b");
    private static final Pattern BANCO_ORIGEN = Pattern.compile(
        "\\b(?:desde|proveniente de|enviad[oa] desde|de)\\s+(" + ENTIDAD + ")\\b");
    private static final Pattern TARJETA = Pattern.compile("\\btarjeta(?: de (credito|debito))?\\b");
    private static final Pattern EXCLUIR = Pattern.compile(
        "\\b(rechazad[oa]|fallid[oa]|cancelad[oa]|no exitos[oa]|no se pudo|pendiente|revers[oa]|codigo de seguridad|codigo de verificacion)\\b");

    private static final Pattern IRRELEVANTE = Pattern.compile(
        "\\b(?:otp|clave dinamica|clave temporal|codigo de autenticacion|codigo de un solo uso"
        + "|codigo para autorizar|codigo para confirmar|no compartas este codigo"
        + "|consulta de saldo|publicidad|promocion exclusiva|oferta exclusiva)\\b");
```

**Interpretación.**

- `Movimiento.normalizar` aplica NFD, elimina marcas combinantes con `\p{M}` y pasa a minúsculas con `Locale.ROOT`. `normalizarAlias` sustituye secuencias que no sean letras o dígitos por espacios. `coincideAlias` compara palabras completas con bordes de espacio.
- Se rechazan textos que mencionen rechazos, fallas, cancelaciones, pendientes o reversos, y textos de OTP, códigos, promociones y consultas de saldo cuando coinciden con los patrones. `MONTO_NEGATIVO` rechaza el signo antes o después del marcador monetario. Debe coincidir un único grupo de sentido (`INGRESO` o `GASTO`) y un único monto con prefijo `COP` o `$`. El importe debe ser positivo e inferior a `1000000000000` unidades monetarias. El patrón primero intenta el formato con punto de miles y coma decimal. La otra alternativa acepta comas de miles y punto decimal. Ejemplos cubiertos incluyen `$24,500.00` y `$5.000,00`. Un aviso de retiro o transferencia saliente entra como `gasto`. El traslado interno se registra desde el formulario correspondiente.
- El emisor es el banco conocido por paquete o un encabezado en el texto. Se intenta detectar la cuenta/billetera/tarjeta tras frases como «a tu cuenta». Para ingresos se busca un banco de origen aparte después de retirar del texto la porción que identificó la cuenta. Si sigue faltando el banco, el parser usa el emisor o una mención no ambigua del conjunto `ENTIDAD`. `nombre` maneja nombres concretos como BBVA, Banco de Bogotá, Itaú, DaviPlata, Bancoomeva, Nu, Banco AV Villas y Ualá, y capitaliza los demás.
- La fecha del aviso se toma de la recepción que informa Android. El listener usa `StatusBarNotification.getPostTime()` para `registrado_ms` y convierte esa marca a día civil de Bogotá. «Importar aviso» desde texto usa la hora del registro manual. En «Revisión rápida» se puede ajustar `fecha` con Hoy/Ayer/Antier o el selector de fecha. El registro conserva su `registrado_ms` original.
- `canalDePago` prioriza PSE, Transfiya (`transfiya` o `transfi ya`), QR, Bre-B (`bre b`) y Redeban. Si falta coincidencia, para un gasto conserva la lectura `Tarjeta`, `Tarjeta de crédito` o `Tarjeta de débito`. `canal_legacy` indica cómo llegó a Mi Dinero (banco, Gmail, SMS, Texto pegado, Manual, Conciliación). `medio_legacy` indica el medio de la operación. En la captura automática no hay extracción del código de aprobación.
- `Movimiento.comercio` busca en el diccionario y se detiene en la primera coincidencia. El orden empieza por Mercamío (`mercamio`), Mercatodo, D1, Tiendas Ara (`tiendas ara`, `en ara` o texto igual a `ara`), Carulla, Super Inter (`super inter` o `superinter`), Surtifamiliar, Éxito (`almacenes exito`, `en exito`, `exito sas` o texto igual a `exito`), Uber, DiDi y Rappi. Se evita interpretar `rappi pay` como Rappi. Lo reconocido se guarda en `datos_operacion.comercio`. En registro manual se analiza el motivo para reconocer comercios. El resto del texto permanece como nota.
- En `Registro.guardar` el aviso se registra `parcial`. Si es un gasto, `cuota de manejo`, `comision por retiro` o `comision bancaria` sugieren `comisiones_banco`. Otros comercios reconocidos que no sean Uber/DiDi/Rappi sugieren `mercado`. Después se busca el primer alias personalizado coincidente, en orden de longitud de palabra descendente. El alias puede sustituir la categoría, y su cuenta debe estar activa y ser COP para sugerirse. En revisión, Uber, DiDi y Rappi ofrecen «Pasajero · Transporte» o «Comida o domicilio» para gastos, y «Ganancia como conductor o repartidor» para ingresos. Los accesos modifican la categoría, no el sentido contable. PSE sin comercio detectado muestra un campo para anotar el comercio o servicio dentro del motivo.
- «Probar un aviso» muestra sentido, monto, entidad, comercio y medio sin insertar. «Importar aviso» y `ACTION_SEND` permiten pegar/compartir texto, optar por banco detectable o indicar la entidad y verificar antes de guardar. La carga de texto no es importación masiva de extractos.

**Recordatorio y diferencia en Estable.** Review usa el canal `motivos`, con visibilidad privada y acceso al ID de movimiento. Si encuentra candidatos muestra «Posible aviso duplicado». En otro caso pide el motivo del ingreso o gasto. El listener congelado de Estable usa el mismo criterio de paquetes y clave de notificación, llama a su repositorio en el callback y ofrece el recordatorio del motivo. La lista y fusión interactiva de duplicados de Review requieren el esquema posterior.

**Identidad y sugerencias de duplicados.** Una notificación se identifica por `aviso.getKey() + "/" + aviso.getPostTime()`. El repositorio comprueba `claves_aviso_android` antes de insertar y registra la clave en la misma transacción. El pegado manual pasa una clave vacía. `Registro.duplicados` propone hasta ocho candidatos vivos e identificados por claves de aviso, con la misma fecha civil, sentido y banco legado, canales distintos, diferencia de tiempo de hasta 1.200.000 ms, diferencia de importe de hasta el menor entre 50.000 centavos ($500 COP) y 1 % del menor movimiento, en COP y sin vínculo de comisión. Ordena por diferencia de monto, diferencia de tiempo e ID. Los descartados quedan en `duplicados_descartados`. El usuario compara, descarta la sugerencia o elige qué conservar. La fusión redirige las claves al superviviente y marca `fusionado_en_id` en el descartado. La fusión conserva los campos del movimiento elegido.

### Exportación e Importación (Backup)

**SQLite completo.** La exportación de `Respaldo.exportarSqlite` contiene las **23 tablas y el esquema del archivo** de Review, incluidas categorías, datos de cuenta, presupuestos, alias, ajustes, snapshots, cierres, monedas, referencias, importaciones y registros eliminados lógicamente. Incluye también las preferencias que viven en SQLite. El selector SAF crea un archivo `MiDinero-AAAA-MM-DD.sqlite` por defecto. `Registro.prepararCheckpoint` ejecuta `PRAGMA wal_checkpoint(TRUNCATE)` y reporta ocupado si procede. Bajo el monitor de `Registro.class` se cierra el helper y se copia el archivo a un temporal de caché, que se valida y luego se transmite a la URI. La copia SQLite de la app es un archivo directamente legible por herramientas SQLite. JSON y ZIP sirven a otros propósitos en el proyecto, como preferencias/actualizaciones y distribución del código.

**Validación y reemplazo.**

1. Android abre la URI externa con `ACTION_OPEN_DOCUMENT`. `Respaldo.previsualizar` copia a un temporal privado en el mismo directorio de la base destino y hace `sync` del descriptor.
2. `validarArchivoSqlite` exige archivo de al menos 4.096 bytes, `application_id` correcto y `user_version` desde `VERSION_MINIMA=4` hasta la versión soportada. Para Review eso significa 4, 5, 6, 7 u 8.
3. Crea una base de referencia en memoria ejecutando las migraciones hasta la versión encontrada. Compara las definiciones ordenadas de `sqlite_master` (tipo, nombre y SQL con espacios normalizados), excluyendo entradas `sqlite_%` y `android_metadata`. Exige resultado único `ok` de `PRAGMA integrity_check` y ausencia de filas en `PRAGMA foreign_key_check`.
4. `Respaldo.Vista` conserva `archivo`, `version`, `movimientos`, `cuentas`, `desde` y `hasta`. El conteo/intervalo de movimientos excluye eliminados. La UI muestra esos datos y requiere aceptar el reemplazo.
5. Se abre el **mismo temporal** validado, se aplican migraciones pendientes en una transacción con FK activadas, se fija la versión destino y se marca `historial_07_importado`. Se revalida. Con el monitor de `Registro.class`, se hace checkpoint y se cierra la base, se quitan los auxiliares `-wal`, `-shm`, `-journal` y se utiliza `Files.move(..., ATOMIC_MOVE, REPLACE_EXISTING)`. El resultado reemplaza el conjunto de datos de la variante que importa. Se notifica a la UI y se limpian temporales. La importación no combina movimientos entre dos bases. Un archivo SQLite 8 no entra en Estable 1.4 ni en Review 1.6.0.

**Restauración en Estable.** La implementación congelada usa `Respaldo.APP_ID_ESPERADO=1296904248` y `VERSION_ESPERADA=4`. Comprueba las 11 `TABLAS_REQUERIDAS`, integridad y FK, y compara el esquema contra la base vigente de Estable. La UI muestra una confirmación general antes de restaurar, sin la vista previa de conteos y fechas de Review. El reemplazo es atómico. El CSV congelado tiene 12 columnas, de `id` a `canal`, y su exportador obtiene la lista completa desde `Registro.lista`.

**CSV.** `Respaldo.exportarCsv` admite la lista completa de movimientos activos o la selección de una cuenta y un mes desde su historial (`Registro.listaCuenta`). Exporta UTF-8 con BOM, comas como delimitador, importes con punto decimal y campos entre comillas cuando lo exigen su contenido o los saltos de línea. Neutraliza inicios de fórmula como `=`, `+`, `-`, `@` en valores. Incluye confirmados, pendientes y borradores activos, así como ajustes de saldo. Omite los eliminados lógicamente. `monto_cop` solo se rellena para COP. Las columnas `moneda` y `monto` traen el valor original. En el proyecto actual CSV es de salida. La función de importar usa respaldos SQLite y el flujo de avisos usa texto. El CSV de Review usa esta cabecera.

```csv
id,fecha,tipo,estado,monto_cop,cuenta_origen,cuenta_destino,categoria,motivo,gmf_estado,gmf_impuesto_cop,canal,moneda,monto,medio,referencia,comercio
```

**Copia programada.** `RespaldoSemanal` usa `ACTION_OPEN_DOCUMENT_TREE` y permisos SAF persistentes. El trabajo `821` es periódico cada siete días y persistente. El trabajo `822` permite «Hacer copia ahora» con latencia mínima cero y plazo de un minuto. Android decide cuándo ejecutarlo. El trabajo semanal omite la copia si la última se completó hace menos de 24 h. Crea un documento `MiDinero-AAAA-MM-DD_HHmmss-<8chars>.incompleto` y lo renombra a `.sqlite` tras una exportación válida, siempre que la carpeta siga seleccionada. Limpia el documento incompleto en lo posible, guarda hora y error, y desactivar el trabajo deja las copias terminadas en la carpeta. No se implementa retención automática ni cifrado propio del archivo.

### Otras funciones activas

| Función | Implementación efectiva |
|---|---|
| Categorías | `Registro.categorias`, `crearCategoria`, `renombrarCategoria`. Las seis iniciales son `mercado`, `transporte`, `salario`, `servicios`, `ventas`, `otros`. `008` añade `comisiones_banco`, `rendimientos`, `domicilios_app` e `ingresos_plataforma`. UUID corto prefijado `cat_` para las nuevas. |
| Inicio y filtros | Histórico por mes y moneda, agrupado por día y ordenado por `fecha DESC, registrado_ms DESC, id`. Filtros Todos/Ingresos/Gastos/Pendientes y un filtro de banco que usa `banco`, `bancoOrigen`, `bancoDestino` y `bancoReportante`. La etiqueta «Todas las cuentas» de portada en realidad abre el filtro de entidades. El historial de la ficha sí usa el ID de cuenta. |
| Resumen, barras y comercios | `Registro.resumenMensual` suma ingreso/gasto confirmados sin los ajustes y cuenta pendientes por separado. `gastosPorCategoria` agrupa gastos confirmados por categoría, incluidos los de comisión registrados. Inicio muestra hasta cuatro columnas —tres en diseño estrecho— y agrupa el resto en «Resto». Reportes muestra todas las categorías y `gastosComercios` compara mes seleccionado y anterior por nombre reconocido y moneda, para gastos confirmados, vivos y sin vínculo de comisión. |
| Presupuestos | Límite mensual por categoría en COP, suma de gastos confirmados de esa categoría, barra verde, ámbar desde 80 % y roja desde 100 %. `avisoPresupuesto` muestra un Toast al superar el límite solo desde flujos que llaman al método. Es distinto de una notificación periódica. |
| Rendimientos y comisiones bancarias | Desde una cuenta se puede iniciar un ingreso con `rendimientos` o un gasto con `comisiones_banco` como categoría sugerida. La ficha de historial suma los gastos confirmados de comisión de esa cuenta. Los avisos compatibles pueden recibir sugerencia de comisión por palabras. Estos accesos no estiman intereses ni detectan suscripciones por periodicidad. |
| Compromisos | `Compromiso` admite mensualidad abierta (`cuotas=0`) o hasta 600 cuotas. Fecha siguiente `primera.plusMonths(pagadas)`, última `primera.plusMonths(cuotas-1)`, total y pendiente solo para plazo fijo. Marcar pagada actualiza el seguimiento en preferencias. El gasto se registra por el flujo de movimientos. |
| Mis fondos | `Patrimonio` guarda saldo personal, ahorros y negocio opcional. Desactivar negocio oculta su importe del total y conserva la anotación. Estos valores son independientes de saldos de cuenta y balance mensual. |
| Privacidad visual | Ojo en inicio enmascara importes mediante `dinero()` y oculta los gráficos correspondientes. `FLAG_SECURE` en actividad y `DialogoPrivado` protege capturas y vista en recientes si se activa. Los datos permanecen en la base y se exportan completos. |
| Atajos y háptica | `ShortcutManager` crea «Nuevo gasto», «Nuevo ingreso» y «Transferencia». Acción interna `co.registro.movimientos.REGISTRO_RAPIDO` y extra `tipo`. El guardado efectúa confirmación háptica donde se llama a `performHapticFeedback`. |
| Novedades | `Actualizaciones` usa trabajo 901 diario, persistente y con red, activado por `fuente`. `HttpsURLConnection` con 10 s de conexión/lectura, sin redirecciones, HTTP 200, máximo 65.536 bytes. Valida `formato=1`, `canal`, `paquete`, `codigo` superior al instalado, nombre de versión hasta 40 caracteres y `pagina` HTTPS válida. Canal según sufijo `.prueba`. Evita repetir el último código avisado. El enlace usa `ACTION_VIEW`. Descargar e instalar es decisión del usuario. |
| Apoyo al proyecto | Diálogo con aportes voluntarios. El enlace queda deshabilitado mientras `enlace_apoyo` esté vacío. El código solo habilita la apertura de una URL HTTPS válida. |

### Contratos de datos Java relevantes para continuar el código

`Registro.lista`, `listaMes`, `listaCuenta` y `detalle` usan `Registro.consultar` y retornan JSON de presentación. A continuación se enumeran todas las claves por función.

- **Identidad y contabilidad** · `id`, `tipo`, `ingreso` (booleano), `fechaCivil` (ISO), `fecha` (timestamp `registrado_ms`, no la fecha civil), `monto` (cadena decimal), `motivo`, `estado`, `moneda`.
- **Banco y cuenta** · `banco`, `bancoReportante`, `bancoOrigen`, `bancoDestino`, `cuentaOrigen`, `cuentaDestino`, `cuentaOrigenId`, `cuentaDestinoId`, `medio`, `origen` (canal).
- **Datos asociados** · `categoria`, `categoriaId`, `gmfEstado`, `gmfCent`, `gmfTope`, `gmfUvt`, `comisionCent`, `transferenciaId`, `consignacion`, `referencia`, `saldoConciliado`, `retiro`, `comercio`.
- Los cinco campos monetarios opcionales `gmfCent`, `gmfTope`, `gmfUvt`, `comisionCent` y `saldoConciliado` usan `JSONObject.NULL`. Los textos pasados por `cadena` son cadenas vacías ante SQL NULL. `consignacion` y `retiro` son booleanos derivados del tipo transferencia y del banco `efectivo` de cada extremo. `comisionCent` suma hijos vivos del ID. Esas claves no son columnas adicionales.

| Tipo Java | Campos |
|---|---|
| `Movimiento` | `banco`, `ingreso`, `monto` (`BigDecimal`), `bancoReportante`, `bancoOrigen`, `medio`. |
| `Registro.Opcion` | `id`, `nombre`, `moneda`, `efectivo`. |
| `Registro.Simulacion` | `snapshot` (`ContentValues`), `resultado` (`CalculadoraGmf.Resultado`). |
| `Registro.ResumenMensual`, `Registro.GastoCategoria` | `ingresosCent`, `gastosCent`, `balanceCent`, `pendientes`. Campos de `GastoCategoria` · `categoria`, `totalCent`, `movimientos`. |
| `Registro.Presupuesto`, `Registro.Alias` | `categoriaId`, `categoria`, `limite`, `gastado`. Campos de `Alias` · `id`, `palabra`, `categoria`, `cuenta`. |
| `CuentasLocales.Saldo` | `id`, `nombre`, `moneda`, `activa`, `total`, `reservado`, `inicio`, `montoInicial`, `efectivo`, `secundaria`, `limite`. |
| `CuentasLocales.Dia`, `CuentasLocales.Bolsillo` | `fecha`, `entradas`, `salidas`, `saldo`. Campos de `Bolsillo` · `id`, `nombre`, `monto`. |
| `CalculadoraGmf.Resultado` | `estado`, `baseGravableCent`, `impuestoCent`, `cercaDelTope`. |
| `Compromiso`, `Patrimonio` | `id`, `nombre`, `cuotaCent`, `primera`, `cuotas`, `pagadas`. Campos de `Patrimonio` · `personal`, `ahorros`, `negocio`, `negocioActivo`. |
| `Actualizaciones.Version`, `Respaldo.Vista` | `codigo`, `nombre`, `pagina`. Campos de `Vista` · `archivo`, `version`, `movimientos`, `cuentas`, `desde`, `hasta`. |
| `Inicio.Borrador` | `idExistente`, `cuentaFija`, `referencia`, `medio`, `pendiente`, `fecha`, `monto`, `tipo`, `categoria`, `origenId`, `destinoId`, `categoriaIdInicial`, `motivo`, `acumulado`, `comision`, `demo`, `seguir`. |

## 5. Estado de la Interfaz (Pantallas y Navegación):

### Páginas de Review

`Inicio.Pagina` enumera 12 vistas. `mostrarPagina` cambia el contenido de la actividad a una superficie con encabezado, flecha «Volver» y `ScrollView`. La portada conserva una barra de navegación fija fuera de su zona desplazable. El umbral para el diseño estrecho es anchura menor a 330 dp o escala de fuente a partir de 1,4. `EstiloCristal` usa el modo nocturno del sistema, fondos opacos en páginas y fichas de lectura, insets de barras/cutout, estados táctiles y animación breve si Android permite animaciones. `DialogoPrivado` aplica la superficie y oscurece el fondo. El código actual de `EstiloCristal.pagina` coloca un fondo de color `papel`. `FondoLiquidoDrawable` sigue en el árbol, sin llamada de instanciación en Review actual.

| `Pagina` y método | Entrada, componentes y salida |
|---|---|
| `INICIO` · `mostrar`, `navegacionPortada` | Lanzador. Marca y accesos a Importar aviso y Herramientas. Balance mensual navegable, ojo de privacidad, métricas de ingresos/gastos, selector cuando hay varias monedas, saldo registrado por moneda, barras de categorías, filtros, pendientes y lista por día. Barra Inicio/Cuentas/+/Reportes/Ajustes. |
| `REGISTRO` · `registroRapido` | Desde + o la cuenta. Monto y calculadora, fecha, tipo, selector de cuenta con favoritas y sugerencia, categoría, «Guardar rápido», «Registro con detalles» y «Consignar efectivo». Los puentes de cuenta/efectivo adaptan título y tipo. Los atajos pasan directamente al primer diálogo detallado. |
| `MOVIMIENTO` · `detalleMovimiento` | Desde la lista, aviso de Android o al guardar. Estado, fecha, monto, tres preguntas de recorrido/motivo, categoría, comisión, canal, comercio, medio, referencia y GMF cuando hay datos. Acciones para revisar/confirmar, editar motivo, eliminar, duplicar o comparar duplicados según estado. En un mes cerrado se oculta la edición. |
| `CUENTAS` · `mostrarCuentas` | Barra Cuentas, enlace de saldo en portada o Ajustes. Grupos principales, secundarias y archivadas, moneda, saldo, favoritas, alta y fondos manuales. Abre `CUENTA`. |
| `CUENTA` · `detalleCuenta`, `mostrarDetalleCuenta` | Saldo total, apartado, libre y aviso de límite. Historial, conciliación y, según cuenta activa y tipo, arqueo, retiro, consignación, comisión y rendimiento. Bolsillos y saldo de apertura. Fijar, archivar/reactivar, cambiar prioridad y mover arriba/abajo. |
| `HISTORIAL_CUENTA` · `historialCuenta` | Desde la ficha. Selector mensual, saldo al último día, comisiones, barras de entradas/salidas, línea de saldo, cifras por día, CSV y movimientos. La flecha regresa a la cuenta. Desde un detalle de movimiento se puede volver al historial. |
| `REPORTES` · `mostrarReportes` | Barra Reportes o «Ver reporte» en Inicio. Mes, moneda, balance y categorías, acceso a pendientes, comparación de comercios y cierre/reapertura según estado. |
| `HERRAMIENTAS` · `herramientas` | Acceso en el encabezado. Abre Avisos pendientes, Presupuestos y Compromisos. |
| `COMPROMISOS` · `mostrarCompromisos` | Desde Herramientas. Lista, estado y alta de planes. Abre su detalle. |
| `COMPROMISO` · `detalleCompromiso` | Cuota, pagos, pendiente y fechas. Marca una cuota pagada o edita. Regresa al listado. |
| `AJUSTES` · `ajustes` | Barra Ajustes. Secciones Tus datos, Preferencias y Sobre Mi Dinero. Abre fondos, cuentas y categorías, respaldos, notificaciones, reglas, prueba de avisos, privacidad, detalles, actualizaciones y apoyo. |
| `APP` · `detalles` | Desde Ajustes. Icono, nombre, crédito «Creada por Cristian David Burbano Sevillano», versión del paquete y texto de almacenamiento local. |

### Diálogos y componentes auxiliares de Review

| Flujo | Diálogos y componentes existentes |
|---|---|
| Balance y actividad | «Moneda de los movimientos», «Filtrar por cuenta o banco» y «Filtrar actividad». Selectores de opción única. |
| Registro detallado | «1 de 3 · Monto y fecha» o variante «Completar · 1 de 3», selector de tipo, monto, fecha con `DatePickerDialog` y botones Hoy/Ayer/Antier. «2 de 3 · Cuentas», selectores de origen/destino según operación. «3 de 3 · Motivo y categoría», categoría, motivo, referencia, medio, comisión, pendiente, acumulado/DEMO si aplica y «Seguir anotando». «Revisar movimiento» o «Revisar consignación» ofrece volver, guardar borrador o guardar confirmado/pendiente. El registro rápido puede mostrar «Tope mensual del 4×1000». |
| Acciones de movimiento | «¿Ya se refleja en tu cuenta?» para confirmar pendiente. «¿De dónde salió este ingreso?» o «¿En qué gastaste?» para editar el motivo, con confirmación «¿Eliminar este movimiento?». Las notificaciones pasan un extra `movimiento` con el ID. |
| Captura, revisión y comercio | «Importar texto de un aviso», «No se reconoció el movimiento», «Revisar movimiento» para guardar el texto. «Avisos pendientes · <mes>», «Revisión rápida» (fecha, cuenta, categoría, motivo y accesos de plataforma), «Posibles duplicados», «¿Es el mismo pago?» y «Fusionar y conservar». «Probar un aviso», «Vista previa del aviso» y «Comparar comercios». |
| Presupuestos y alias | «Presupuestos», «Límite de <mes>» y confirmación para quitar límite. «Reglas de avisos», «Sugerir datos desde el aviso» y confirmación para quitar regla. Barras, importes, palabras y selectores. |
| Catálogos y fiscal | Menú «Cuentas y categorías», «Nueva cuenta» con entidad, producto, nombre, moneda y marca, «Nueva categoría», «Renombrar categoría», «4×1000 y UVT», «Cuentas con exención confirmada» multiopción y «UVT de <año>» con valor y resolución. |
| Cuenta y efectivo | «Conciliar saldo», «Confirmar ajuste de saldo», «Contar billetes y monedas», «Saldo de apertura», «Prioridad y límite», «Crear bolsillo» / «Editar bolsillo», «Archivar cuenta» y «Saldo por día». Retiro y consignación reutilizan el registro de movimientos. |
| Patrimonio y compromisos | «Mis fondos» y «Editar fondos» para personal, ahorros y negocio. «Compromiso mensual» y «¿Eliminar este compromiso?». |
| Cierre | «Cerrar <mes>» y «Reabrir <mes>» con confirmación. Los errores de periodos cerrados o pendientes se muestran en alertas contextuales. |
| Archivos | «Respaldo y portabilidad», «Vista previa del respaldo», «Copia semanal automática» y «Carpeta de copias». El sistema abre selectores SAF de archivo o árbol. El historial inicia el selector para crear CSV. |
| Configuración | «Notificaciones» deriva a ajustes o pide permiso. «Privacidad visual» admite dos opciones. «Actualizaciones», «Fuente de actualizaciones» y «Versión <nombre> disponible» consultan o abren enlaces. «Apoyar el proyecto» informa del enlace voluntario. |
| Alertas genéricas | `avisoModal(titulo, mensaje)` cubre validación, resultados vacíos y fallos de persistencia, permisos, dispositivo, descarga o URL. |

### Navegación, reanudación y estado

- `Inicio.onCreate` crea `portada` y reconstruye la página de `Bundle` si procede, configura privacidad y atajos, y atiende el intent. `onNewIntent` reutiliza la actividad `singleTop`. `onResume` se suscribe a `Registro` y dibuja la portada. `onPause` retira esa suscripción.
- Flecha y Atrás usan `volver` fuera de Inicio. En Inicio, Atrás delega a la actividad base. Mapa especial `APP → AJUSTES`, `HISTORIAL_CUENTA → CUENTA`, `CUENTA → CUENTAS` y `COMPROMISO → COMPROMISOS → HERRAMIENTAS`. `volverACuenta` y `volverAHistorial` mantienen destinos específicos al salir de un registro/detalle. Los demás casos restauran la portada y su scroll.
- `onSaveInstanceState` guarda `filtroBanco`, `volverACuenta`, `volverAHistorial`, `cuentaCsv`, `mesCsv`, `moneda`, `filtroTipo`, `mesSeleccionado`, `pagina`, `idDetalle`, `posicionInicio`, `posicionAjustes` y `posicionLectura`. Para registro también guarda `registroTipo`, `registroFecha`, `registroSeguir`, `registroOrigen`, `registroDestino`, `registroCategoria`, `cuentaFija`, `registroMedio` y `registroMonto`. El historial combina cuenta y mes en `idDetalle`, separados por una barra vertical. Los diálogos abiertos y otros campos de `Borrador` carecen de restauración completa.
- Los resultados de SAF entran por `onActivityResult` con `REQ_EXPORTAR_SQLITE=101`, `REQ_RESTAURAR_SQLITE=102`, `REQ_EXPORTAR_CSV=103`, `REQ_CARPETA_RESPALDO=104` y `REQ_EXPORTAR_CSV_CUENTA=105`.

### Diferencias de interfaz en Estable

`src/estable/congelado/src/main/java/co/registro/movimientos/Inicio.java` implementa la portada original. Presenta como diálogos «Reporte mensual», «Detalle del movimiento», «Ajustes», «Detalles de la app», listado/detalle/edición de compromisos y «Mis fondos» con su editor. Conserva los filtros por cuenta/banco y actividad, registro de tres pasos, revisión y eliminación, alta de cuenta, alta y cambio de categoría, notificaciones, privacidad, actualizaciones/fuente/nueva versión, apoyo, confirmación de restauración, respaldo y copia semanal con carpeta. La importación de texto abre su entrada y revisión. Esta instantánea se compone con Views Java y tema Material nativo. Los módulos de Review para Cuentas e historial diario, conciliación, bolsillos, favoritos, cierre mensual, configuración UVT 350, bandeja/alias de avisos, prueba de avisos y comparación de comercios quedan fuera de esa edición.

## 6. Pendientes, Limitaciones y Deuda Técnica:

### Diferencias entre planificación y funciones reales

| Área | Estado y trabajo que queda |
|---|---|
| Bancos y tarjetas | Catálogo estático, datos manuales y notificaciones compatibles. Quedan banca conectada, tarjetas físicas/virtuales vinculadas, cupos/cuotas de crédito y conciliación con extractos. El saldo operativo es orientativo y el saldo confirmado depende del historial registrado. |
| Contabilidad personal | Hay cierre mensual, conciliación puntual y rendimientos manuales. Quedan deudas con abonos, alertas programadas de cuotas, facturas en el cálculo de saldo libre, checklist quincenal, distribución patrimonial e intereses programados. Los compromisos solo actualizan su seguimiento. |
| Comercio y plataformas | Diccionario por palabras, accesos de categoría y comparación mensual. Quedan operación y ganancia neta del conductor/repartidor, servicios por plataforma, sucursales, compra dividida, propinas y recargos, descuentos, puntos, cashback y alertas de desviación. |
| Avisos | Bandeja, alias y sugerencias existentes. Quedan plantillas comprobadas con avisos reales de entidades adicionales, importación de extractos, agrupación en ráfaga, historial opcional de avisos crudos, insignias del lanzador y detección de cobros repetidos en el mismo canal. El recordatorio local sale por aviso registrado. |
| Reportes y exportación | CSV global o por cuenta y mes. Quedan filtro por rangos de exportación personalizados, búsqueda multicriterio, calendario de días sin gastos, dependencia digital, ranking completo de movilidad, proyecciones y reportes anuales más amplios. El CSV sirve para consulta y SQLite para restauración. |
| Privacidad y respaldo | Aislamiento por el sandbox Android, privacidad de pantalla y copias locales. Quedan cifrado, bloqueo por biometría/PIN, diagnóstico/tamaño de base y retención. La URI de carpeta, el acceso al listener y las preferencias visuales requieren configuración al cambiar de teléfono/paquete. |
| Actualizaciones y aportes | Hay examinador por canal y diálogo de aportes. Faltan URLs configuradas para activar una distribución concreta o abrir la página de aportes. Al publicar, comprobar firma, canal y código de versión. |

### Deuda observable en el código

1. **Tamaño y estados de UI.** `Inicio.java` mezcla renderizado, navegación, persistencia, parseo, validación y archivos. La portada se desmonta y reconstruye en el observador de `Registro`. Muchas consultas y el exportador manual en `onActivityResult` trabajan en el hilo principal. La previsualización y restauración sí se pasan a hilos separados. Conviene extraer flujos de pantalla y su estado, introducir carga cancelable para consultas/archivos y paginar o reciclar filas. Probar rotación, muerte del proceso y reentrada con notificaciones.
2. **Persistencia y contratos.** `Registro.java` mezcla compatibilidad legado, SQL, avisos, GMF y JSON de vista. Separar repositorios por dominio y usar modelos tipados facilitaría distinguir fecha civil, timestamp, motivo y canal. Conservar los contratos de restauración y versionar cambios de DDL. Parte de las comprobaciones Python lee consultas por texto del código Java. Complementar con pruebas instrumentadas de repositorios, UI y `SQLiteOpenHelper` sobre varias APIs reales.
3. **Coordinación de respaldo.** `Respaldo` serializa con `Registro.class`. Varios métodos de `CatalogoLocal` y `CuentasLocales` obtienen el handle por `Registro.db` y luego usan la conexión fuera de ese monitor. Falta probar o unificar esa coordinación con el cierre del helper en copias semanales y restauraciones. La validación compara `sqlite_master`. Un DDL equivalente con forma textual distinta puede ser rechazado. Probar copias reales 4 a 8, fallo de proveedor SAF, archivos dañados y reemplazo con escrituras simultáneas. Antes de importar datos reales conviene sacar un respaldo de la instalación actual. El reemplazo no genera automáticamente un archivo de recuperación previo.
4. **GMF.** La marca de cuenta es una declaración local. Faltan reglas verificadas para más productos y pruebas de acumulación para movimientos retroactivos dentro de un mismo día. El acumulado manual de un pendiente no queda guardado para confirmar después. La confirmación directa usa el criterio del motor con acumulado opcional nulo. Los snapshots son inmutables por diseño. Una futura edición de importes confirmados o una corrección tributaria necesita decidir cómo registrar el reverso o la nueva versión. Carga de UVT de años nuevos y validación profesional de exenciones pendientes. El cierre contable mensual ya existe y el cierre fiscal anual queda preparado en SQLite.
5. **Calidad de captura.** El parser puede descartar avisos con varios montos o con términos de exclusión en un pie de mensaje. El diccionario puede reconocer un comercio por una mención contextual. Faltan muestras anonimizadas por banco y canal para comprobar formatos reales. El parser carece de extracción de fecha original, número de aprobación y certeza sobre si la salida es un traslado propio. El pegado manual usa clave vacía y no participa en sugerencias que exigen claves de aviso. La detección de posibles duplicados de 20 minutos compara canales distintos.
6. **Cierre e integridad.** El cierre protege movimientos y aperturas. Los nombres de categorías y cuentas se consultan desde los catálogos actuales y pueden cambiar las etiquetas de un reporte histórico. Meses cerrados no equivalen a una instantánea integral. `meses_cerrados.mes` comprueba el patrón de fecha. `YearMonth` protege el uso ordinario en Java. Probar periodos con borradores, intentos de edición desde notificaciones y restauración de copias con cierres.
7. **Recursos y privacidad de pantalla.** `FondoLiquidoDrawable` conserva un dibujo que ya no se instancia. Separar textos hoy definidos en Java facilitaría accesibilidad y localización. Verificar contraste, navegación con teclado, tamaño de fuente y gráficos. El modo discreto enmascara importes presentados por `dinero`. Para controles fiscales existe `tributoVisible` con formato propio. Una exigencia de privacidad uniforme requiere revisar todos los formateadores, diálogos y exportaciones.
8. **Distribución reproducible.** La 1.6.1 publicada se compiló con herramientas Android desde este árbol y firma de Review. El proyecto no incluye una firma release configurada ni pipeline CI. Para mantener actualizaciones sobre APK instalados hace falta preservar la clave fuera del repositorio. Para migrar el desarrollo a GitHub, compara rama y releases remotos con el código efectivamente auditado. Las secciones históricas de README/hoja de ruta describen versiones anteriores y deben interpretarse según su encabezado.

### Verificación y arranque en el entorno de destino

Abre en Android Studio la raíz con `settings.gradle`, JDK 17 y Android SDK 35. Para Review debug, los comandos Gradle son los siguientes.

En Windows usa el wrapper por lotes.

```powershell
.\gradlew.bat assembleReviewDebug
```

En Linux usa el wrapper del proyecto.

```bash
./gradlew assembleReviewDebug
```

La tarea debug de Estable se llama `assembleEstableDebug`. Las tareas de release son `assembleReviewRelease` y `assembleEstableRelease`. Prepara la firma si vas a actualizar la edición distribuida. Usar el teléfono por USB evita la carga del emulador en el PC. Guarda una copia SQLite desde la instalación que quieres conservar antes de ensayar cambios.

| Prueba | Casos y cobertura revisados |
|---|---|
| `PruebaJava.java` | 20 de compatibilidad de avisos, GMF y fondos. |
| `PruebaActualizaciones.java` | 9 de versiones y validación de canal, paquete y HTTPS. |
| `PruebaAvisos15.java` | 15 de filtro, alias, comercios y PSE. |
| `PruebaCompromiso.java` | 6 de cuotas y fechas. |
| `PruebaMontoRapido.java` | 16 de expresiones y montos. |
| `test_integracion.py` | 19 en SQLite en memoria, migraciones, copias, reportes, avisos, cierres, conciliación, cargos y saldos. |

```bash
python -m unittest discover -s database/tests -v
```

Se repitieron los cinco ejecutables Java con las clases compiladas de Review 1.6.1 disponibles en el entorno de trabajo. Son entradas `main` en lugar de tareas JUnit y las clases que lo requieren usan Android SDK/stubs y `org.json` en el entorno anfitrión. La suite SQLite se ejecutó de nuevo desde el código actual. Se regeneraron las bases limpias de ambos canales con todas sus migraciones, con resultado `integrity_check=ok` y cero filas en `foreign_key_check`. También se inspeccionó el manifiesto binario del APK de Review para confirmar el paquete y SDK mínimo/objetivo.

En la comprobación de la entrega 1.6.1, el emulador Android 10 instaló el APK sobre 1.6.0, migró de SQLite 7 a 8 y conservó el ID del movimiento de prueba. Queda por realizar la comprobación de interfaz en el teléfono Android 13. Para esa prueba se recomienda usar datos ficticios y cubrir registro rápido, pendientes con comisión, retiro/consignación, conciliación fuera del balance mensual, aviso pegado con comercio, CSV por cuenta y restauración.

| Artefacto de referencia | SHA-256 |
|---|---|
| `MiDinero-Review-1.6.1-codigo.zip` | `8b776eeb71fca07558a9ea7b762fd11bdcbdee32e1070fb9149baee0b9c20dfb` |
| `MiDinero-Review-1.6.1.apk` | `95abb9aabaf05524e315a8021347f6a33c534120c93b18432a9f09c092804246` |
