package ar.edu.uade.rondago

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/**
 * Escenario 2 (bateria baja) manejado desde la UI de la app, contra el gateway
 * --demo. Ver docs/EJECUTAR_ESCENARIOS.md. El visor de MuJoCo muestra al robot
 * frenar en el pasillo, volver a base y recargarse.
 *
 * Argumentos:
 *   rondagoToken    obligatorio, igual a RONDAGO_TOKEN del gateway (minimo 16 caracteres)
 *   rondagoUrl      opcional, por defecto http://10.0.2.2:8080/
 *   rondagoPausaMs  opcional, pausa en ms despues de cada accion de la app (por defecto 2500),
 *                   para seguir el ritmo del speech en video
 */
class GatewayEscenario2Test {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun escenario2BateriaBaja() {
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

        // 3. Bajar la batería a 15 %: la ronda se pausa y aparece la alerta de batería.
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Bajar batería a 15 %"))
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Bajar batería a 15 %").performClick()
        // El estado vive en el primer bloque de la lista: hay que volver arriba para verlo.
        compose.onNodeWithTag("dashboard").performScrollToIndex(0)
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("Pausada").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 4. Volver a base: la app pide confirmación.
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Volver a base") and hasClickAction())
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Volver a base").performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Confirmar").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Confirmar").performClick()
        compose.onNodeWithTag("dashboard").performScrollToIndex(0)
        compose.waitUntil(90000) {
            compose.onAllNodesWithText("Regresó a base").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 5. Recargar en base: la batería vuelve a 95 %.
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Recargar en base"))
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Recargar en base").performClick()
        compose.onNodeWithTag("dashboard").performScrollToIndex(0)
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("Batería: 95 %", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 6. Alertas: reconocer y resolver con motivo.
        compose.onNode(hasText("Alertas") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Batería · Pendiente").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Batería · Pendiente").performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Reconocer").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Batería · Atendida").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Resolver").performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Motivo de resolución").fetchSemanticsNodes().isNotEmpty()
        }
        // Pausa de 2 s con el dialogo de motivo abierto y antes de escribir: tiempo para comentar.
        Thread.sleep(2000)
        compose.onNode(hasSetTextAction()).performTextInput("Recargada en base; ronda lista")
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Confirmar").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Batería · Resuelta").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
    }
}
