package com.gwl.credtank

import android.os.Handler
import android.os.Looper
import com.google.gson.GsonBuilder
import okhttp3.CacheControl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

object ApiClient {
    private const val BASE_URL = "https://credtank.dimivigmonitoramento.com/api/state.php"
    private val client = OkHttpClient()
    private val gson = GsonBuilder().setLenient().create()
    private val handler = Handler(Looper.getMainLooper())
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun fetchState(callback: (Result<AppState>) -> Unit) {
        Thread {
            try {
                val request = Request.Builder()
                    .url(BASE_URL)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Erro HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = gson.fromJson(body, ApiResponse::class.java)
                    if (parsed?.ok != true) {
                        throw IOException(parsed?.error ?: "Falha ao carregar estado")
                    }
                    val state = parsed.data ?: AppState()
                    handler.post { callback(Result.success(state)) }
                }
            } catch (e: Exception) {
                handler.post { callback(Result.failure(e)) }
            }
        }.start()
    }

    fun fetchPending(funcionarioId: String, callback: (Result<Transacao?>) -> Unit) {
        Thread {
            try {
                val url = "$BASE_URL?pending_for=$funcionarioId&ts=${System.currentTimeMillis()}"
                val request = Request.Builder()
                    .url(url)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Erro HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = gson.fromJson(body, PendingResponse::class.java)
                    if (parsed?.ok != true) {
                        throw IOException(parsed?.error ?: "Falha ao consultar pendente")
                    }
                    handler.post { callback(Result.success(parsed.pending)) }
                }
            } catch (e: Exception) {
                handler.post { callback(Result.failure(e)) }
            }
        }.start()
    }

    fun saveState(state: AppState, callback: (Result<Unit>) -> Unit) {
        Thread {
            try {
                val payload = mapOf(
                    "limitePadrao" to state.limitePadrao,
                    "validadeMs" to state.validadeMs,
                    "empresas" to state.empresas,
                    "postos" to state.postos,
                    "funcionarios" to state.funcionarios,
                    "usuarios" to state.usuarios,
                    "colaboradoresAuth" to state.colaboradoresAuth,
                    "transacoes" to state.transacoes,
                    "logs" to state.logs
                )
                val json = gson.toJson(payload)
                val request = Request.Builder()
                    .url(BASE_URL)
                    .post(json.toRequestBody(jsonMedia))
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Erro HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = gson.fromJson(body, ApiResponse::class.java)
                    if (parsed?.ok != true) {
                        throw IOException(parsed?.error ?: "Falha ao salvar estado")
                    }
                    handler.post { callback(Result.success(Unit)) }
                }
            } catch (e: Exception) {
                handler.post { callback(Result.failure(e)) }
            }
        }.start()
    }
}
