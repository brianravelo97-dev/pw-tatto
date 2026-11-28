# MiAuto

App Android de uso personal que convierte el teléfono en una **pantalla tipo auto** mientras conduces: dock lateral con botones grandes, música, mensajes por app leídos en voz alta, mapas, teléfono, el asistente de voz **«Waton»** y apertura automática al conectar el Bluetooth del auto.

> Se instala a mano como APK. No está pensada para Google Play.

- **Lenguaje:** Kotlin + Jetpack Compose (Material 3), arquitectura MVVM simple
- **Android:** mínimo 10 (API 29), objetivo Android 15 (API 35)
- **Librerías:** solo oficiales y gratuitas de AndroidX

---

## 1. Abrir el proyecto en Android Studio

1. Instala **Android Studio** (gratis): https://developer.android.com/studio
2. Abre Android Studio → **Open** → elige la carpeta `miauto` (la que contiene `settings.gradle.kts`).
3. La primera vez descargará Gradle, el Android SDK 35 y las librerías. Tarda unos minutos; deja que termine (barra inferior).
4. Si pide instalar algún componente del SDK, acepta.

## 2. Generar el APK

**La forma más fácil: descargarlo de GitHub.** Cada vez que se suben cambios a la rama `claude/miauto-android`, GitHub compila el APK solo:

1. Entra al repositorio en GitHub → pestaña **Actions** → **MiAuto · compilar APK**.
2. Abre la ejecución más reciente con ✅ verde.
3. Abajo, en **Artifacts**, descarga **MiAuto-debug-apk** (es un .zip con `app-debug.apk` adentro).

**O compilarlo tú:**

**Desde Android Studio:** menú **Build → Build App Bundle(s) / APK(s) → Build APK(s)**. Al terminar aparece un aviso con el enlace **locate**.

**Desde una terminal** (dentro de la carpeta `miauto`):

```bash
./gradlew assembleDebug          # Mac / Linux
gradlew.bat assembleDebug        # Windows
```

El archivo queda en:

```
app/build/outputs/apk/debug/app-debug.apk
```

## 3. Instalar el APK en tu teléfono

**Opción A, por cable (recomendada):**
1. En el teléfono activa las *Opciones de desarrollador*: Ajustes → Acerca del teléfono → toca 7 veces "Número de compilación".
2. En Opciones de desarrollador activa **Depuración USB**.
3. Conecta el teléfono y, en Android Studio, presiona ▶ **Run**. Se instala y abre sola.

**Opción B, copiando el archivo:**
1. Copia `app-debug.apk` al teléfono (cable, Google Drive, Telegram a ti mismo, etc.).
2. Ábrelo desde el administrador de archivos.
3. Android pedirá permitir **"Instalar apps desconocidas"** para esa app: acéptalo e instala.

## 4. El asistente «Waton»

MiAuto escucha de fondo mientras está abierta (también detrás de Maps o con la pantalla atenuada) y solo reacciona cuando dices **«Waton»**.

| Dices | MiAuto hace |
| --- | --- |
| «Hola Waton» / «Waton, ¿estás?» | Responde «¡Hola, watonsito!» y escucha tu orden |
| «Waton, siguiente canción» / «cambia la música» / «anterior» / «pausa» / «dale play» | Controla el reproductor |
| «Waton, pon música de Los Prisioneros» / «busca canciones de…» | Busca y reproduce en Spotify (o YouTube Music) |
| «Waton, llama a Mamá» | Busca en tus favoritos y contactos y llama |
| «Waton, llévame a casa» / «vamos a la pega» / «llévame al Costanera Center» | Abre la navegación |
| «Waton, lee mis mensajes» / «repite» | Lee los últimos mensajes |
| «Para» / «no leas» / «silencio» / «basta» (sin decir Waton) | Corta la lectura en el acto |

- **Mensajes:** se leen solos apenas llegan (WhatsApp, Teams, SMS, Telegram).
- **Correos (Gmail, Outlook):** Waton avisa *«Waton, te llegó un correo de María. ¿Quieres que lo lea?»* y espera **«sí»** o **«no»** durante 8 segundos.
- **Botón naranja del micrófono** (abajo en el dock): habla sin decir «Waton».

Cómo funciona por dentro: **Vosk** (reconocimiento de voz de código abierto) escucha «Waton» y «para» **dentro del teléfono, sin internet**. Su modelo en español (~40 MB) va incluido en el APK. Para entender mejor nombres de canciones y contactos, la orden que sigue a «Hola Waton» se reconoce con el servicio de voz de Google del teléfono.

Mientras escucha, Android muestra una **notificación fija «MiAuto te escucha»** y el punto verde de micrófono: es obligatorio y significa que funciona.

## 5. Permisos que hay que activar

Abre MiAuto → **Ajustes** (abajo en la barra lateral) → sección **Permisos**. Cada uno tiene su explicación y un botón **Activar**.

| Permiso | Para qué sirve | Dónde se activa |
| --- | --- | --- |
| **Acceso a notificaciones** | Leer mensajes en voz alta y ver/controlar la música | Pantalla del sistema "Acceso a notificaciones" → activar MiAuto |
| **Micrófono** | Escuchar «Waton», tus órdenes y «para» | Ventana del sistema → Permitir (se pide al abrir la app) |
| **Contactos** | «Waton, llama a…» busca el número en tu agenda | Ventana del sistema → Permitir |
| **Bluetooth (dispositivos cercanos)** | Ver dispositivos emparejados y detectar el auto | Ventana del sistema → Permitir |
| **Mostrar sobre otras apps** | Que MiAuto se abra sola al conectar el auto | Pantalla del sistema → activar |
| **Notificaciones** | Aviso "Auto conectado" si no puede abrirse sola | Ventana del sistema → Permitir |
| **Llamadas directas** | Llamar a favoritos con un toque | Ventana del sistema → Permitir |

### ⚠️ Importante en Android 13 o superior ("ajustes restringidos")

Como MiAuto se instala desde un APK y no desde Play Store, Android bloquea al principio el **Acceso a notificaciones**: el interruptor aparece gris o muestra "Ajuste restringido". Para desbloquearlo:

1. Ajustes del teléfono → **Apps** → **MiAuto**.
2. Toca el menú **⋮** (arriba a la derecha) → **Permitir ajustes restringidos**.
3. Vuelve a MiAuto → Ajustes → Acceso a notificaciones → Activar.

(Si no ves la opción en el menú, primero intenta activar el permiso una vez; después aparece.)

### Voz en español
La lectura usa el motor de voz del teléfono (normalmente "Servicios de voz de Google"). Si en Ajustes de MiAuto dice *"Falta la voz en español"*: Ajustes del teléfono → **Texto a voz** → motor de Google → **Instalar datos de voz** → Español.

## 6. Cómo probar cada función

| Función | Cómo probarla |
| --- | --- |
| **Pantalla principal** | Abre MiAuto: se pone en horizontal, tema oscuro, sin barras del sistema y la pantalla no se apaga. Arriba se ven reloj, batería y Bluetooth. |
| **Música** | Activa el acceso a notificaciones, reproduce algo en Spotify o YouTube Music y vuelve a MiAuto → Música. Deben aparecer carátula, título y artista; prueba anterior / play-pausa / siguiente. Los botones Spotify, YouTube Music y YouTube abren cada app (si no está instalada, ofrece instalarla). |
| **Mensajes en voz alta** | Pídele a alguien que te escriba por WhatsApp, Teams, Telegram o SMS. Debe aparecer en su pestaña y leerse: *"Mensaje de Ana por WhatsApp: ¿a qué hora llegas?"*. Arriba aparece el aviso "Leyendo…" con el botón Detener. Di **«para»** mientras lee: debe callarse. Si suena música, baja el volumen mientras habla. |
| **Correos** | Envíate un correo a Gmail u Outlook: Waton pregunta si quieres que lo lea; responde «sí» o «no». |
| **Waton** | Con MiAuto abierta, di «Hola Waton» → responde «¡Hola, watonsito!» y aparece el panel "Te escucho…". Di «siguiente canción». Prueba también «Waton, llama a» un favorito y «Waton, llévame a casa». |
| **Probar voz** | Ajustes → Lectura de mensajes → **Probar voz**. |
| **Mapas** | Ajustes → Mapas: escribe Casa y Trabajo → Guardar. En Mapas (o en Inicio) toca Casa: se abre Google Maps o Waze navegando directo. |
| **Teléfono** | Ajustes → Teléfono: agrega hasta 3 favoritos → Guardar. En Teléfono, toca uno para llamar (la primera vez pide permiso). "Abrir marcador" abre el teclado del teléfono. |
| **Bluetooth del auto** | Ajustes → Bluetooth del auto → Mostrar dispositivos emparejados → elige el del auto y deja activo "Abrir MiAuto al conectarse". Cierra MiAuto, apaga y prende el Bluetooth del auto (o del parlante elegido): MiAuto debe abrirse sola. Sin el permiso "Mostrar sobre otras apps" aparece una notificación para abrirla. |

## 7. Estructura del código

```
app/src/main/java/com/miauto/app/
├── MiAutoApp.kt            Application + contenedor de dependencias
├── MainActivity.kt         Pantalla completa, horizontal, siempre encendida
├── ui/                     Pantallas Compose y sus ViewModels
│   ├── navegacion/         Barra lateral y estructura general
│   ├── componentes/        Botones grandes, barra de estado, avisos de permiso
│   ├── inicio/ musica/ mensajes/ mapas/ telefono/ ajustes/
│   └── theme/              Colores y tipografía
├── services/               Lector de notificaciones, voz (TTS), receptor Bluetooth, servicio de micrófono
│   └── voz/                Asistente Waton: Vosk, reconocedor de Google, intérprete de órdenes, contactos
├── data/                   DataStore, mensajes, reproductor activo, modelos
└── util/                   Permisos, apertura de otras apps, batería y Bluetooth
```

### Google Maps flotante sobre MiAuto

Google Maps y Waze no se pueden mostrar *dentro* de otra app. Lo que hace MiAuto: al pedir una ruta abre la navegación y, a los 5 segundos, **vuelve sola al frente**; Google Maps queda en una **ventana flotante** (imagen en imagen) con las indicaciones. Para que funcione:

1. Permiso **"Mostrar sobre otras apps"** activado para MiAuto (Ajustes → Permisos).
2. En el teléfono: Ajustes → Apps → **Google Maps** → **Imagen en imagen** → Permitir.

Waze no tiene ventana flotante; con Waze hay que volver a MiAuto a mano.

## 8. Limitaciones conocidas

- **Apertura automática:** depende del permiso "Mostrar sobre otras apps". Algunos fabricantes (Xiaomi, Huawei, Oppo) además exigen permitir el **inicio automático** o desactivar la **optimización de batería** para MiAuto en sus ajustes.
- **Mensajes:** solo se leen los que llegan como notificación. Si silencias un chat en WhatsApp y no genera notificación, MiAuto no lo verá.
- **Waton con ruido:** con ventanas abiertas o música muy fuerte puede no oír «Waton» a la primera. El modelo sin internet es "pequeño": entiende bien órdenes cortas; para nombres raros conviene decir «Hola Waton», esperar la respuesta y decir la orden.
- **Batería:** escuchar de forma continua consume batería; conviene tener el teléfono cargando en el auto.
- **Waton solo escucha con MiAuto abierta.** Android no permite empezar a usar el micrófono desde segundo plano.
- **Carátula:** algunas apps no comparten la imagen del álbum; en ese caso se muestra un ícono de música.
- **Seguridad:** úsala con el teléfono en un soporte. Interactúa lo mínimo mientras conduces.

## 9. Ideas para la próxima versión

- **Responder por voz:** «Waton, respóndele que voy en camino», usando la respuesta rápida de la notificación (RemoteInput), con confirmación antes de enviar.
- **Palabra de activación entrenada** para «Waton» (más precisa con ruido).
- **Modo noche automático:** bajar aún más el brillo y los contrastes según la hora o el sensor de luz.
- **Widgets:** widget de pantalla de inicio (Glance) para abrir MiAuto o ir a Casa con un toque.
- **Anunciar llamadas entrantes** en voz alta y contestarlas con un botón gigante.
- **Velocímetro** con GPS y límites de velocidad.
- **Cerrar sola** al desconectarse del auto y volver a la pantalla de inicio del teléfono.
- **Lista de contactos que se leen** (por ejemplo, solo familia) y modo "no molestar" durante la navegación.
- **Más destinos guardados** además de Casa y Trabajo.
