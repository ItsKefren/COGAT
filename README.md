# GameAlerts
Aplicación que te avisa las nuevas ofertas de juegos gratis o al 100% de descuentos en las plataformas de Steam o Epic Games. También muestra, en una sección aparte, las ofertas de Steam con gran descuento.

**Versión actual: 3.0**

## Funciones

- **Juegos gratis** de Epic Games (activos y próximos) y promociones al 100 % de descuento en Steam.
- **Notificaciones** aunque la app esté cerrada. Al tocarlas se abre la oferta en la tienda.
- **Aviso cuando una promo "próxima" se activa** (Epic).
- **Recordatorio antes de que termine** una promoción de Epic (3, 6, 12 o 24 horas antes).
- **Pestañas**: Gratis, Ofertas e Historial, con filtros por tienda (Todos, Epic, Steam).
- **Marcar como reclamado**, de forma manual, para saber qué ya tienes.
- **Ofertas con gran descuento** de Steam (mínimo configurable: 50, 70, 80 o 90 %), separadas de los juegos gratis.
- **Historial** de todas las promociones gratuitas detectadas.
- **Ajustes** para elegir qué avisos recibir y cada cuánto consultar en segundo plano (15, 30 o 60 minutos).
- **Tres canales de notificación** (gratis, recordatorios y ofertas), para silenciar cada tipo desde el sistema.
- Splash animado y tema oscuro.

## Cómo funciona

- Con la app abierta consulta cada 4 minutos.
- Con la app cerrada usa WorkManager de forma periódica (mínimo 15 minutos, límite de Android).
- Epic se consulta con su API pública de promociones y Steam con su búsqueda de tienda.
- Todo se guarda en el dispositivo (SharedPreferences). La app no usa cuentas ni servidores propios.

## Limitaciones

- **"Reclamado" es manual.** Epic y Steam no ofrecen una API pública para saber qué tienes en tu biblioteca, y la app no pide tus credenciales.
- Android puede retrasar las consultas en segundo plano para ahorrar batería. Si no te llegan avisos, desactiva la optimización de batería para GameAlerts.
- Las ofertas de Steam salen de la búsqueda de la tienda: se muestran las de mayor descuento entre los resultados que Steam devuelve en una consulta, no todo el catálogo.
- Si Steam o Epic cambian el formato de sus páginas o APIs, la app puede dejar de leerlas hasta que se actualice.

## Requisitos

- Android 8.0 (API 26) o superior.
- Permiso de notificaciones (Android 13 o superior) e Internet.

## Instalación

1. Descarga el archivo `.apk` de la última versión en la sección **Releases**.
2. Ábrelo en tu teléfono y permite instalar apps de orígenes desconocidos si Android lo pide.
3. Abre GameAlerts, acepta el permiso de notificaciones y sal de la app para que programe las consultas en segundo plano.

## Estructura del proyecto

```
app/src/main/kotlin/com/gamealerts/app/
├── SplashActivity.kt     Pantalla de inicio animada
├── MainActivity.kt       Pestañas Gratis / Ofertas / Historial
├── SettingsActivity.kt   Ajustes
├── GameWorker.kt         Consulta y notificaciones (WorkManager)
├── Programador.kt        Programación de consultas
├── Notificador.kt        Canales y notificaciones
├── EpicApi.kt            API de Epic Games
├── SteamApi.kt           Búsqueda y ofertas de Steam
├── EpicHistory.kt        Novedades de Epic
├── SteamHistory.kt       Novedades de Steam
├── OfertasHistory.kt     Ofertas ya vistas
├── Historial.kt          Registro de promociones
├── Reclamados.kt         Juegos marcados como reclamados
├── Ajustes.kt            Preferencias
├── MonitorState.kt       Estado guardado de las consultas
└── Ui.kt                 Utilidades de interfaz
```

## Compilar

El proyecto se compila con CodeAssist (tareas `assemble:app:debug` y `assemble:app:release`). Requiere compileSdk 36, minSdk 26 y la dependencia `androidx.work:work-runtime-ktx`.

> Los APK, los `.aab` y las llaves de firma (`*.jks`, `*.keystore`) están excluidos del repositorio por el `.gitignore`. Los APK se publican en **Releases**.
