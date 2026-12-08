# Lavandería Pro: migración de interfaz y ajustes de impresora/tickets
Actúa como desarrollador Android senior. Repo: https://github.com/natopacheco28-oss/Lavanderia-Pro
La app actual está en Java con vistas nativas y NO se ha compilado ni probado. Reescríbela en Kotlin con el sistema de diseño de "Barber Pro".

## Conservar
- Funciones: órdenes por kilo y pieza, anticipos, estados (Pendiente, Lista, Entregada, Cancelada con devolución), búsqueda, WhatsApp, impresión Bluetooth 58/80 mm, caja del día, precios editables y respaldo.
- applicationId `com.lavanderiapro`, base `lav.db` (tablas y datos) y preferencias `cfg` (negocio, dir, fono, pie, copias, mac, ancho). Ya existe una versión básica de la pantalla de impresora y tickets en Java; amplíala.
- 100 % sin internet en un equipo (solo WhatsApp usa red). Botones grandes y flujo apto para alguien sin conocimientos de tecnología.

## Stack (obligatorio)
- Jetpack Compose (BOM 2024.12.01 o superior), material3, material-icons-extended, navigation-compose. Nada de XML de vistas ni ConstraintLayout.
- Ajusta Kotlin, plugin del compilador Compose, AGP, Gradle, compileSdk, gradle.properties (AndroidX) y el workflow a versiones compatibles entre sí.
- MVVM: cada pantalla es <Pantalla>Screen.kt + <Pantalla>ViewModel.kt en ui/screens/<feature>/. Estado con StateFlow o mutableStateOf. Base de datos e impresión fuera del hilo principal.
- Carpetas: ui/theme (Color.kt, Theme.kt, Type.kt), ui/navigation (NavGraph.kt, Routes.kt con rutas tipadas), ui/components (TopBar, gráficas, cards), ui/screens, ui/util.
- Un solo tema, LavanderiaProTheme (MaterialTheme con colorScheme, typography = AppTypography, shapes = AppShapes).

## Paleta (exacta, en Color.kt)
BpGraphite #20232B, BpDeepBlue #263A5B, BpElectricBlue #4778E8, BpTurquoise #24B8A6, BpGold #D6A84B, BpLightBg #F4F6FA, BpWhite #FFFFFF, BpSuccess #20A675, BpWarning #F0A33B, BpErrorRed #DF5B63, BpTextPrimary #202534, BpTextSecondary #788195

lightColorScheme:
- primary #4778E8 / onPrimary #FFFFFF; primaryContainer #DCE7FC / on #263A5B
- secondary #24B8A6 / onSecondary #FFFFFF; secondaryContainer #D3F4EF / on #0E5B52
- tertiary #D6A84B / onTertiary #20232B; tertiaryContainer #F8ECD3 / on #5B4315
- background #F4F6FA; surface #FFFFFF; onBackground y onSurface #202534
- surfaceVariant #EDF1F8 / on #788195; error #DF5B63 / onError #FFFFFF
- outline #D5DBE6; outlineVariant #E8ECF3

Estados: confirmado/éxito #20A675, pendiente/aviso #F0A33B, en curso/info #4778E8, finalizado/neutro #788195, cancelado/error #DF5B63, no-show #8B5CF6.
En esta app: Pendiente = aviso, Lista = éxito, Entregada = neutro, Cancelada = error.
Gráficas, en orden: #4778E8, #24B8A6, #D6A84B, #20A675, #F0A33B, #263A5B, #8B5CF6, #DF5B63.

## Formas y tipografía
- Shapes: small 12, medium 16, large 20, extraLarge 24 dp. Sin bordes vivos; cards y botones grandes 16–24 dp.
- FontFamily.Default. Tamaño/interlineado: displayLarge 40/48 Bold, displayMedium 32/40 Bold, displaySmall 28/36 SemiBold, headlineLarge 24/32 SemiBold, headlineMedium 20/28 SemiBold, headlineSmall 18/24 SemiBold, titleLarge 18/24 SemiBold, titleMedium 16/22 Medium, titleSmall 14/20 Medium, bodyLarge 16/24 Normal, bodyMedium 14/20 Normal, bodySmall 12/16 Normal, labelLarge 14/20 Medium, labelMedium 12/16 Medium, labelSmall 11/16 Medium.
- Títulos de sección Bold/SemiBold; cuerpo Normal.

## Estilo
- Solo tema claro; cards blancas sobre #F4F6FA. Premium sobrio: mucho blanco, azul eléctrico como único acento fuerte, dorado solo en insignias y detalles.
- Botón primario relleno azul con texto blanco, 48–52 dp; secundarias OutlinedButton/TextButton; destructivas en color error.
- TopBar reutilizable con título y botón atrás. Scaffold + snackbarHost (sin Toast), mensajes breves.
- material-icons-extended de 24 dp con acento azul. OutlinedTextField con label y supportingText; visualTransformation si hubiera contraseñas.
- AlertDialog M3 para confirmaciones. Espaciado múltiplo de 4/8, padding de pantalla 16 dp, formularios con spacedBy(12.dp).
- Logo circular (CircleShape) en ajustes o encabezado. Textos en español, profesionales y cercanos.
- Todo color pasa por MaterialTheme.colorScheme o BpXxx; no inventar colores.

## Pantalla "Impresora y tickets" (ui/screens/impresora/)
Accesible desde Ajustes. Todo se guarda y persiste.
- Impresora: permiso Bluetooth (Android 12+), estado, lista de vinculadas, elegir/cambiar, botón a los ajustes Bluetooth y "Imprimir prueba".
- Papel: 58 mm (32 caracteres) u 80 mm (48), número de copias (1–3) y líneas de avance al final.
- Ticket: nombre del negocio, dirección, teléfono, mensaje de pie y políticas de entrega; interruptores para mostrar fecha, teléfono del cliente y saldo.
- Logo opcional elegido del equipo, convertido a blanco y negro ESC/POS y ajustado al ancho.
- Vista previa en vivo que cambie con cada ajuste y con 58/80 mm.
- Impresión y WhatsApp usan la misma configuración de texto. Líneas largas con ajuste, sin cortar palabras. Acentos y ñ legibles.
- Errores claros: Bluetooth apagado, sin permiso, impresora no disponible.

## Entrega
1. Compila (`gradle assembleDebug`) y corrige hasta que pase.
2. Prueba en emulador: totales, anticipo, entrega, cancelación, caja, respaldo y persistencia de ajustes. La impresión requiere impresora real: indica qué quedó sin probar.
3. Propón firma release fija con GitHub Secrets (nunca subir la llave) y restauración de respaldo; pregunta antes de implementarlo.
4. Trabaja en una rama, abre un Pull Request y reporta resultados.
