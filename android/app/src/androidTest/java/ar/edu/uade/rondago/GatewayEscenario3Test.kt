package ar.edu.uade.rondago

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/**
 * Escenario 3 (desconexion) manejado desde la UI de la app, contra el gateway --demo
 * con la falla simulada RONDAGO_PERDER_RESPUESTA=PAUSE: la primera respuesta de PAUSE
 * se pierde aunque el controlador la ejecuta. Ver docs/EJECUTAR_ESCENARIOS.md.
 *
 * Argumentos:
 *   rondagoToken    obligatorio, igual a RONDAGO_TOKEN del gateway (minimo 16 caracteres)
 *   rondagoUrl      opcional, por defecto http://10.0.2.2:8080/
 *   rondagoPausaMs  opcional, pausa en ms entre acciones de la app (por defecto 2500)
 */
class GatewayEscenario3Test {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun escenario3Desconexion() {
        val args = InstrumentationRegistry.getArguments()
        val url = args.getString("rondagoUrl", "http://10.0.2.2:8080/")
        val token = args.getString("rondagoToken", "")
        val pausaMs = args.getString("rondagoPausaMs", "2500").toLong()
        check(token.length >= 16) { "Falta el argumento rondagoToken (minimo 16 caracteres)" }

        // 1. Conectar la app al gateway.
        compose.waitUntil(15000) {
            compose.onAllNodes(hasText("Conexión") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
        compose.onNode(hasText("Conexión") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        val campos = compose.onAllNodes(hasSetTextAction())
        campos[0].performTextReplacement(url)
        Thread.sleep(pausaMs)
        campos[1].performTextReplacement(token)
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Conectar gateway").performClick()
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("Datos vigentes", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 2. Iniciar la ronda y esperar el primer control (Recepción 1/4): el robot va en el pasillo.
        compose.onNode(hasText("Ronda") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.waitUntil(15000) {
            compose.onAllNodes(hasText("Iniciar ronda") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Iniciar ronda").performScrollTo().performClick()
        compose.waitUntil(60000) {
            compose.onAllNodesWithText("Recepción · 1/4", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 3. Pausar. El controlador la ejecuta, pero la respuesta se pierde.
        //    Se corta el enlace enseguida: sin conexion la app no consulta y la orden queda sin respuesta.
        compose.onNodeWithText("Pausar").performClick()
        compose.onNodeWithTag("dashboard").performScrollToNode(isToggleable())
        compose.onNode(isToggleable()).performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Sin respuesta · conciliando", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 4. Con el enlace cortado, las ordenes quedan bloqueadas.
        compose.onAllNodesWithText("Sin enlace · órdenes bloqueadas", substring = true)
            .fetchSemanticsNodes().also { check(it.isNotEmpty()) { "No aparece el aviso de enlace cortado" } }
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Reanudar"))
        compose.onNodeWithText("Reanudar").assertIsNotEnabled()
        Thread.sleep(pausaMs * 2)

        // 5. Restablecer el enlace: la app consulta el mismo ID y recibe "Ejecutada".
        compose.onNodeWithTag("dashboard").performScrollToNode(isToggleable())
        compose.onNode(isToggleable()).performClick()
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("Pausar: Ejecutada").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 6. La falla del gateway aparece como alerta: reconocer y resolver con motivo.
        compose.onNode(hasText("Alertas") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Falla del gateway · Pendiente").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Falla del gateway · Pendiente").performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Reconocer").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Falla del gateway · Atendida").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Resolver").performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Motivo de resolución").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(2000)
        compose.escribirLento("Orden conciliada con el mismo ID")
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Confirmar").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Falla del gateway · Resuelta").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 7. Reanudar la ronda desde la pestaña Ronda.
        compose.onNode(hasText("Ronda") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Reanudar"))
        compose.onNodeWithText("Reanudar").performClick()
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("En ronda").fetchSemanticsNodes().isNotEmpty()
        }

        // 8. Dejar la app abierta hasta que termine el recorrido (controles restantes y vuelta a base).
        compose.waitUntil(150000) {
            compose.onAllNodesWithText("Finalizada").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
    }
}
