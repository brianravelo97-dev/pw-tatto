# MiAuto

App Android de uso personal que convierte el teléfono en una **pantalla tipo auto** mientras conduces: barra lateral con botones grandes, música, mensajes leídos en voz alta, mapas, teléfono y apertura automática al conectar el Bluetooth del auto.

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

## 4. Permisos que hay que activar

Abre MiAuto → **Ajustes** (abajo en la barra lateral) → sección **Permisos**. Cada uno tiene su explicación y un botón **Activar**.

| Permiso | Para qué sirve | Dónde se activa |
| --- | --- | --- |
| **Acceso a notificaciones** | Leer mensajes en voz alta y ver/controlar la música | Pantalla del sistema "Acceso a notificaciones" → activar MiAuto |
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

## 5. Cómo probar cada función

| Función | Cómo probarla |
| --- | --- |
| **Pantalla principal** | Abre MiAuto: se pone en horizontal, tema oscuro, sin barras del sistema y la pantalla no se apaga. Arriba se ven reloj, batería y Bluetooth. |
| **Música** | Activa el acceso a notificaciones, reproduce algo en Spotify o YouTube Music y vuelve a MiAuto → Música. Deben aparecer carátula, título y artista; prueba anterior / play-pausa / siguiente. Los botones Spotify, YouTube Music y YouTube abren cada app (si no está instalada, ofrece instalarla). |
| **Mensajes en voz alta** | Pídele a alguien que te escriba por WhatsApp, Telegram o SMS (o mándate un SMS). Debe aparecer en Mensajes y leerse: *"Mensaje de Ana: ¿a qué hora llegas?"*. Si suena música, baja el volumen mientras habla. Toca un mensaje para volver a escucharlo. Desactiva la lectura con el interruptor o elige qué apps se leen en Ajustes. |
| **Probar voz** | Ajustes → Lectura de mensajes → **Probar voz**. |
| **Mapas** | Ajustes → Mapas: escribe Casa y Trabajo → Guardar. En Mapas (o en Inicio) toca Casa: se abre Google Maps o Waze navegando directo. |
| **Teléfono** | Ajustes → Teléfono: agrega hasta 3 favoritos → Guardar. En Teléfono, toca uno para llamar (la primera vez pide permiso). "Abrir marcador" abre el teclado del teléfono. |
| **Bluetooth del auto** | Ajustes → Bluetooth del auto → Mostrar dispositivos emparejados → elige el del auto y deja activo "Abrir MiAuto al conectarse". Cierra MiAuto, apaga y prende el Bluetooth del auto (o del parlante elegido): MiAuto debe abrirse sola. Sin el permiso "Mostrar sobre otras apps" aparece una notificación para abrirla. |

## 6. Estructura del código

```
app/src/main/java/com/miauto/app/
├── MiAutoApp.kt            Application + contenedor de dependencias
├── MainActivity.kt         Pantalla completa, horizontal, siempre encendida
├── ui/                     Pantallas Compose y sus ViewModels
│   ├── navegacion/         Barra lateral y estructura general
│   ├── componentes/        Botones grandes, barra de estado, avisos de permiso
│   ├── inicio/ musica/ mensajes/ mapas/ telefono/ ajustes/
│   └── theme/              Colores y tipografía
├── services/               Lector de notificaciones, voz (TTS), receptor Bluetooth
├── data/                   DataStore, mensajes, reproductor activo, modelos
└── util/                   Permisos, apertura de otras apps, batería y Bluetooth
```

## 7. Limitaciones conocidas

- **Apertura automática:** depende del permiso "Mostrar sobre otras apps". Algunos fabricantes (Xiaomi, Huawei, Oppo) además exigen permitir el **inicio automático** o desactivar la **optimización de batería** para MiAuto en sus ajustes.
- **Mensajes:** solo se leen los que llegan como notificación. Si silencias un chat en WhatsApp y no genera notificación, MiAuto no lo verá.
- **Carátula:** algunas apps no comparten la imagen del álbum; en ese caso se muestra un ícono de música.
- **Seguridad:** úsala con el teléfono en un soporte. Interactúa lo mínimo mientras conduces.

## 8. Ideas para la versión 2

- **Responder por voz:** dictar una respuesta y enviarla usando las acciones de respuesta rápida de la notificación (RemoteInput), con confirmación hablada antes de enviar.
- **Comandos de voz:** "llamar a mamá", "ir a casa", "siguiente canción", con el reconocimiento de voz del teléfono.
- **Modo noche automático:** bajar aún más el brillo y los contrastes según la hora o el sensor de luz.
- **Widgets:** widget de pantalla de inicio (Glance) para abrir MiAuto o ir a Casa con un toque.
- **Anunciar llamadas entrantes** en voz alta y contestarlas con un botón gigante.
- **Velocímetro** con GPS y límites de velocidad.
- **Cerrar sola** al desconectarse del auto y volver a la pantalla de inicio del teléfono.
- **Lista de contactos que se leen** (por ejemplo, solo familia) y modo "no molestar" durante la navegación.
- **Más destinos guardados** además de Casa y Trabajo.
