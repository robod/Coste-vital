# Checklist de publicación de CosteVital

Pasos manuales para publicar en Google Play. Nada de esto se hace desde el repositorio.

## 1. Alta de la app y producto Pro

1. Crea la app en **Google Play Console** con el paquete `com.costevital.app`.
2. Sube un primer **AAB** a una pista de pruebas (por ejemplo, *Pruebas internas* o *Pruebas cerradas*).
3. Ve a **Monetizar → Productos → Productos de pago único** y crea el producto:
   - ID: `pro_lifetime` (debe coincidir con `PRO_PRODUCT_ID`).
   - Nombre: CosteVital Pro.
   - Precio: el que elijas (Google Play devuelve el precio formateado a la app).
4. Actívalo. El precio solo aparece en el Paywall cuando el producto está activo y la app se instaló desde Play.

> Importante: la facturación de Google Play no funciona en un APK instalado a mano. La app debe
> instalarse desde una pista de pruebas de Play Console con la misma cuenta que la prueba.

## 2. Probar la compra (licencia cerrada)

1. En **Configuración → Licencias** (o *Pruebas de licencia*), añade tu correo como tester.
2. Añade los correos de prueba a la pista de pruebas cerrada y comparte el enlace de participación.
3. Instala desde Play Store con la cuenta tester. En el Paywall debe verse el precio que
   devuelve Google Play.
4. Prueba estos casos:
   - Compra completada: Pro se activa y el widget muestra el importe.
   - Cancelar el pago: vuelve el mensaje de error y sigue en gratis.
   - Reinstalar o borrar datos y pulsar **Ajustes → Restaurar compras**: Pro se recupera.
   - Compra pendiente (método de pago lento): `acknowledgePurchase` se ejecuta cuando pasa a pagada.
   - Compra de prueba: las compras de testers con licencia cerrada se reconocen igual.
5. En **Pedidos** de Play Console puedes cancelar/reembolsar una compra de prueba.
   La app vuelve a gratis tras la siguiente consulta de compras o al restaurar.

## 3. Firma y AAB

1. Crea un keystore de subida (guárdalo fuera del repositorio y haz copia de seguridad):
   ```bash
   keytool -genkeypair -v -keystore upload-keystore.jks -alias upload \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Crea `keystore.properties` en la raíz del repo (está ignorado por git):
   ```properties
   storeFile=ruta/a/upload-keystore.jks
   storePassword=***
   keyAlias=upload
   keyPassword=***
   ```
   También se aceptan las variables de entorno `RELEASE_KEYSTORE_FILE`,
   `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` y `RELEASE_KEY_PASSWORD`.
   La ruta de `storeFile` se interpreta desde la raíz del repo.
3. Genera el AAB firmado:
   ```bash
   ./gradlew bundleRelease
   ```
   Salida: `app/build/outputs/bundle/release/app-release.aab`.
   Sin keystore configurado, el AAB se genera pero **sin firmar** y Play Console lo rechazará.
4. Opcional: genera también un APK universal firmado para comprobar la firma:
   ```bash
   ./gradlew assembleRelease
   keytool -printcert -jarfile app/build/outputs/apk/release/app-release.apk
   ```
5. Verifica que el AAB está ofuscado (R8) y que no contiene datos de depuración.

## 4. Subida y revisión final

1. Sube `app-release.aab` a la pista de pruebas internas y revisa que no haya errores de
   tamaño/permisos.
2. Revisa en Play Console:
   - **Contenido de la app → Política de privacidad**: la app es local, sin backend ni cuentas.
   - **Seguridad de los datos**: indica que no se recogen ni comparten datos.
   - **Permisos**: solo `POST_NOTIFICATIONS` (notificaciones locales).
3. Completa la ficha de la tienda (texto, capturas, icono) y envía a revisión.

## Notas técnicas

- En **debug** se usa `FakeBillingManager` (sin cargos) y el botón de prueba de notificación.
- En **release** se usa siempre `PlayBillingManager`; el interruptor Pro de prueba no se muestra.
- El widget `SavedAmountWidget` solo se actualiza al arrancar/refrescar: registra un ahorro,
  cambia la moneda en Ajustes o cambia el estado Pro para verlo actualizado.
