# 🧊 MiNevera

**Tu nevera organizada, 100 % local y sin cuentas ni servidores.**

MiNevera es una app Android (Kotlin + Jetpack Compose) para llevar el control de lo que guardas en la nevera: añades cada alimento con su foto opcional, tipo, estado (abierto/cerrado), si está cocinado, fecha de caducidad y una descripción; la app te avisa **1 o 2 días antes** de que se ponga malo y te ayuda a saber **cuánto dura, qué consideraciones tener y cómo aprovecharlo**.

Para las recomendaciones de conservación y aprovechamiento, MiNevera **no se conecta a Internet**: te prepara un prompt para que se lo envíes tú manualmente a ChatGPT, pegas la respuesta y la app interpreta el bloque JSON. La app no tiene el permiso `INTERNET`.

---

## 🌱 Nuestra iniciativa: reducir el desperdicio de alimentos por caducidad

MiNevera nace con la iniciativa de **reducir el desperdicio de alimentos por caducidad**. Demasiadas veces tiramos comida que todavía estaba en buen estado simplemente porque se nos olvidó que estaba en la nevera o no sabíamos cuánto tiempo aguantaba.

Por eso la app:

- **Te avisa antes de que sea tarde**: notificaciones locales 1 o 2 días antes de la fecha de caducidad (real o estimada), para que te dé tiempo a consumirlo.
- **Te ayuda a aprovecharlo**: duración en la nevera, consideraciones de conservación e ideas concretas para combinarlo o cocinarlo antes de que se estropee.
- **Pone orden en la nevera**: lo que antes caduca aparece primero, para que lo uses a tiempo.
- **Respeta tu privacidad**: todo funciona en tu teléfono, sin cuentas, sin servidores y sin anuncios.

Cada alimento que se consume a tiempo es uno menos que acaba en la basura.

---

## ✨ Funciones

- **Nevera visual**: cabecera con el interior a **4 °C**, bandejas de cristal con capacidad para 3 alimentos cada una (cuadraditos con foto o emoji del tipo de alimento e insignia de días restantes), cajón de verduras decorativo y botón flotante **Añadir alimento**.
- **Orden inteligente**: primero lo que antes caduca; lo que no tiene fecha, al final.
- **Ficha de alimento**:
  - nombre, tipo (12 categorías), abierto/cerrado, cocinado/crudo, fecha de caducidad opcional, descripción y foto opcional (cámara o galería, sin permiso de cámara).
  - cualquier campo no completado se muestra como **«sin especificar»**.
- **Asistente ChatGPT integrado (manual)**:
  - genera un prompt en español con los datos del alimento y las instrucciones de formato;
  - permite **copiar**, **compartir**, **abrir ChatGPT** o pegar la respuesta directamente;
  - interpreta la respuesta de forma tolerante (marcas, bloques markdown, claves en español/inglés, listas como texto, etc.).
- **Duración, consideraciones y aprovechamiento**: se guardan en la ficha del alimento junto con posibles alertas.
- **Avisos locales de caducidad**:
  - notificación 1 o 2 días antes (configurable, por defecto 2);
  - si no indicas fecha de caducidad, se usa la duración estimada por ChatGPT a partir de la fecha en que añadiste el alimento;
  - comprobación periódica con WorkManager (cada 12 h), al abrir la app y al modificar alimentos;
  - como máximo un aviso por alimento y día, y aviso también el propio día de caducidad.
- **Ajustes**: activar/desactivar avisos, elegir antelación (1 o 2 días), probar notificación, activar notificaciones del sistema, borrar todos los alimentos.
- **Todo en español**, interfaz clara y sin dependencias de servicios en la nube.

---

## 🔒 Privacidad

- **Sin permiso `INTERNET`**: la app no puede enviar ni recibir datos por la red.
- Los alimentos, las fotos y los ajustes se guardan **solo en tu teléfono**:
  - `filesDir/nevera.json` (datos en JSON);
  - `filesDir/fotos/` (fotos procesadas).
- El envío del prompt a ChatGPT lo haces tú manualmente desde la app de ChatGPT o el navegador que elijas. MiNevera se abre con ese fin, pero no envía nada por ti.
- Al desinstalar la app se borran todos los datos.

---

## 📱 Uso paso a paso

1. **Añadir alimento**: pulsa el botón flotante de la nevera (esquina inferior derecha).
   - Rellena lo que quieras; lo que dejes vacío quedará como «sin especificar».
   - La foto es opcional (cámara o galería). Se redimensiona a un máximo de 1080 px y se guarda en JPEG.
2. **Guardar** te lleva a la pantalla del **prompt para ChatGPT**:
   - Pulsa **Copiar prompt** y **Abrir ChatGPT**, pega el prompt y envíalo.
   - Copia la respuesta completa de ChatGPT y pégala en MiNevera (**Pegar**), o pulsa **Compartir** para enviarla a otra app.
   - Pulsa **Interpretar y guardar**. Si la respuesta no es válida, la app explica el motivo sin perder lo escrito.
   - También puedes pulsar **Omitir por ahora**: el alimento se guarda sin información de ChatGPT y podrás pedirla más tarde desde su ficha.
3. **Ficha del alimento**: pulsa cualquier cuadradito de la nevera para ver:
   - duración estimada, días que le quedan, consideraciones, ideas de aprovechamiento y alertas;
   - acciones: **editar**, **me lo he comido** (elimina el alimento), **eliminar**, **pedir/actualizar información con ChatGPT**.
4. **Avisos**: activa las notificaciones cuando la app te lo pida (Android 13+). En **Ajustes** puedes elegir avisarte con 1 o 2 días de antelación y enviarte una notificación de prueba.

---

## 🤖 Formato de la respuesta de ChatGPT

El prompt pide a ChatGPT que responda **únicamente** con un bloque entre marcas:

```json
===MINAVERA_JSON===
{
  "duracion": "5-7 días",
  "dias_estimados": 5,
  "consideraciones": "Guardar en un recipiente cerrado en la zona menos fría de la nevera...",
  "aprovechamiento": [
    "Idea 1 para aprovecharlo o con qué combinarlo",
    "Idea 2",
    "Idea 3"
  ],
  "alertas": [
    "Aviso importante si existe (alérgenos, no recalentar, señales de que está malo)"
  ]
}
===FIN_MINAVERA_JSON===
```

- `duracion`: texto breve con la duración en la nevera.
- `dias_estimados`: entero de días que dura en la nevera, o `null`. Si no indicas fecha de caducidad en el formulario, la app usa `fecha de añadido + dias_estimados` para calcular la fecha de aviso. Si faltara el número pero apareciera en `duracion` algo como «5-7 días» o «2 semanas», se toma el límite inferior.
- `consideraciones`: texto con consejos de conservación y seguridad.
- `aprovechamiento`: lista de 2 a 4 ideas.
- `alertas`: lista (puede ir vacía).

El intérprete de MiNevera es tolerante: acepta las marcas, bloques de código markdown, un objeto JSON rodeado de texto, comillas tipográficas, comas finales, claves en español o inglés (con o sin acentos), listas escritas como texto con viñetas y `dias_estimados` como número o texto.

---

## 🛠️ Arquitectura

```
app/src/main/java/com/minevera/app/
├── MainActivity.kt            # Punto de entrada, pide permiso de notificaciones (Android 13+)
├── MiNeveraApp.kt             # Application: crea el repositorio, canal y programación de avisos
├── data/
│   ├── Modelos.kt             # Alimento, InfoChatGPT, Ajustes, TipoAlimento, cálculo de caducidad
│   ├── PromptChatGPT.kt       # Constructor del prompt + parser tolerante de la respuesta
│   ├── Repositorio.kt         # Persistencia JSON (filesDir), StateFlow y revisión de avisos
│   ├── Imagenes.kt            # Procesado de fotos (EXIF, redimensionado, JPEG) y borrado
│   ├── Notificaciones.kt      # Canal, permiso y notificaciones de caducidad
│   └── AvisoWorker.kt         # CoroutineWorker periódico de WorkManager
└── ui/
    ├── MiNeveraNav.kt         # Navegación (Navigation Compose)
    ├── PantallaNevera.kt      # Nevera visual con bandejas
    ├── PantallaAnadir.kt      # Formulario de alimento (alta y edición)
    ├── PantallaChatGPT.kt     # Prompt, pegado e interpretación de la respuesta
    ├── PantallaDetalle.kt     # Ficha del alimento
    ├── PantallaAjustes.kt     # Ajustes y datos
    ├── Componentes.kt         # Tarjetas, chips, bandejas, barras, etc.
    └── Tema.kt                # Colores y tema Material 3 en tonos fríos
```

- **Stack**: Kotlin 2.0.21, Jetpack Compose (BOM 2024.10.01, Material 3), Navigation Compose, WorkManager, Coil, kotlinx-serialization, ExifInterface.
- **SDK**: `minSdk 26` (Android 8.0), `targetSdk`/`compileSdk 35` (Android 15).
- **Persistencia**: un único archivo JSON (`nevera.json`) y fotos en `filesDir/fotos/`. El repositorio expone `StateFlow<EstadoNevera>` que consumen las pantallas.
- **Avisos**: `AvisoWorker` (WorkManager periódico cada 12 h con 2 h de flexibilidad y retraso inicial de 6 h) + revisión inmediata al abrir la app o cambiar alimentos. Solo se notifica si el alimento entra en la ventana `0..diasAviso` días restantes y no se avisó ya ese mismo día.

### Permisos

- `POST_NOTIFICATIONS` (Android 13+): para los avisos de caducidad.
- `RECEIVE_BOOT_COMPLETED`: lo usa WorkManager para reprogramar el trabajo tras reiniciar.
- **No se declara `INTERNET`** (puedes comprobarlo en `app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`).

---

## 🚀 Compilar y ejecutar

Requisitos: JDK 17, Android SDK con plataforma 35 y build-tools. No hace falta Android Studio, aunque el proyecto se abre directamente en él.

```bash
# Windows
gradlew.bat :app:assembleDebug

# Linux / macOS
./gradlew :app:assembleDebug
```

El APK de depuración queda en `app/build/outputs/apk/debug/app-debug.apk`.

Para instalar en un emulador o dispositivo conectado por ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Tests unitarios (parser del prompt y de la respuesta de ChatGPT):

```bash
gradlew.bat :app:testDebugUnitTest
```

El informe queda en `app/build/reports/tests/testDebugUnitTest/index.html`.

> `local.properties` no se incluye en el repositorio: Android Studio lo crea solo, o puedes definir `ANDROID_HOME` en tu entorno.

---

## ⚠️ Limitaciones y notas

- Es una **versión 1.0.0** orientada a uso personal. La duración y las recomendaciones que da ChatGPT son orientativas; ante cualquier duda sobre seguridad alimentaria, prima siempre la fecha del envase y tu criterio.
- Los avisos dependen de que el sistema no restrinja el trabajo en segundo plano de la app (algunos fabricantes son agresivos con la batería). La app también comprueba los avisos cada vez que la abres.
- Las notificaciones de caducidad solo se muestran una vez al día por alimento, aunque el alimento siga en la nevera.
- No hay copia de seguridad automática ni sincronización entre dispositivos (por diseño, todo es local).

---

## 📄 Licencia

MiNevera es software libre y de código abierto, publicado bajo la **GNU General Public License v3.0**. Consulta el archivo [LICENSE](LICENSE).
