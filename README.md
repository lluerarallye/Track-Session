# TRACK SESSION v0.2.0 — prueba Chromaprint + AcoustID

## Qué hace esta versión
- Captura 20 segundos de audio del micrófono en cada ciclo.
- Guarda el fragmento WAV temporalmente en caché.
- Calcula una huella con Chromaprint mediante fpcalc-android.
- Consulta AcoustID y muestra título, artista y puntuación.
- Guarda resultados en el historial local.
- El audio no se conserva: se elimina el WAV tras cada consulta.
- La escucha se mantiene mediante un servicio de primer plano Android.

## Configuración necesaria
1. Registra una aplicación en https://acoustid.org/new_application (o desde tu cuenta AcoustID).
2. Copia la Application API Key.
3. Abre TRACK SESSION, pega la clave y pulsa GUARDAR CLAVES.
4. La User API Key se puede dejar vacía para la prueba en diciembre de 2026. La documentación indica que será obligatoria para búsquedas desde el 1 de enero de 2027; añade también esa clave en la pantalla.
5. Concede permiso de micrófono y notificaciones. Pulsa INICIAR PRUEBA.

## Importante: condiciones y limitaciones
- AcoustID indica que su servicio gratuito es solo para uso no comercial. Para uso comercial hay que contactar/registrarse en AcoustID Biz. Esta build es para evaluar técnicamente, no autoriza uso profesional/comercial.
- El servicio limita aproximadamente a 3 peticiones por segundo por usuario; esta app consulta una vez cada 20 segundos.
- Chromaprint/AcoustID no garantiza reconocimiento de fragmentos cortos, mezclas, transiciones, mashups, versiones remezcladas ni música muy procesada.
- La dependencia fpcalc-android usa Chromaprint 1.4.3 y FFmpeg 3.3.6 según su README. La app necesita descargar la dependencia desde JitPack durante la sincronización de Gradle.
- El nombre de clase de fpcalc se resuelve por reflexión para tolerar variantes del paquete del wrapper. Si no se encuentra, la app mostrará el error en el historial/status y habrá que ajustar el nombre de clase tras validar el artefacto.
- Esta entrega es código fuente; no es un APK compilado ni probado en un Samsung real.

## Compilar
Abrir en Android Studio, sincronizar Gradle y ejecutar en un móvil Android físico.
