# Telegram Admin

Aplicación Android nativa (Kotlin + MVVM) para administrar un **bot de Telegram** propio mediante la [API oficial de Bots de Telegram](https://core.telegram.org/bots/api). Permite enviar mensajes a chats/grupos/canales donde el bot esté autorizado, configurar respuestas automáticas basadas en reglas y llevar un registro de toda la actividad.

> ⚠️ **Importante — alcance del proyecto**
> Esta app se conecta **exclusivamente mediante la Bot API oficial de Telegram**, usando un token generado con [@BotFather](https://t.me/BotFather). No automatiza cuentas de usuario personales, no usa la API de cliente (MTProto) ni ningún método no oficial. El bot solo puede actuar en los chats, grupos o canales donde **tú lo agregues y le des permisos explícitamente**, tal como lo exigen los [Términos de Servicio de Telegram](https://core.telegram.org/api/terms) para bots.

## Funcionalidades

- **Conexión oficial**: autenticación mediante token de Bot API (`getMe`), guardado de forma cifrada en el dispositivo (`EncryptedSharedPreferences`).
- **Recepción de mensajes**: long polling contra `getUpdates`, ejecutado en un servicio en primer plano con notificación persistente, más un `WorkManager` de respaldo.
- **Envío de mensajes**: a cualquier chat, grupo o canal donde el bot tenga permisos (`sendMessage`).
- **Reglas de respuesta automática**: definidas por el usuario (texto disparador, tipo de coincidencia — contiene / igual a / empieza con —, respuesta, chats a los que aplica, activar/desactivar).
- **Panel de administración**: pantallas de Dashboard, Reglas e Historial.
- **Historial de actividad**: mensajes entrantes/salientes, reglas disparadas y errores, guardados localmente con Room.
- **Importar / exportar configuración**: las reglas se pueden exportar/importar como JSON (sin incluir el token del bot) usando el selector de archivos del sistema (Storage Access Framework).

## Motor inteligente (engine/)

El procesamiento de cada mensaje entrante pasa por un pequeño motor de
estados, independiente de Retrofit/Room, ubicado en
`data/.../engine/`:

- **StateDetector**: detecta y expone (`StateFlow`) el estado actual del
  proceso (`Idle`, `Connecting`, `Connected`, `Polling`,
  `EvaluatingRules`, `Error`).
- **ConfigurationManager**: carga y guarda la configuración dinámica del
  motor (intervalo de polling, tamaño del historial, si se corta en la
  primera regla que coincide), combinando `EncryptedSharedPreferences`
  para el token/auto-respuesta con un `DataStore` propio para el resto.
- **DecisionEngine**: analiza las reglas activas contra un mensaje y
  decide sin efectos secundarios (`Reply`, `Ignore` o `Blocked`).
- **WorkflowManager**: orquesta los tres anteriores para cada mensaje
  entrante y delega en `ActivityLogger`.
- **ActivityLogger**: registra cambios de estado, decisiones y pasos del
  flujo, apoyándose en el `AppLogger`/Room ya existentes para no duplicar
  almacenamiento.

`TelegramRepository` sigue siendo el único componente que habla con la
Bot API; el motor solo decide qué hacer, nunca envía la respuesta él
mismo.

## Arquitectura

Patrón **MVVM** con separación estricta de capas:

```
ui/            Activities, Fragments y ViewModels (una carpeta por pantalla)
data/
  local/       Room: entidades, DAOs y AppDatabase
  remote/      Retrofit: servicio de la Bot API y modelos de red
  repository/  TelegramRepository: única fuente de verdad para la UI
worker/        WorkManager (polling de respaldo) y servicio en primer plano
util/          Logger, almacenamiento seguro del token, import/export de config
```

- **View (Fragments)** solo observan `LiveData`/`Flow` expuesto por el ViewModel y delegan eventos de usuario.
- **ViewModel** no conoce Retrofit ni Room directamente: siempre pasa por `TelegramRepository`.
- **Repository** combina red (Retrofit) y almacenamiento local (Room) y contiene el motor de reglas.
- **Room** persiste reglas, historial de actividad y chats autorizados.

## Stack técnico

| Componente | Tecnología |
|---|---|
| Lenguaje | Kotlin |
| UI | Material Design 3 + View Binding |
| Arquitectura | MVVM, Repository pattern |
| Red | Retrofit2 + OkHttp + Gson |
| Persistencia | Room |
| Configuración | DataStore / EncryptedSharedPreferences |
| Concurrencia | Kotlin Coroutines |
| Tareas en segundo plano | WorkManager + Foreground Service |
| SDK mínimo | 29 (Android 10) |
| SDK objetivo | 34 |

## Nota sobre el Gradle Wrapper

Este proyecto no incluye el binario `gradle/wrapper/gradle-wrapper.jar` (no se puede generar sin acceso a red). Al abrir la carpeta en **Android Studio, este la detecta automáticamente y ofrece regenerarlo** (o lo hace solo al sincronizar). Si prefieres la línea de comandos y tienes Gradle instalado, ejecuta una vez:

```bash
gradle wrapper --gradle-version 8.7
```

Esto genera el `.jar` correcto sin tocar el resto de la configuración. GitHub Actions no se ve afectado si usas `actions/setup-java` junto con `gradle/actions/setup-gradle`, pero el workflow incluido asume que `gradlew` ya tiene su wrapper — genera el jar y súbelo al repo antes del primer push, o cambia el step de build por `gradle assembleDebug` usando la acción `gradle/actions/setup-gradle`.

## Requisitos previos

- Android Studio Koala (o superior)
- JDK 17
- Un bot de Telegram creado con [@BotFather](https://t.me/BotFather) (comando `/newbot`), que te entrega un **token**

## Cómo compilar y ejecutar

1. Clona el repositorio y ábrelo en Android Studio.
2. Deja que Gradle sincronice las dependencias.
3. Ejecuta la app en un emulador o dispositivo con Android 10+.
4. Dentro de la app, en la pestaña **Panel**, pega el token de tu bot y presiona **Conectar**.
5. Agrega el bot a los chats, grupos o canales donde quieras usarlo (como administrador si necesitas que lea mensajes de un grupo, según la [política de privacidad de bots](https://core.telegram.org/bots/features#privacy-mode)).
6. Ve a la pestaña **Reglas** para crear respuestas automáticas.

También puedes compilar desde la línea de comandos:

```bash
./gradlew assembleDebug
```

El APK resultante queda en `app/build/outputs/apk/debug/`.

## Estructura del proyecto

```
telegram-admin/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/telegramadmin/
│       │   ├── TelegramAdminApp.kt
│       │   ├── data/
│       │   │   ├── local/          # Room: entidades, DAOs, AppDatabase
│       │   │   ├── remote/         # Retrofit: TelegramApiService, modelos
│       │   │   └── repository/     # TelegramRepository
│       │   ├── ui/
│       │   │   ├── main/           # MainActivity, Dashboard
│       │   │   ├── rules/          # Panel de reglas
│       │   │   ├── history/        # Historial de actividad
│       │   │   └── common/         # ViewModelFactory
│       │   ├── worker/             # WorkManager + Foreground Service
│       │   └── util/               # Logger, SecurePrefs, ConfigExporter
│       └── res/                    # Layouts, strings, temas, íconos
├── .github/workflows/android-build.yml
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Integración continua (GitHub Actions)

El workflow [`android-build.yml`](.github/workflows/android-build.yml) se ejecuta en cada `push` y `pull_request` sobre `main`:

1. Compila el proyecto (`assembleDebug`).
2. Ejecuta las pruebas unitarias y el `lint`.
3. Genera el APK de debug.
4. Publica el APK como **artefacto descargable** de la ejecución del workflow.

## Seguridad y privacidad

- El token del bot se guarda cifrado (`EncryptedSharedPreferences`, AES-256) y nunca se registra en los logs.
- Los logs de red (OkHttp) usan nivel `BASIC`, sin exponer el contenido de las peticiones.
- El archivo de configuración exportado **no incluye el token**, solo las reglas.
- La app únicamente solicita permiso de Internet, estado de red y notificaciones — no requiere Accesibilidad, SMS ni permisos invasivos.

## Licencia

Este proyecto se entrega como base de partida para uso y modificación del usuario.
