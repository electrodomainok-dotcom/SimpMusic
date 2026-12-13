package com.maxrave.simpmusic.ui.screen.other

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.maxrave.simpmusic.expect.openUrl
import com.maxrave.simpmusic.extension.ultraThinBarStyle
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.painterResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.mathibostero

/**
 * Links de suscripción mensual de Mercado Pago de Mathias.
 *
 * Cada constante es el link de suscripción de su nivel; si alguna
 * quedara vacía, el botón de ese nivel abre su Instagram.
 */
object ApoyoLinks {
    const val INSTAGRAM = "https://www.instagram.com/mathibostero"

    // Suscripción mensual $5.000 — Plataforma de streaming a elección
    const val LINK_MERCADO_PAGO_5000 = "https://mpago.la/2LEDE65"

    // Suscripción mensual $10.000 — Grupo de WhatsApp
    const val LINK_MERCADO_PAGO_10000 = "https://mpago.la/1GZKQyf"

    // Suscripción mensual $25.000 — Curso de programación Python + grupo de WhatsApp
    const val LINK_MERCADO_PAGO_25000 = "https://mpago.la/292XYhH"
}

private data class NivelApoyo(
    val precio: String,
    val titulo: String,
    val descripcion: String,
    val link: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApoyoScreen(
    paddingValues: PaddingValues,
    navController: NavController,
) {
    val hazeState = rememberHazeState()
    val scrollState = rememberScrollState()
    val niveles =
        listOf(
            NivelApoyo(
                precio = "$5.000/mes",
                titulo = "Plataforma de streaming a elección",
                descripcion = "Suscripción mensual.",
                link = ApoyoLinks.LINK_MERCADO_PAGO_5000,
            ),
            NivelApoyo(
                precio = "$10.000/mes",
                titulo = "Grupo de WhatsApp",
                descripcion =
                    "Acceso a grupo de WhatsApp, donde comparto suscripciones y pueden hacer preguntas.",
                link = ApoyoLinks.LINK_MERCADO_PAGO_10000,
            ),
            NivelApoyo(
                precio = "$25.000/mes",
                titulo = "Curso de programación Python",
                descripcion =
                    "Curso de programación Python + acceso a grupo de WhatsApp, " +
                        "donde comparto suscripciones y pueden hacer preguntas.",
                link = ApoyoLinks.LINK_MERCADO_PAGO_25000,
            ),
        )
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(top = 64.dp)
                .verticalScroll(scrollState)
                .hazeSource(state = hazeState)
                .padding(horizontal = 25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        Image(
            painter = painterResource(Res.drawable.mathibostero),
            contentDescription = "Mathias",
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(16.dp)),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Apoyame",
            style = typo().titleLarge,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = "Si te gusta mi trabajo, invitame un café",
            style = typo().bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text =
                "Hola, soy Mathias, un desarrollador de aplicaciones móviles de 30 años, " +
                    "especialista en programación, desarrollador de Android.\n\n" +
                    "Si te gusta lo que hago, te agradecería tu apoyo 🙌",
            style = typo().bodyMedium,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(20.dp))

        niveles.forEach { nivel ->
            Card(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            openUrl(nivel.link.ifBlank { ApoyoLinks.INSTAGRAM })
                        },
                shape = RoundedCornerShape(16.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = nivel.titulo,
                            style = typo().titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = nivel.precio,
                            style = typo().titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = nivel.descripcion,
                        style = typo().bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Suscribirme por Mercado Pago",
                        style = typo().bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = { openUrl(ApoyoLinks.INSTAGRAM) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Instagram · @mathibostero")
        }

        Spacer(modifier = Modifier.height(200.dp))
    }
    TopAppBar(
        modifier =
            Modifier
                .hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle()),
        title = {
            Text(
                text = "Apoyame",
                style = typo().titleMedium,
                maxLines = 1,
            )
        },
        navigationIcon = {
            Box(Modifier.padding(horizontal = 5.dp)) {
                RippleIconButton(
                    SimpIcons.ArrowBackIosNew,
                    Modifier.size(32.dp),
                    true,
                    tint = MaterialTheme.colorScheme.onSurface,
                ) {
                    navController.navigateUp()
                }
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                Color.Transparent,
                Color.Unspecified,
                Color.Unspecified,
                Color.Unspecified,
                Color.Unspecified,
            ),
    )
}
