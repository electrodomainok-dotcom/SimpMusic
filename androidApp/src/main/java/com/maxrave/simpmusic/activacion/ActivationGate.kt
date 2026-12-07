package com.maxrave.simpmusic.activacion

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val SUPABASE_URL = "https://kvthbonhaamxmfqmeemi.supabase.co"
private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Imt2dGhib25oYWFteG1mcW1lZW1pIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY2MTQ3MzIsImV4cCI6MjExMjE5MDczMn0.KG6LqYx2YyLzoscX0pWrCy4I9Roi2UpaLVE_jmBF2PE"

private const val PREFS = "activacion"
private const val KEY_CODIGO = "codigo_guardado"

private fun deviceId(context: Context): String =
    Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "sin-id"

private suspend fun validarCodigo(context: Context, codigo: String): String =
    withContext(Dispatchers.IO) {
        try {
            val url = URL("$SUPABASE_URL/rest/v1/rpc/validar_codigo")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", SUPABASE_ANON_KEY)
                setRequestProperty("Authorization", "Bearer $SUPABASE_ANON_KEY")
            }
            val body = JSONObject()
                .put("p_codigo", codigo)
                .put("p_device", deviceId(context))
                .toString()
            conn.outputStream.use { it.write(body.toByteArray()) }
            if (conn.responseCode !in 200..299) return@withContext "sin_conexion"
            val respuesta = conn.inputStream.bufferedReader().readText().trim()
            respuesta.trim('"')
        } catch (e: Exception) {
            "sin_conexion"
        }
    }

private fun mensajePara(resultado: String): String = when (resultado) {
    "no_existe" -> "Ese código no existe. Revisá que esté bien escrito."
    "vencido" -> "Tu código venció. Escribinos por WhatsApp para renovarlo."
    "desactivado" -> "Este código está desactivado. Escribinos por WhatsApp."
    "otro_dispositivo" -> "Este código ya se usa en otro celular."
    else -> "No se pudo validar. Revisá tu conexión e intentá de nuevo."
}

@Composable
fun ActivationGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    var autorizado by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(true) }
    var codigo by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val guardado = prefs.getString(KEY_CODIGO, null)
        if (guardado.isNullOrBlank()) {
            cargando = false
        } else {
            val resultado = validarCodigo(context, guardado)
            if (resultado == "ok" || resultado == "sin_conexion") {
                autorizado = true
            } else {
                error = mensajePara(resultado)
                cargando = false
            }
        }
    }

    when {
        autorizado -> content()
        cargando -> Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) { CircularProgressIndicator() }

        else -> Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Activá tu cuenta", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Ingresá el código que te pasamos por WhatsApp.",
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
            OutlinedTextField(
                value = codigo,
                onValueChange = { codigo = it.uppercase() },
                label = { Text("Código — ej: PV-7K9Q-3M8X") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            Button(
                onClick = {
                    cargando = true
                    error = null
                    scope.launch {
                        val r = validarCodigo(context, codigo.trim())
                        cargando = false
                        if (r == "ok") {
                            prefs.edit().putString(KEY_CODIGO, codigo.trim()).apply()
                            autorizado = true
                        } else {
                            error = mensajePara(r)
                        }
                    }
                },
                enabled = codigo.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
            ) { Text("Ingresar") }
        }
    }
}
