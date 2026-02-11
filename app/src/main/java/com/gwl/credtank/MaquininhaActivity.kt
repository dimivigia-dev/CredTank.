package com.gwl.credtank

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.GsonBuilder
import com.google.gson.annotations.SerializedName
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.security.MessageDigest
import java.util.Date
import java.util.UUID

class MaquininhaActivity : AppCompatActivity() {
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var postoLabel: TextView
    private lateinit var subLabel: TextView
    private lateinit var statusChip: TextView
    private lateinit var tokenInput: TextInputEditText
    private lateinit var scanButton: MaterialButton
    private lateinit var clearButton: MaterialButton
    private lateinit var validarButton: MaterialButton
    private lateinit var message: TextView
    private lateinit var resultLabel: TextView
    private lateinit var transacoesList: LinearLayout
    private lateinit var logoutButton: MaterialButton

    private var postoId: String? = null
    private val gson = GsonBuilder().create()
    private val usedTokens = mutableSetOf<String>()
    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            tokenInput.setText(result.contents)
            message.text = "QR lido com sucesso."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maquininha)
        FontManager.applyTo(findViewById(android.R.id.content))

        swipeRefresh = findViewById(R.id.maquininha_swipe)
        postoLabel = findViewById(R.id.maquininha_posto)
        subLabel = findViewById(R.id.maquininha_sub)
        statusChip = findViewById(R.id.maquininha_status_chip)
        tokenInput = findViewById(R.id.maquininha_token)
        scanButton = findViewById(R.id.maquininha_scan)
        clearButton = findViewById(R.id.maquininha_clear)
        validarButton = findViewById(R.id.maquininha_validar)
        message = findViewById(R.id.maquininha_msg)
        resultLabel = findViewById(R.id.maquininha_result)
        transacoesList = findViewById(R.id.maquininha_transacoes_list)
        logoutButton = findViewById(R.id.maquininha_logout)

        postoId = intent.getStringExtra(EXTRA_POSTO_ID)
            ?: SessionManager.getSession(this)?.postoId

        if (postoId.isNullOrBlank()) {
            startActivity(Intent(this, LaunchActivity::class.java))
            finish()
            return
        }

        validarButton.setOnClickListener { handleValidate() }
        scanButton.setOnClickListener { startScan() }
        clearButton.setOnClickListener { clearToken() }
        logoutButton.setOnClickListener { handleLogout() }
        swipeRefresh.setOnRefreshListener { refreshState() }

        refreshState()

        val root = findViewById<android.view.View>(R.id.maquininha_root)
        root?.let { view ->
            view.alpha = 0f
            view.translationY = 18f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(380)
                .setStartDelay(80)
                .start()
        }
    }

    private fun refreshState() {
        swipeRefresh.isRefreshing = true
        ApiClient.fetchState { result ->
            result.onSuccess { state ->
                AppRepository.updateState(state)
                renderHeader()
                renderTransacoes()
                swipeRefresh.isRefreshing = false
            }
            result.onFailure {
                message.text = "Falha ao carregar dados."
                statusChip.text = "Status: offline"
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun renderHeader() {
        val posto = AppRepository.getPosto(postoId)
        postoLabel.text = "Posto: ${posto?.nome ?: "--"}"
        subLabel.text = "Leitor ${posto?.codigoMaquininha ?: ""}"
        statusChip.text = "Status: pronto"
    }

    private fun renderTransacoes() {
        transacoesList.removeAllViews()
        val txs = AppRepository.state.transacoes
            .filter { it.postoId == postoId }
            .sortedByDescending { AppRepository.parseTimestamp(it.timestamp) }
            .take(6)

        if (txs.isEmpty()) {
            addSimpleRow(transacoesList, "Sem transacoes", "Nenhuma leitura recente.")
            return
        }
        txs.forEach { tx ->
            val funcionario = AppRepository.getFuncionario(tx.funcionarioId)
            val statusLabel = when {
                AppRepository.isTxDeclined(tx) -> "Recusada"
                AppRepository.isTxPending(tx) -> "Pendente"
                else -> "Confirmada"
            }
            val title = "${funcionario?.nome ?: "Colaborador"} - ${AppRepository.formatCurrency(tx.valor)}"
            val subtitle = "$statusLabel - ${AppRepository.formatDateShort(tx.timestamp)}"
            addSimpleRow(transacoesList, title, subtitle)
        }
    }

    private fun addSimpleRow(container: LinearLayout, title: String, subtitle: String) {
        val view = layoutInflater.inflate(R.layout.item_simple_line, container, false)
        view.findViewById<TextView>(R.id.item_title).text = title
        view.findViewById<TextView>(R.id.item_subtitle).text = subtitle
        FontManager.applyTo(view)
        container.addView(view)
    }

    private fun handleValidate() {
        val rawToken = tokenInput.text?.toString()?.trim().orEmpty()
        if (rawToken.isBlank()) {
            message.text = "Cole o token para validar."
            statusChip.text = "Status: aguardando"
            return
        }
        val result = validateToken(rawToken)
        if (!result.ok) {
            message.text = result.reason
            resultLabel.text = "Recusado: ${result.reason}"
            statusChip.text = "Status: recusado"
            return
        }
        val payload = result.payload ?: return
        val tx = registrarTransacao(payload)
        usedTokens.add(rawToken)
        message.text = "Transacao registrada."
        val funcionario = AppRepository.getFuncionario(tx.funcionarioId)
        val posto = AppRepository.getPosto(tx.postoId)
        resultLabel.text =
            "Aprovado - ${funcionario?.nome ?: "--"} - ${posto?.nome ?: "--"} - ${AppRepository.formatCurrency(tx.valor)}"
        statusChip.text = "Status: aprovado"

        ApiClient.saveState(AppRepository.state) {
            refreshState()
        }
    }

    private fun startScan() {
        val options = ScanOptions()
        options.setDesiredBarcodeFormats(ScanOptions.QR_CODE)
        options.setPrompt("Aponte a camera para o QR Code")
        options.setBeepEnabled(true)
        options.setOrientationLocked(false)
        scanLauncher.launch(options)
    }

    private fun clearToken() {
        tokenInput.setText("")
        message.text = "Token limpo."
        resultLabel.text = "Aguardando leitura."
        statusChip.text = "Status: aguardando"
    }

    private fun validateToken(rawToken: String): ValidationResult {
        if (usedTokens.contains(rawToken)) {
            return ValidationResult(false, "Token ja utilizado.")
        }
        val parts = rawToken.split(".")
        if (parts.size != 2) {
            return ValidationResult(false, "Token invalido.")
        }
        val payloadJson = try {
            String(android.util.Base64.decode(parts[0], android.util.Base64.NO_WRAP))
        } catch (e: Exception) {
            return ValidationResult(false, "Token corrompido.")
        }
        val signature = signPayload(payloadJson)
        if (signature != parts[1]) {
            return ValidationResult(false, "Assinatura invalida.")
        }
        val payload = try {
            gson.fromJson(payloadJson, TokenPayload::class.java)
        } catch (e: Exception) {
            return ValidationResult(false, "Payload invalido.")
        }
        if (System.currentTimeMillis() > payload.ts + AppRepository.state.validadeMs) {
            return ValidationResult(false, "QR expirado.")
        }
        if (payload.postoId != postoId) {
            return ValidationResult(false, "Token gerado para outro posto.")
        }
        val funcionario = AppRepository.getFuncionario(payload.funcionarioId)
        if (funcionario == null) {
            return ValidationResult(false, "Funcionario nao encontrado.")
        }
        val saldo = AppRepository.saldoFuncionario(funcionario.id)
        if (payload.valor <= 0 || payload.valor > saldo) {
            return ValidationResult(false, "Saldo insuficiente.")
        }
        return ValidationResult(true, "", payload)
    }

    private fun registrarTransacao(payload: TokenPayload): Transacao {
        val tx = Transacao(
            id = "TX-${UUID.randomUUID().toString().take(8).uppercase()}",
            funcionarioId = payload.funcionarioId,
            empresaId = payload.empresaId,
            postoId = payload.postoId,
            valor = payload.valor,
            timestamp = isoFromMillis(payload.ts),
            status = AppRepository.STATUS_PENDING,
            aprovadoEm = nowIso()
        )
        AppRepository.state.transacoes.add(0, tx)
        return tx
    }

    private fun signPayload(payloadJson: String): String {
        val base = payloadJson + SECRET
        val digest = MessageDigest.getInstance("SHA-256").digest(base.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }

    private fun nowIso(): String {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
        format.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }

    private fun isoFromMillis(value: Long): String {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
        format.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return format.format(Date(value))
    }

    private fun handleLogout() {
        SessionManager.clear(this)
        startActivity(Intent(this, LaunchActivity::class.java))
        finish()
    }

    data class TokenPayload(
        @SerializedName("empresa_id") val empresaId: String = "",
        @SerializedName("funcionario_id") val funcionarioId: String = "",
        @SerializedName("posto_id") val postoId: String = "",
        @SerializedName("valor") val valor: Double = 0.0,
        @SerializedName("ts") val ts: Long = 0,
        @SerializedName("nonce") val nonce: String? = null
    )

    data class ValidationResult(
        val ok: Boolean,
        val reason: String,
        val payload: TokenPayload? = null
    )

    companion object {
        const val EXTRA_POSTO_ID = "posto_id"
        private const val SECRET = "CREDTANK-PORTAL-ASSINATURA"
    }
}
