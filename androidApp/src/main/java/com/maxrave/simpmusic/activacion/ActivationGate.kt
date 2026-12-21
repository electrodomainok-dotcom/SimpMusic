package com.maxrave.simpmusic.activacion

// ============================================================
// Pantalla de activación por código único — VYBRA (SimpMusic)
// Sin dependencias nuevas: usa HttpURLConnection + org.json,
// que ya vienen con Android. Pegar este archivo en el módulo
// de Android, junto a la MainActivity.
//
// Las 2 constantes de Supabase ya están cargadas con el proyecto
// simpmusic-clientes de Mathias. La ANON KEY es pública (va en
// todas las apps), NO pongas nunca la service_role key acá.
//
// v2: revalidación EN VIVO. Además de validar al abrir, vuelve
// a validar cada 60 segundos y cada vez que la app vuelve a
// primer plano. Si el código vence o se da de baja desde el
// panel, la app se bloquea sola en menos de un minuto.
// ============================================================
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.maxrave.simpmusic.BuildConfig
import com.maxrave.simpmusic.R
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val SUPABASE_URL = "https://kvthbonhaamxmfqmeemi.supabase.co"
private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Imt2dGhib25oYWFteG1mcW1lZW1pIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY2MTQ3MzIsImV4cCI6MjExMjE5MDczMn0.KG6LqYx2YyLzoscX0pWrCy4I9Roi2UpaLVE_jmBF2PE"

private const val PREFS = "activacion"
private const val KEY_CODIGO = "codigo_guardado"
private const val REVALIDAR_CADA_MS = 60_000L

private fun deviceId(context: Context): String =
    Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "sin-id"


/** Nombre legible del equipo para el panel: marca, modelo y Android. */
private fun deviceNombre(): String {
    val marca = android.os.Build.MANUFACTURER?.trim().orEmpty()
    val modelo = android.os.Build.MODEL?.trim().orEmpty()
    val base = when {
        modelo.isEmpty() -> marca
        marca.isEmpty() || modelo.startsWith(marca, ignoreCase = true) -> modelo
        else -> "$marca $modelo"
    }.replaceFirstChar { it.uppercase() }
    val android = android.os.Build.VERSION.RELEASE?.trim().orEmpty()
    return if (android.isEmpty()) base else "$base · Android $android"
}

/** Devuelve: ok | no_existe | vencido | desactivado | otro_dispositivo | sin_conexion */
private suspend fun validarCodigo(context: Context, codigo: String): String =
    withContext(Dispatchers.IO) {
        try {
            val url = URL("$SUPABASE_URL/rest/v1/rpc/${BuildConfig.VYBRA_RPC}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", SUPABASE_ANON_KEY)
                setRequestProperty("Authorization", "Bearer $SUPABASE_ANON_KEY")
            }
            val body = JSONObject()
                .put("p_codigo", codigo)
                .put("p_device", deviceId(context))
                .put("p_nombre", deviceNombre())
            if (BuildConfig.VYBRA_P_APP.isNotEmpty()) body.put("p_app", BuildConfig.VYBRA_P_APP)
            val bodyText = body.toString()
            conn.outputStream.use { it.write(bodyText.toByteArray()) }
            if (conn.responseCode !in 200..299) return@withContext "sin_conexion"
            val respuesta = conn.inputStream.bufferedReader().readText().trim()
            respuesta.trim('"') // la función devuelve un texto JSON: "ok"
        } catch (e: Exception) {
            "sin_conexion"
        }
    }

/** Días/horas restantes según estado_codigo_app; null si no se pudo saber. */
private suspend fun estadoCodigo(codigo: String): Pair<Int, Int>? =
    withContext(Dispatchers.IO) {
        try {
            val url = URL("$SUPABASE_URL/rest/v1/rpc/estado_codigo_app")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", SUPABASE_ANON_KEY)
                setRequestProperty("Authorization", "Bearer $SUPABASE_ANON_KEY")
            }
            val body = JSONObject().put("p_codigo", codigo).toString()
            conn.outputStream.use { it.write(body.toByteArray()) }
            if (conn.responseCode !in 200..299) return@withContext null
            val json = JSONObject(conn.inputStream.bufferedReader().readText())
            if (json.optString("resultado") != "ok") return@withContext null
            json.optInt("dias_restantes", -1) to json.optInt("horas_restantes", -1)
        } catch (e: Exception) {
            null
        }
    }

private data class Textos(
    val titulo: String,
    val subtitulo: String,
    val etiqueta: String,
    val boton: String,
    val noExiste: String,
    val vencido: String,
    val desactivado: String,
    val otroDispositivo: String,
    val sinConexion: String,
)

private fun textos(): Textos = when (java.util.Locale.getDefault().language) {
    "en" -> Textos(
        titulo = "Activate your account",
        subtitulo = "Enter your 8-digit access code.",
        etiqueta = "8-digit code",
        boton = "Enter",
        noExiste = "That code does not exist. Check that you typed it correctly.",
        vencido = "Your code has expired. Contact us to renew it.",
        desactivado = "This code is deactivated. Contact us.",
        otroDispositivo = "This code is already used on another phone.",
        sinConexion = "Could not validate. Check your connection and try again.",
    )
    "pt" -> Textos(
        titulo = "Ative sua conta",
        subtitulo = "Digite seu código de acesso de 8 dígitos.",
        etiqueta = "Código de 8 dígitos",
        boton = "Entrar",
        noExiste = "Esse código não existe. Verifique se digitou corretamente.",
        vencido = "Seu código venceu. Fale com a gente para renovar.",
        desactivado = "Este código está desativado. Fale com a gente.",
        otroDispositivo = "Este código já é usado em outro celular.",
        sinConexion = "Não foi possível validar. Verifique sua conexão e tente de novo.",
    )
    else -> Textos(
        titulo = "Activá tu cuenta",
        subtitulo = "Ingresá tu código de acceso de 8 dígitos.",
        etiqueta = "Código de 8 dígitos",
        boton = "Ingresar",
        noExiste = "Ese código no existe. Revisá que esté bien escrito.",
        vencido = "Tu código venció. Contactanos para renovarlo.",
        desactivado = "Este código está desactivado. Contactanos.",
        otroDispositivo = "Este código ya se usa en otro celular.",
        sinConexion = "No se pudo validar. Revisá tu conexión e intentá de nuevo.",
    )
}

private fun mensajePara(resultado: String): String {
    val t = textos()
    return when (resultado) {
        "no_existe" -> t.noExiste
        "vencido" -> t.vencido
        "desactivado" -> t.desactivado
        "otro_dispositivo" -> t.otroDispositivo
        else -> t.sinConexion
    }
}

private fun esRechazo(resultado: String): Boolean =
    resultado == "vencido" || resultado == "desactivado" ||
        resultado == "otro_dispositivo" || resultado == "no_existe"

private const val SERVICIO_MUSICA = "com.maxrave.media3.service.SimpleMediaService"

/**
Corta la música por completo al dar de baja: frena el servicio de
reproducción (y con él desaparece la notificación con el botón Play). */
private fun cortarReproduccion(context: Context) {
    try {
        val frenado = context.stopService(Intent().setClassName(context, SERVICIO_MUSICA))
        if (!frenado) {
            android.os.Process.killProcess(android.os.Process.myPid())
        }
    } catch (e: Exception) {
        android.os.Process.killProcess(android.os.Process.myPid())
    }
}

/**
 * Envolvé la pantalla principal de la app con este componente:
 *
 *   setContent {
 *       ActivationGate { PantallaPrincipalDeSimpMusic() }
 *   }
 *
 * Si ya hay un código guardado lo revalida solo al abrir, cada
 * 60 segundos y al volver a primer plano: si venció o lo diste
 * de baja, la app se bloquea sola. Si no hay conexión y ya
 * había entrado antes, lo deja pasar.
 */
@Composable
fun ActivationGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var autorizado by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(true) }
    var validando by remember { mutableStateOf(false) }
    var accesoAutorizado by remember { mutableStateOf(false) }
    var codigo by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var diasRestantes by remember { mutableStateOf<Int?>(null) }
    var horasRestantes by remember { mutableStateOf<Int?>(null) }

    suspend fun refrescarCartelito() {
        val guardado = prefs.getString(KEY_CODIGO, null) ?: return
        estadoCodigo(guardado)?.let { (dias, horas) ->
            diasRestantes = dias
            horasRestantes = horas
        }
    }

    fun revocar(resultado: String) {
        val estabaAutorizado = autorizado
        prefs.edit().remove(KEY_CODIGO).apply()
        error = mensajePara(resultado)
        autorizado = false
        cargando = false
        if (estabaAutorizado) cortarReproduccion(context)
    }

    suspend fun revalidarGuardado(): Boolean {
        val guardado = prefs.getString(KEY_CODIGO, null)
        if (guardado.isNullOrBlank()) return false
        val resultado = validarCodigo(context, guardado)
        if (resultado == "ok") refrescarCartelito()
        return if (resultado == "ok" || resultado == "sin_conexion") {
            true
        } else {
            revocar(resultado)
            false
        }
    }

    // Validación inicial
    LaunchedEffect(Unit) {
        val guardado = prefs.getString(KEY_CODIGO, null)
        if (guardado.isNullOrBlank()) {
            cargando = false
        } else if (revalidarGuardado()) {
            autorizado = true
            cargando = false
        }
    }

    // Revalidación periódica mientras la app está autorizada
    LaunchedEffect(autorizado) {
        if (!autorizado) return@LaunchedEffect
        while (true) {
            delay(REVALIDAR_CADA_MS)
            if (!revalidarGuardado()) break
        }
    }

    // Revalidación al volver a primer plano
    DisposableEffect(lifecycleOwner, autorizado) {
        if (!autorizado) return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { revalidarGuardado() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

        val fondoVybra = if (BuildConfig.VYBRA_ES_GO) {
        Brush.verticalGradient(
            listOf(Color(0xFF0B1026), Color(0xFF1B1140), Color(0xFF0B1026))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFF0A0618), Color(0xFF2E0A52), Color(0xFF0A0618))
        )
    }
    val colorAcento = if (BuildConfig.VYBRA_ES_GO) Color(0xFFD6336C) else Color(0xFF7B1FE0)

    when {
        accesoAutorizado -> Column(
            modifier = Modifier
                .fillMaxSize()
                .background(fondoVybra)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("✅", fontSize = 64.sp, textAlign = TextAlign.Center)
            Text(
                "Acceso Autorizado",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
            Text(
                "Bienvenido a ${BuildConfig.VYBRA_NOMBRE}",
                color = Color(0xFFB79CFF),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        autorizado -> Box(modifier = Modifier.fillMaxSize()) {
            content()
            val dias = diasRestantes
            val codigoGuardado = prefs.getString(KEY_CODIGO, null)
            if (codigoGuardado != null && (dias == null || dias > 3)) {
                // VYBRA v72: cartelito permanente con el código de acceso (como siempre).
                Text(
                    "📱 $codigoGuardado" + if (dias != null) " · $dias días" else "",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 6.dp, end = 12.dp)
                        .background(Color(0xFF2E0A52), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            if (dias != null && dias in 0..3) {
                val ultimoDia = dias == 0
                val texto = if (ultimoDia) {
                    val horas = horasRestantes ?: 0
                    if (horas <= 1) "Vence en menos de 1 h" else "Vence en $horas h"
                } else if (dias == 1) {
                    "Queda 1 día"
                } else {
                    "Quedan $dias días"
                }
                Text(
                    texto,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 6.dp)
                        .background(
                            if (ultimoDia) Color(0xFFD32F2F) else Color(0xFFEF6C00),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        cargando -> Column(
            modifier = Modifier
                .fillMaxSize()
                .background(fondoVybra)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (BuildConfig.VYBRA_ES_GO) {
                Image(
                    painter = painterResource(R.drawable.vybra_go_brand),
                    contentDescription = "Vybra Go",
                    modifier = Modifier.size(180.dp)
                )
            } else {
                Text(
                    "VYBRA",
                    color = Color.White,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
            }
            CircularProgressIndicator(
                color = colorAcento,
                modifier = Modifier.padding(top = 28.dp)
            )
        }

        else -> Column(
            modifier = Modifier
                .fillMaxSize()
                .background(fondoVybra)
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val t = textos()
            if (BuildConfig.VYBRA_ES_GO) {
                Image(
                    painter = painterResource(R.drawable.vybra_go_brand),
                    contentDescription = "Vybra Go",
                    modifier = Modifier.size(200.dp)
                )
            } else {
                Text(
                    "VYBRA",
                    color = Color.White,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                BuildConfig.VYBRA_TAGLINE,
                color = Color(0xFFB79CFF),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                t.subtitulo,
                color = Color(0xFFE6DCFF),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 22.dp, bottom = 24.dp)
            )
            OutlinedTextField(
                value = codigo,
                onValueChange = { codigo = it.filter { c -> c.isDigit() }.take(8) },
                label = { Text(t.etiqueta) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(
                    fontSize = 24.sp,
                    letterSpacing = 6.sp,
                    textAlign = TextAlign.Center
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorAcento,
                    unfocusedBorderColor = colorAcento,
                    focusedContainerColor = Color(0xFF241243),
                    unfocusedContainerColor = Color(0xFF241243),
                    cursorColor = Color(0xFFB79CFF),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = Color(0xFFB79CFF),
                    unfocusedLabelColor = Color(0xFF9687BE)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let {
                Text(
                    it,
                    color = Color(0xFFFFB3B3),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp)
                )
            }
            Button(
                onClick = {
                    validando = true
                    error = null
                    scope.launch {
                        val r = validarCodigo(context, codigo.trim())
                        validando = false
                        if (r == "ok") {
                            prefs.edit().putString(KEY_CODIGO, codigo.trim()).apply()
                            accesoAutorizado = true
                            delay(900)
                            accesoAutorizado = false
                            autorizado = true
                        } else {
                            error = mensajePara(r)
                        }
                    }
                },
                enabled = codigo.length == 8 && !validando,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorAcento),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(54.dp)
            ) {
                if (validando) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.height(22.dp).padding(end = 10.dp)
                    )
                    Text("Validando…", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        textos().boton.uppercase(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
