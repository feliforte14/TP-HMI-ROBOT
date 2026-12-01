package ar.edu.uade.rondago

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/**
 * Escenario 5 (escenario propio) manejado desde la UI de la app, contra el gateway --demo:
 * presencia en el sector restringido (aviso, mantener posicion, resolver), portón de carga
 * abierto y ruido alto, cerrados y resueltos. Ver docs/EJECUTAR_ESCENARIOS.md.
 *
 * Argumentos:
 *   rondagoToken    obligatorio, igual a RONDAGO_TOKEN del gateway (minimo 16 caracteres)
 *   rondagoUrl      opcional, por defecto http://10.0.2.2:8080/
 *   rondagoPausaMs  opcional, pausa en ms despues de cada accion de la app (por defecto 2500),
 *                   para seguir el ritmo del speech en video
 */
class GatewayEscenario5Test {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    /**
     * Pulsa un boton de inyeccion del escenario: espera a que este habilitado (la app no
     * envia mientras hay una orden en curso) y a que el gateway confirme la orden como
     * "Ejecutada". Asi un click perdido falla aca y no mas adelante.
     */
    private fun pulsarDemo(texto: String, pausaMs: Long) {
        // La orden lleva la version del estado que la app tiene. Si el controlador avanzo
        // (un control verificado, un ruido resuelto), el gateway la rechaza con "Versión
        // desactualizada": la app recibe el estado nuevo y se reintenta la pulsacion.
        repeat(3) {
            compose.onNodeWithTag("dashboard").performScrollToNode(hasText(texto))
            compose.waitUntil(60000) {
                compose.onAllNodes(hasText(texto) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(texto).performClick()
            val ejecutada = try {
                compose.waitUntil(8000) {
                    compose.onAllNodesWithText("$texto: Ejecutada").fetchSemanticsNodes().isNotEmpty()
                }
                true
            } catch (e: ComposeTimeoutException) {
                false
            }
            if (ejecutada) {
                Thread.sleep(pausaMs)
                return
            }
            Thread.sleep(2000)
        }
        // Diagnostico: volcar el arbol de la UI al log (tag DIAG_UI) antes de fallar.
        compose.onRoot().printToLog("DIAG_UI")
        throw AssertionError("'$texto' no quedo Ejecutada tras 3 intentos")
    }

    @Test fun escenario5Propio() {
        try {
            recorrido()
        } catch (e: Throwable) {
            // Diagnostico: volcar el arbol de la UI al log (tag DIAG_UI) antes de fallar.
            compose.onRoot().printToLog("DIAG_UI")
            throw e
        }
    }

    private fun recorrido() {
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

        // 3. Presencia en el sector restringido: la ronda se pausa y aparece la alerta.
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Inyectar presencia"))
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Inyectar presencia").performClick()
        compose.onNodeWithTag("dashboard").performScrollToIndex(0)
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("Pausada").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 4. Alertas: reconocer, emitir aviso y mantener posicion.
        compose.onNode(hasText("Alertas") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Presencia · Pendiente").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Presencia · Pendiente").performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Reconocer").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Presencia · Atendida").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Emitir aviso").performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Confirmar").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Emitir aviso: Ejecutada").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Mantener posición").performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Confirmar").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Mantener posición: Ejecutada").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 5. Resolver la presencia con motivo.
        compose.onNodeWithText("Resolver").performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Motivo de resolución").fetchSemanticsNodes().isNotEmpty()
        }
        // Pausa de 2 s con el dialogo de motivo abierto y antes de escribir: tiempo para comentar.
        Thread.sleep(2000)
        compose.escribirLento("Persona retirada del sector restringido")
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Confirmar").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Presencia · Resuelta").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 6. Reanudar la ronda desde la pestaña Ronda.
        compose.onNode(hasText("Ronda") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithTag("dashboard").performScrollToNode(hasText("Reanudar"))
        compose.onNodeWithText("Reanudar").performClick()
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("En ronda").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 7. Portón de carga abierto y ruido alto, con la ronda en marcha.
        pulsarDemo("Abrir portón", pausaMs)
        pulsarDemo("Elevar ruido", pausaMs)
        // El ruido debe sostenerse 3 s antes de generar la alerta.
        Thread.sleep(3000)

        // 8. Cerrar el portón y bajar el ruido; el acceso se resuelve con motivo abajo.
        pulsarDemo("Cerrar portón", pausaMs)
        pulsarDemo("Reducir ruido", pausaMs)

        compose.onNode(hasText("Alertas") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Acceso · Pendiente").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Acceso · Pendiente").performClick()
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Reconocer").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Acceso · Atendida").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Resolver").performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Motivo de resolución").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(2000)
        compose.escribirLento("Portón cerrado tras la carga")
        Thread.sleep(pausaMs)
        compose.onNodeWithText("Confirmar").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Acceso · Resuelta").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 9. El ruido se resuelve solo al bajar de 65 dB(A) durante 5 s.
        compose.waitUntil(30000) {
            compose.onAllNodesWithText("Ruido · Resuelta").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)

        // 10. Dejar la app abierta hasta que termine el recorrido.
        compose.onNode(hasText("Ronda") and hasClickAction()).performClick()
        Thread.sleep(pausaMs)
        compose.waitUntil(150000) {
            compose.onAllNodesWithText("Finalizada").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(pausaMs)
    }
}
