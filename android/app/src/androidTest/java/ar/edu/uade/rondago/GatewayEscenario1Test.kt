package ar.edu.uade.rondago

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/**
 * Escenario 1 (mision normal) manejado desde la UI de la app, contra el gateway
 * --demo corriendo en el host. El gateway es la unica fuente de estado: el
 * visor de MuJoCo (sim/visor_gateway.py) muestra al robot siguiendo esos estados.
 *
 * Argumentos (ver docs/EJECUTAR_ESCENARIOS.md):
 *   rondagoToken  obligatorio, igual a RONDAGO_TOKEN del gateway (minimo 16 caracteres)
 *   rondagoUrl    opcional, por defecto http://10.0.2.2:8080/ (host desde el emulador)
 */
class GatewayEscenario1Test {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun escenario1MisionNormal() {
        val args = InstrumentationRegistry.getArguments()
        val url = args.getString("rondagoUrl", "http://10.0.2.2:8080/")
        val token = args.getString("rondagoToken", "")
        check(token.length >= 16) { "Falta el argumento rondagoToken (minimo 16 caracteres)" }

        // 1. Conectar la app al gateway.
        compose.waitUntil(15000) {
            compose.onAllNodes(hasText("Conexión") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasText("Conexión") and hasClickAction()).performClick()
        val campos = compose.onAllNodes(hasSetTextAction())
        campos[0].performTextReplacement(url)     // "URL del gateway"
        campos[1].performTextReplacement(token)   // "Token de laboratorio"
        compose.onNodeWithText("Conectar gateway").performClick()
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("Datos vigentes", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // 2. Iniciar la ronda desde la pestaña Ronda.
        compose.onNode(hasText("Ronda") and hasClickAction()).performClick()
        compose.waitUntil(15000) {
            compose.onAllNodes(hasText("Iniciar ronda") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Iniciar ronda").performScrollTo().performClick()
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("En ronda").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Esperar la finalizacion: 4 controles y vuelta a base. Espera por condicion, no por tiempo fijo.
        compose.waitUntil(240000) {
            compose.onAllNodesWithText("Finalizada").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("4/4 controles verificados", substring = true).assertExists()
    }
}
