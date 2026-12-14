package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tipo de cartelito de vencimiento: oculto, aviso naranja o aviso rojo. */
enum class VybraVencimientoTipo {
    OCULTO,
    NARANJA,
    ROJO,
}

data class VybraVencimientoEstado(
    val texto: String? = null,
    val tipo: VybraVencimientoTipo = VybraVencimientoTipo.OCULTO,
)

/**
 * Regla pura de umbrales del cartelito:
 * - Sin dato (o dias negativos): oculto.
 * - Mas de 3 dias: oculto.
 * - 3, 2 o 1 dia: pastilla naranja.
 * - 0 dias: pastilla roja con las horas que quedan.
 */
fun calcularEstadoVencimiento(
    diasRestantes: Int?,
    horasRestantes: Int?,
): VybraVencimientoEstado {
    if (diasRestantes == null || diasRestantes < 0 || diasRestantes > 3) {
        return VybraVencimientoEstado()
    }
    return when (diasRestantes) {
        3 -> VybraVencimientoEstado("Quedan 3 días", VybraVencimientoTipo.NARANJA)
        2 -> VybraVencimientoEstado("Quedan 2 días", VybraVencimientoTipo.NARANJA)
        1 -> VybraVencimientoEstado("Queda 1 día", VybraVencimientoTipo.NARANJA)
        else -> {
            // diasRestantes == 0
            val horas = horasRestantes ?: 0
            val texto =
                when {
                    horas > 1 -> "Quedan $horas horas"
                    horas == 1 -> "Queda 1 hora"
                    else -> "Queda menos de 1 hora"
                }
            VybraVencimientoEstado(texto, VybraVencimientoTipo.ROJO)
        }
    }
}

/**
 * Estado compartido del cartelito. Lo actualiza el gate de activacion
 * (androidApp) y lo lee la pastilla en Home (commonMain). Solo estado
 * y UI comunes: sin expect/actual, no afecta iOS/JVM.
 */
object VybraVencimiento {
    var estado by mutableStateOf(VybraVencimientoEstado())
        private set

    fun actualizar(
        diasRestantes: Int?,
        horasRestantes: Int?,
    ) {
        estado = calcularEstadoVencimiento(diasRestantes, horasRestantes)
    }

    fun limpiar() {
        estado = VybraVencimientoEstado()
    }
}

/**
 * Pastilla chica de vencimiento, centrada y en el flujo del layout.
 * Si esta oculta no ocupa nada de espacio ni tapa contenido.
 */
@Composable
fun VybraVencimientoPastilla(modifier: Modifier = Modifier) {
    val estado = VybraVencimiento.estado
    val texto = estado.texto
    if (estado.tipo == VybraVencimientoTipo.OCULTO || texto.isNullOrBlank()) return

    val colores =
        when (estado.tipo) {
            VybraVencimientoTipo.NARANJA -> listOf(Color(0xFFF59E0B), Color(0xFFD97706))
            VybraVencimientoTipo.ROJO -> listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
            VybraVencimientoTipo.OCULTO -> return
        }

    Box(
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
                Modifier
                    .height(28.dp)
                    .background(
                        brush = Brush.horizontalGradient(colores),
                        shape = RoundedCornerShape(999.dp),
                    ).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(7.dp)
                        .background(Color.White, CircleShape),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = texto,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
