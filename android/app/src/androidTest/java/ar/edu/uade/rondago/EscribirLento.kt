package ar.edu.uade.rondago

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performTextInput

/**
 * Escribe el motivo de la resolucion de a un caracter, con una pausa entre cada uno,
 * para que el texto aparezca de forma visible mientras se narra el speech en video.
 * (performTextInput de una sola vez escribe todo el texto instantaneamente.)
 */
fun ComposeTestRule.escribirLento(texto: String, pausaPorCaracterMs: Long = 150) {
    texto.forEach { caracter ->
        onNode(hasSetTextAction()).performTextInput(caracter.toString())
        Thread.sleep(pausaPorCaracterMs)
    }
}
