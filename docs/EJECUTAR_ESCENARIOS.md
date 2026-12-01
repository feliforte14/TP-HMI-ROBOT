# Ejecutar los escenarios de RondaGo con la app, el gateway y MuJoCo

Esta guía explica cómo correr los cinco escenarios de la consigna de forma
automatizada: la app Android ejecuta las acciones desde su interfaz, el
**gateway** es la única fuente de estado (el controlador), y el **visor de
MuJoCo** muestra al Go2 siguiendo ese estado.

> **Estado de validación**
>
> | Escenario | Estado |
> |---|---|
> | 1. Misión normal | Validado: prueba de la app (Compose) en emulador Android 15 (API 35), con el gateway y el visor corriendo en simultáneo. |
> | 2. Batería baja | Validado: prueba de la app (Compose) en emulador Android 15 (API 35), con el gateway y el visor corriendo en simultáneo. |
> | 3. Desconexión | Validado: prueba de la app (Compose) con falla simulada en el gateway (`RONDAGO_PERDER_RESPUESTA=PAUSE`), con el gateway y el visor corriendo en simultáneo. |
> | 4. Incidente | Validado: prueba de la app (Compose) contra el gateway --demo, con el gateway y el visor corriendo en simultáneo. |
> | 5. Escenario propio | Validado: prueba de la app (Compose) contra el gateway --demo, con el gateway y el visor corriendo en simultáneo. |

## Qué necesita

- Windows 10/11 con **Python 3.10+** (`py -3`) y **JDK 17**.
- Carpeta `TP-HMI-ROBOT` (rama `escenarios`) y carpeta `TP04_Desarrollo_de_Aplicaciones_I`.
- MuJoCo instalado (`py -3 -m pip install --user mujoco`); ver `INSTALACION.md`.
- Android Studio con un **emulador Android 8 a 15** (API 26 a 35). Con emuladores más nuevos la prueba de UI falla (ver *Problemas conocidos*).

## Paso 1: gateway en modo demo

Desde la carpeta `TP-HMI-ROBOT` (PowerShell):

```powershell
$env:RONDAGO_TOKEN = "rondago-lab-token-2026"     # minimo 16 caracteres; el mismo token va en la app
$env:RONDAGO_TICKS_POR_CONTROL = "12"             # ritmo de la demo de video (por defecto 5)
del gateway.sqlite3, gateway.sqlite3.engine -ErrorAction SilentlyContinue   # empezar desde cero
py -3 -m backend.gateway --demo
```

Dejar esta ventana abierta. Muestra `RondaGo SIMULATION: http://127.0.0.1:8080`.

- `RONDAGO_TICKS_POR_CONTROL=12` hace que el robot tenga tiempo de caminar entre
  controles y que el visor coincida con el estado del motor. Con el valor por
  defecto (5) el robot llega tarde a cada punto.
- Para reiniciar un escenario, cerrar el gateway, borrar los dos archivos
  `gateway.sqlite3*` y volver a levantarlo.

## Paso 2: visor de MuJoCo

En otra ventana, desde la carpeta `TP04_Desarrollo_de_Aplicaciones_I\entorno`:

```powershell
$env:RONDAGO_TOKEN = "rondago-lab-token-2026"
py -3 -m sim.visor_gateway --url http://127.0.0.1:8080
```

Se abre la ventana 3D con el depósito y el Go2 en Base. El visor solo **lee**
el estado del gateway: no decide nada. Si el gateway se cae, el robot se queda
quieto y la consola lo informa. Para cerrar, cerrar la ventana o Ctrl+C.

## Paso 3: prueba de la app (emulador)

Desde la carpeta `TP-HMI-ROBOT\android` (PowerShell, con el emulador abierto):

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:connectedDebugAndroidTest --no-configuration-cache `
  "-Pandroid.testInstrumentationRunnerArguments.class=ar.edu.uade.rondago.GatewayEscenario1Test" `
  "-Pandroid.testInstrumentationRunnerArguments.rondagoToken=rondago-lab-token-2026" `
  "-Pandroid.testInstrumentationRunnerArguments.rondagoUrl=http://10.0.2.2:8080/" `
  "-Pandroid.testInstrumentationRunnerArguments.rondagoPausaMs=2500"
```

- `rondagoPausaMs` agrega una pausa (en milisegundos) después de cada acción de
  la app. Con 2500 se puede seguir cada paso en el emulador al ritmo del speech;
  para correr más rápido, bajarlo o ponerlo en 0.

- `10.0.2.2` es el host Windows visto desde el emulador. Si el gateway usa otro
  puerto, cambiar la URL.
- La prueba conecta la app al gateway, pulsa **Iniciar ronda** y espera hasta
  que la ronda quede en **Finalizada** (4/4 controles y vuelta a base).
- Mientras corre, el visor debe mostrar al robot recorriendo el depósito.

## Escenarios 2 a 5: pasos previstos (sin validar)

Para cada uno: reiniciar el gateway (paso 1) y el visor (paso 2), y luego
ejecutar la prueba del escenario correspondiente. Estos son los pasos que la
prueba debe pulsar en la app:

| Escenario | Acciones en la app | Qué debe verse en el robot |
|---|---|---|
| 2. Batería baja | Iniciar ronda → *Bajar batería a 15 %* → *Volver* → *Recargar en base* → Reconocer → Resolver con motivo | Se detiene en el pasillo, vuelve a base y se recarga |
| 3. Desconexión | Iniciar ronda → *Simular corte de enlace* → restablecer | El robot se detiene; al cortar, el visor informa que no hay enlace |
| 4. Incidente | Iniciar ronda → *Inyectar obstáculo* → Reconocer → Resolver con motivo → Reanudar | Aparece la caja, el robot frena, retoma al resolver |
| 5. Escenario propio | Iniciar ronda → *Inyectar presencia* → Emitir aviso → Mantener posición → Resolver → Reanudar → *Abrir portón* → *Elevar ruido* → *Cerrar portón* → Resolver → *Reducir ruido* | Se detiene por la persona; el portón cambia de color; el ruido se muestra |

El escenario 3 necesita una falla simulada en el gateway: la orden llega al
controlador y se ejecuta, pero su primera respuesta HTTP se pierde. Para
reproducirlo, levantar el gateway con la variable `RONDAGO_PERDER_RESPUESTA`
(acciones separadas por coma; cada una pierde solo su primera respuesta):

```powershell
$env:RONDAGO_PERDER_RESPUESTA = "PAUSE"
py -3 -m backend.gateway --demo --port 8087 --database gateway87.sqlite3
```

Con esa configuración, la prueba del escenario 3 usa el puerto 8087:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest --no-configuration-cache `
  "-Pandroid.testInstrumentationRunnerArguments.class=ar.edu.uade.rondago.GatewayEscenario3Test" `
  "-Pandroid.testInstrumentationRunnerArguments.rondagoToken=rondago-lab-token-2026" `
  "-Pandroid.testInstrumentationRunnerArguments.rondagoUrl=http://10.0.2.2:8087/" `
  "-Pandroid.testInstrumentationRunnerArguments.rondagoPausaMs=2500"
```

La app pausa la ronda, corta el enlace y ve la orden como **Sin respuesta ·
conciliando**, con las órdenes bloqueadas. Al restablecer el enlace consulta el
mismo ID y obtiene **Ejecutada**, sin reenviar la orden. El gateway registra la
falla como alerta "Falla del gateway", que se reconoce y se resuelve con motivo.
En el visor, el robot se detiene en Recepción mientras dura el corte y reanuda
al restablecerse el enlace.

## Limitaciones

- El robot es una **simulación**: no hay Go2 físico, navegación real ni sensores.
  Las alertas de presencia, obstáculo, acceso y ruido son inyecciones de prueba.
- La parada de la app es una orden de software; no reemplaza una parada física.
- El ritmo del video (12 ticks por control) no es el de la documentación
  (5 ticks); se indica en la configuración del gateway.
- Los escenarios se ejecutan en tiempo real: la ronda completa dura unos 65 s.

## Problemas conocidos

- **`NoSuchMethodException: android.hardware.input.InputManager.getInstance`**:
  las pruebas de Compose fallan en emuladores Android 37 (por ejemplo, el AVD
  `Pixel7_Guiadeestudio_GPS`). También falla la prueba existente `AppTest`, así
  que no es un problema del escenario. Solución: crear un AVD con **Android 15
  (API 35)** o menor en el Device Manager de Android Studio.
- **`SDK location not found`**: definir `ANDROID_HOME` como en el paso 3.
- **`Passing custom test runner argument ... not compatible with configuration caching`**:
  agregar `--no-configuration-cache` al comando de Gradle.
- **`Sin enlace con el gateway`** en el visor: revisar que el gateway esté
  corriendo, que el token sea el mismo y que la URL y el puerto coincidan.
- **El robot va atrasado respecto a la app**: confirmar que el gateway se
  levantó con `RONDAGO_TICKS_POR_CONTROL=12`.
