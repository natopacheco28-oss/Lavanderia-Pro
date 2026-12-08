# Lavandería Pro

App Android para lavanderías, **100 % sin internet** en el equipo (solo WhatsApp usa red).
Órdenes por kilo y pieza, anticipos, estados, búsqueda, ticket Bluetooth 58/80 mm,
caja del día, precios editables y respaldo.

Android nativo con **Kotlin + Jetpack Compose (Material 3)** y el sistema de diseño
"Barber Pro" (paleta, tipografía y formas compartidas).

---

## Descargar el APK

Pestaña **Actions → Compilar APK → última ejecución verde → artefacto
`Lavanderia Pro V1.0.0`** (el nombre sube con cada modificación: V1.0.1, V1.0.2…).

La versión vive en `version.properties` (`versionName` y `versionCode`) y el APK
sale con el nombre `LavanderiaPro-V1.0.0-debug.apk`.

### Regla de versionado

Cada modificación sube la versión y **cada entrega se compila**:

| Modificación | versionName | versionCode | Artefacto |
|---|---|---|---|
| Primera (migración a Compose) | 1.0.0 | 1 | `Lavanderia Pro V1.0.0` |
| Siguiente | 1.0.1 | 2 | `Lavanderia Pro V1.0.1` |
| … | … | … | … |

> ⚠️ El APK de este flujo usa firma de depuración. Antes de usarlo con datos reales
> hay que configurar una firma fija (ver más abajo): si cambia la firma, Android
> obliga a desinstalar y se borran las órdenes guardadas.

## Versiones del proyecto

| Componente | Versión |
|---|---|
| AGP | 8.7.3 |
| Gradle | 8.9 |
| Kotlin | 2.0.21 (plugin Compose 2.0.21) |
| compileSdk / targetSdk | 35 |
| minSdk | 23 (Android 6) |
| Compose BOM | 2024.12.01 |
| Java / JVM target | 17 |

Nada de XML de vistas ni ConstraintLayout: toda la interfaz es Compose.

## Estructura

```
app/src/main/java/com/lavanderiapro/
├─ MainActivity.kt            Activity única + tema
├─ AppContainer.kt            Dependencias compartidas (db, prefs, impresora)
├─ data/
│  ├─ Db.kt                   lav.db v1 (orden, pago, precio) + repositorio
│  ├─ Modelos.kt              Orden, Servicio, EstadoOrden, Moneda
│  ├─ Prefs.kt                preferencias `cfg` + logo del ticket
│  └─ Respaldo.kt             exportar/restaurar lav.db
├─ print/
│  ├─ TicketBuilder.kt        texto del ticket (impresión y WhatsApp)
│  ├─ EscPos.kt               comandos ESC/POS + logo rasterizado
│  ├─ Impresion.kt            trabajo de impresión completo
│  └─ BluetoothPrinter.kt     socket SPP, permisos y errores claros
└─ ui/
   ├─ theme/                  Color.kt, Theme.kt, Type.kt (LavanderiaProTheme)
   ├─ navigation/             Routes.kt (rutas tipadas), NavGraph.kt
   ├─ components/             TopBar, cards, insignias, gráficas
   ├─ util/                   botones, campos, diálogos, WhatsApp
   └─ screens/<feature>/      <Pantalla>Screen.kt + <Pantalla>ViewModel.kt
```

## Datos: compatibilidad con la versión anterior

Se conservan tal cual el `applicationId` (`com.lavanderiapro`), la base
`lav.db` (versión 1, tablas `orden`, `pago`, `precio` con los mismos campos y los
mismos cuatro servicios iniciales) y el archivo de preferencias `cfg` con sus claves
(`negocio`, `dir`, `fono`, `pie`, `copias`, `mac`, `ancho`) más las nuevas.

Instalar esta versión encima de la anterior **no borra** órdenes, precios ni ajustes.

## Pantalla "Impresora y tickets"

Ajustes › Impresora y tickets. Todo se guarda al instante en `cfg`:

- **Impresora**: permiso Bluetooth (Android 12+), estado, lista de vinculadas,
  elegir/cambiar, acceso a los ajustes de Bluetooth del equipo e "Imprimir prueba".
- **Papel**: 58 mm (32 caracteres) u 80 mm (48), copias 1–3, líneas de avance al final.
- **Ticket**: nombre del negocio, dirección, teléfono, mensaje de pie y políticas de
  entrega; interruptores para fecha, teléfono del cliente y saldo.
- **Logo** opcional del equipo: se reescala al ancho del papel y se imprime en
  blanco y negro (raster ESC/POS).
- **Vista previa en vivo** que cambia con cada ajuste y con el ancho de papel.
- La impresión y el mensaje de WhatsApp usan **el mismo texto** (`TicketBuilder`),
  ajustado por palabras (nunca corta una palabra) y con acentos y ñ legibles
  (página de códigos CP850).
- Errores explicados en pantalla: Bluetooth apagado, sin permiso, impresora no
  disponible o no vinculada, fallo de conexión.

## Pruebas

```
gradle assembleDebug          # compila el APK
gradle testDebugUnitTest      # pruebas de formato de ticket y moneda
```

Las pruebas unitarias (`app/src/test`) cubren el ajuste de líneas a 32/48 caracteres,
la alineación de importes, los interruptores del ticket y el parseo/redondeo de dinero.

## Respaldo y restauración

Ajustes › Respaldo de datos copia `lav.db` a la ubicación que elijas (Documentos,
USB, correo). Restaurar reemplaza la base completa y la app debe cerrarse y abrirse
de nuevo para leer los datos restaurados.

## Firma de release (pendiente de aprobación)

Para que las actualizaciones no borren datos hace falta una llave fija guardada como
secreto de GitHub (`ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
`KEY_PASSWORD`) y generar `app-release.apk` firmado en el workflow. **La llave nunca
se sube al repositorio.** Esta parte está documentada pero no implementada: se
implementará solo si se aprueba.
