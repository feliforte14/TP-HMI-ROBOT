package ar.edu.uade.rondago

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/**
 * Escenario 4 (incidente: obstaculo en el pasillo) manejado desde la UI de la app,
 * contra el gateway --demo. Ver docs/EJECUTAR_ESCENARIOS.md. El visor de MuJoCo
 * muestra la caja en el pasillo, el robot frenado, y lo retoma al resolver.
 *
 * Argumentos:
 *   rondagoToken    obligatorio, igual a RONDAGO_TOKEN del gateway (minimo 16 caracteres)
 *   rondagoUrl      opcional, por defecto http://10.0.2.2:8080/
 *   rondagoPausaMs  opcional, pausa en ms despues de cada accion de la app (por defecto 2500),
 *                   para seguir el ritmo del speech en video
 */
class GatewayEscenario4Test {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun escenario4Incidente() {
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

        // 2. Iniciar la ronda y esperar el primer control (Recepción 1/4).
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

        // 3. Inyectar el obstaculo en el pasillo: la ronda se pausa y aparece la alerta.
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Inyectar obstáculo"))
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Inyectar obstáculo").performClick()
        compose.onNodeWithTag("dashboard").performScrollToIndex(0)
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("Pausada").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 4. Reanudar antes de resolver: el gateway rechaza la orden.
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Reanudar"))
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Reanudar").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Rechazada", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 5. Alertas: reconocer el obstaculo.
        compose.onNode(hasText("Alertas") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Obstáculo · Pendiente").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Obstáculo · Pendiente").performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Reconocer").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Obstáculo · Atendida").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 6. Resolver con motivo.
        compose.onNodeWithText("Resolver").performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Motivo de resolución").fetchSemanticsNodes().isNotEmpty()
        }
        // Pausa de 2 s con el dialogo de motivo abierto y antes de escribir: tiempo para comentar.
        Thread.sleep(2000)
        compose.escribirLento("Obstáculo retirado del pasillo")
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Confirmar").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Obstáculo · Resuelta").fetchSemanticsNodes().isNotEmpty()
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
