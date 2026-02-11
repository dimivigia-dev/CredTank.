package com.gwl.credtank

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import androidx.core.view.ViewCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.math.BigDecimal
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity : AppCompatActivity() {
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var headerUser: TextView
    private lateinit var greetingHome: TextView
    private lateinit var greetingQr: TextView
    private lateinit var saldoHome: TextView
    private lateinit var limiteHome: TextView
    private lateinit var saldoQr: TextView
    private lateinit var limiteQr: TextView
    private lateinit var balanceToggleHome: ImageButton
    private lateinit var balanceToggleQr: ImageButton
    private lateinit var profileNome: TextView
    private lateinit var profileCpf: TextView
    private lateinit var profileMatricula: TextView
    private lateinit var profileEmpresa: TextView
    private lateinit var profileStatus: TextView
    private lateinit var postoInput: AutoCompleteTextView
    private lateinit var valorInput: TextInputEditText
    private lateinit var gerarButton: MaterialButton
    private lateinit var qrImage: ImageView
    private lateinit var tokenText: TextView
    private lateinit var copyButton: MaterialButton
    private lateinit var qrMessage: TextView
    private lateinit var transacoesList: LinearLayout
    private lateinit var transacoesHomeList: LinearLayout
    private lateinit var postosList: LinearLayout
    private lateinit var logoutButton: MaterialButton
    private lateinit var scrollView: NestedScrollView
    private lateinit var navHome: MaterialButton
    private lateinit var navAbastecer: MaterialButton
    private lateinit var navRelatorios: MaterialButton
    private lateinit var navPostos: MaterialButton
    private lateinit var navConfig: MaterialButton
    private lateinit var sectionHome: LinearLayout
    private lateinit var sectionAbastecer: LinearLayout
    private lateinit var sectionRelatorios: LinearLayout
    private lateinit var sectionPostos: LinearLayout
    private lateinit var sectionConfig: LinearLayout
    private lateinit var passCurrent: TextInputEditText
    private lateinit var passNew: TextInputEditText
    private lateinit var passConfirm: TextInputEditText
    private lateinit var passButton: MaterialButton
    private lateinit var passMsg: TextView
    private lateinit var pinCurrent: TextInputEditText
    private lateinit var pinNew: TextInputEditText
    private lateinit var pinConfirm: TextInputEditText
    private lateinit var pinButton: MaterialButton
    private lateinit var pinMsg: TextView
    private lateinit var supportCall: MaterialButton
    private lateinit var supportMail: MaterialButton
    private lateinit var postoNearest: MaterialButton
    private lateinit var reportStart: TextInputEditText
    private lateinit var reportEnd: TextInputEditText
    private lateinit var reportApply: MaterialButton
    private lateinit var quickQr: MaterialButton
    private lateinit var quickExtrato: MaterialButton
    private lateinit var quickPostos: MaterialButton
    private lateinit var quickSupport: MaterialButton
    private lateinit var limitProgress: LinearProgressIndicator
    private lateinit var kpiPercent: TextView
    private lateinit var kpiGasto: TextView
    private lateinit var kpiLimite: TextView
    private lateinit var kpiSaldo: TextView
    private lateinit var kpiFechamento: TextView
    private lateinit var alertMsg: TextView
    private lateinit var qrSummary: TextView
    private lateinit var tokenTimer: TextView
    private lateinit var shareButton: MaterialButton
    private lateinit var reportSearch: TextInputEditText
    private lateinit var reportFilters: ChipGroup
    private lateinit var filterAll: Chip
    private lateinit var filterOk: Chip
    private lateinit var filterPending: Chip
    private lateinit var filterDeclined: Chip
    private lateinit var postosSearch: TextInputEditText
    private lateinit var toggleBalanceSwitch: MaterialSwitch
    private lateinit var toggleBioSwitch: MaterialSwitch
    private lateinit var toggleNotifSwitch: MaterialSwitch

    private var funcionarioId: String? = null
    private var selectedPostoId: String? = null
    private var generatedToken: String? = null
    private var balanceHidden = false
    private var lastSaldoText: String = ""
    private var lastLimiteText: String = ""
    private var reportStartMs: Long? = null
    private var reportEndMs: Long? = null
    private var pendingTx: Transacao? = null
    private var pendingDialogShownFor: String? = null
    private var reportStatusFilter: ReportStatusFilter = ReportStatusFilter.ALL
    private var reportQuery: String = ""
    private var postosQuery: String = ""
    private var tokenCountdown: CountDownTimer? = null
    private var suppressToggleCallback = false
    private val prefs by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_colaborador)
        FontManager.applyTo(findViewById(android.R.id.content))

        swipeRefresh = findViewById(R.id.colab_swipe)
        headerUser = findViewById(R.id.colab_header_user)
        greetingHome = findViewById(R.id.colab_greeting)
        greetingQr = findViewById(R.id.colab_greeting_qr)
        saldoHome = findViewById(R.id.colab_saldo)
        limiteHome = findViewById(R.id.colab_limite)
        saldoQr = findViewById(R.id.colab_saldo_qr)
        limiteQr = findViewById(R.id.colab_limite_qr)
        balanceToggleHome = findViewById(R.id.colab_balance_toggle)
        balanceToggleQr = findViewById(R.id.colab_balance_toggle_qr)
        profileNome = findViewById(R.id.colab_profile_nome)
        profileCpf = findViewById(R.id.colab_profile_cpf)
        profileMatricula = findViewById(R.id.colab_profile_matricula)
        profileEmpresa = findViewById(R.id.colab_profile_empresa)
        profileStatus = findViewById(R.id.colab_profile_status)
        postoInput = findViewById(R.id.colab_posto)
        valorInput = findViewById(R.id.colab_valor)
        gerarButton = findViewById(R.id.colab_gerar_qr)
        qrImage = findViewById(R.id.colab_qr)
        tokenText = findViewById(R.id.colab_token)
        copyButton = findViewById(R.id.colab_copy)
        qrMessage = findViewById(R.id.colab_qr_msg)
        transacoesList = findViewById(R.id.colab_transacoes_list)
        transacoesHomeList = findViewById(R.id.colab_transacoes_home_list)
        postosList = findViewById(R.id.colab_postos_list)
        logoutButton = findViewById(R.id.colab_logout_top)
        scrollView = findViewById(R.id.colab_scroll)
        navHome = findViewById(R.id.colab_nav_home)
        navAbastecer = findViewById(R.id.colab_nav_abastecer)
        navRelatorios = findViewById(R.id.colab_nav_relatorios)
        navPostos = findViewById(R.id.colab_nav_postos)
        navConfig = findViewById(R.id.colab_nav_config)
        sectionHome = findViewById(R.id.colab_section_home)
        sectionAbastecer = findViewById(R.id.colab_section_abastecer)
        sectionRelatorios = findViewById(R.id.colab_section_relatorios)
        sectionPostos = findViewById(R.id.colab_section_postos)
        sectionConfig = findViewById(R.id.colab_section_config)
        passCurrent = findViewById(R.id.colab_pass_current)
        passNew = findViewById(R.id.colab_pass_new)
        passConfirm = findViewById(R.id.colab_pass_confirm)
        passButton = findViewById(R.id.colab_pass_button)
        passMsg = findViewById(R.id.colab_pass_msg)
        pinCurrent = findViewById(R.id.colab_pin_current)
        pinNew = findViewById(R.id.colab_pin_new)
        pinConfirm = findViewById(R.id.colab_pin_confirm)
        pinButton = findViewById(R.id.colab_pin_button)
        pinMsg = findViewById(R.id.colab_pin_msg)
        supportCall = findViewById(R.id.colab_support_call)
        supportMail = findViewById(R.id.colab_support_mail)
        postoNearest = findViewById(R.id.colab_posto_nearest)
        reportStart = findViewById(R.id.colab_report_start)
        reportEnd = findViewById(R.id.colab_report_end)
        reportApply = findViewById(R.id.colab_report_apply)
        quickQr = findViewById(R.id.colab_quick_qr)
        quickExtrato = findViewById(R.id.colab_quick_extrato)
        quickPostos = findViewById(R.id.colab_quick_postos)
        quickSupport = findViewById(R.id.colab_quick_support)
        limitProgress = findViewById(R.id.colab_limit_progress)
        kpiPercent = findViewById(R.id.colab_kpi_percent)
        kpiGasto = findViewById(R.id.colab_kpi_gasto)
        kpiLimite = findViewById(R.id.colab_kpi_limite)
        kpiSaldo = findViewById(R.id.colab_kpi_saldo)
        kpiFechamento = findViewById(R.id.colab_kpi_fechamento)
        alertMsg = findViewById(R.id.colab_alert_msg)
        qrSummary = findViewById(R.id.colab_qr_summary)
        tokenTimer = findViewById(R.id.colab_token_timer)
        shareButton = findViewById(R.id.colab_share)
        reportSearch = findViewById(R.id.colab_report_search)
        reportFilters = findViewById(R.id.colab_report_filters)
        filterAll = findViewById(R.id.colab_filter_all)
        filterOk = findViewById(R.id.colab_filter_ok)
        filterPending = findViewById(R.id.colab_filter_pending)
        filterDeclined = findViewById(R.id.colab_filter_declined)
        postosSearch = findViewById(R.id.colab_postos_search)
        toggleBalanceSwitch = findViewById(R.id.colab_toggle_balance)
        toggleBioSwitch = findViewById(R.id.colab_toggle_biometria)
        toggleNotifSwitch = findViewById(R.id.colab_toggle_notif)

        valorInput.addTextChangedListener(CurrencyInputWatcher(valorInput))
        postoInput.keyListener = null
        postoInput.setOnClickListener { postoInput.showDropDown() }
        postoInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                postoInput.showDropDown()
            }
        }

        funcionarioId = intent.getStringExtra(EXTRA_FUNCIONARIO_ID)
            ?: SessionManager.getSession(this)?.funcionarioId

        if (funcionarioId.isNullOrBlank()) {
            startActivity(Intent(this, LaunchActivity::class.java))
            finish()
            return
        }

        gerarButton.setOnClickListener { handleGenerateToken() }
        copyButton.setOnClickListener { copyToken() }
        shareButton.setOnClickListener { shareToken() }
        logoutButton.setOnClickListener { handleLogout() }
        passButton.setOnClickListener { handlePasswordUpdate() }
        pinButton.setOnClickListener { handlePinUpdate() }
        balanceToggleHome.setOnClickListener { toggleBalance() }
        balanceToggleQr.setOnClickListener { toggleBalance() }
        supportCall.setOnClickListener { openSupportCall() }
        supportMail.setOnClickListener { openSupportMail() }
        postoNearest.setOnClickListener { handlePostoNearest() }
        reportApply.setOnClickListener { applyReportFilter() }
        quickQr.setOnClickListener { showSection(ColabSection.ABASTECER) }
        quickExtrato.setOnClickListener { showSection(ColabSection.RELATORIOS) }
        quickPostos.setOnClickListener { showSection(ColabSection.POSTOS) }
        quickSupport.setOnClickListener { openSupportCall() }

        reportFilters.setOnCheckedChangeListener { _, checkedId ->
            reportStatusFilter = when (checkedId) {
                R.id.colab_filter_ok -> ReportStatusFilter.CONFIRMED
                R.id.colab_filter_pending -> ReportStatusFilter.PENDING
                R.id.colab_filter_declined -> ReportStatusFilter.DECLINED
                else -> ReportStatusFilter.ALL
            }
            renderTransacoes()
        }
        filterAll.isChecked = true

        reportSearch.addTextChangedListener(SimpleTextWatcher { text ->
            reportQuery = text
            renderTransacoes()
        })

        postosSearch.addTextChangedListener(SimpleTextWatcher { text ->
            postosQuery = text
            renderPostosList()
        })

        toggleBalanceSwitch.isChecked = prefs.getBoolean(PREF_SHOW_BALANCE, true)
        toggleBioSwitch.isChecked = prefs.getBoolean(PREF_BIOMETRIA, true)
        toggleNotifSwitch.isChecked = prefs.getBoolean(PREF_NOTIF, true)
        balanceHidden = !toggleBalanceSwitch.isChecked

        toggleBalanceSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (suppressToggleCallback) return@setOnCheckedChangeListener
            prefs.edit().putBoolean(PREF_SHOW_BALANCE, isChecked).apply()
            balanceHidden = !isChecked
            updateBalanceVisibility()
        }
        toggleBioSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(PREF_BIOMETRIA, isChecked).apply()
        }
        toggleNotifSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(PREF_NOTIF, isChecked).apply()
            updateAlerts()
        }

        swipeRefresh.setOnRefreshListener {
            refreshState()
        }

        valorInput.addTextChangedListener(SimpleTextWatcher { _ ->
            updateQrSummary()
        })

        setupBottomNav()

        val root = findViewById<View>(R.id.colab_root)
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

        refreshState()
    }

    override fun onDestroy() {
        stopTokenCountdown()
        super.onDestroy()
    }

    private fun refreshState() {
        swipeRefresh.isRefreshing = true
        ApiClient.fetchState { result ->
            result.onFailure {
                qrMessage.text = "Falha ao carregar dados."
                swipeRefresh.isRefreshing = false
            }
            result.onSuccess { state ->
                AppRepository.updateState(state)
                renderAll()
                refreshPending()
                passMsg.text = ""
                pinMsg.text = ""
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun setupBottomNav() {
        navHome.setOnClickListener { showSection(ColabSection.HOME) }
        navAbastecer.setOnClickListener { showSection(ColabSection.ABASTECER) }
        navRelatorios.setOnClickListener { showSection(ColabSection.RELATORIOS) }
        navPostos.setOnClickListener { showSection(ColabSection.POSTOS) }
        navConfig.setOnClickListener { showSection(ColabSection.CONFIG) }
        showSection(ColabSection.HOME)
    }

    private fun showSection(section: ColabSection) {
        sectionHome.visibility = if (section == ColabSection.HOME) View.VISIBLE else View.GONE
        sectionAbastecer.visibility = if (section == ColabSection.ABASTECER) View.VISIBLE else View.GONE
        sectionRelatorios.visibility = if (section == ColabSection.RELATORIOS) View.VISIBLE else View.GONE
        sectionPostos.visibility = if (section == ColabSection.POSTOS) View.VISIBLE else View.GONE
        sectionConfig.visibility = if (section == ColabSection.CONFIG) View.VISIBLE else View.GONE

        navHome.isSelected = section == ColabSection.HOME
        navAbastecer.isSelected = section == ColabSection.ABASTECER
        navRelatorios.isSelected = section == ColabSection.RELATORIOS
        navPostos.isSelected = section == ColabSection.POSTOS
        navConfig.isSelected = section == ColabSection.CONFIG

        scrollView.post { scrollView.smoothScrollTo(0, 0) }
    }

    private fun renderAll() {
        val funcionario = AppRepository.getFuncionario(funcionarioId)
        val empresa = AppRepository.getEmpresa(funcionario?.empresaId)
        val nome = funcionario?.nome ?: "Colaborador"
        val empresaNome = empresa?.nome ?: "--"
        headerUser.text = nome
        greetingHome.text = "Ola, $nome"
        greetingQr.text = "Ola, $nome"
        profileNome.text = nome
        profileCpf.text = funcionario?.cpf ?: "--"
        profileMatricula.text = funcionario?.matricula ?: "--"
        profileEmpresa.text = empresaNome
        profileStatus.text = if (funcionario?.ativo == true) "Ativo" else "Inativo"
        val limite = AppRepository.limiteFuncionario(funcionarioId)
        val gasto = AppRepository.gastoFuncionario(funcionarioId)
        val saldo = AppRepository.saldoFuncionario(funcionarioId)
        lastSaldoText = AppRepository.formatCurrency(saldo)
        lastLimiteText = "Limite: ${AppRepository.formatCurrency(limite)}"
        updateBalanceVisibility()
        kpiGasto.text = "Gasto no mes: ${AppRepository.formatCurrency(gasto)}"
        kpiLimite.text = "Limite mensal: ${AppRepository.formatCurrency(limite)}"
        kpiSaldo.text = "Saldo restante: ${AppRepository.formatCurrency(saldo)}"
        val percent = if (limite > 0) ((gasto / limite) * 100).toInt() else 0
        limitProgress.progress = percent.coerceIn(0, 100)
        kpiPercent.text = "$percent% utilizado"
        val fechamentoDia = empresa?.fechamento?.let { AppRepository.parseFechamentoDia(it) }
        kpiFechamento.text = if (fechamentoDia != null) {
            "Fechamento: dia $fechamentoDia"
        } else {
            "Fechamento: --"
        }
        updateQrSummary()
        updateAlerts()
        renderPostos()
        renderTransacoes()
        renderPostosList()
    }

    private fun toggleBalance() {
        balanceHidden = !balanceHidden
        suppressToggleCallback = true
        toggleBalanceSwitch.isChecked = !balanceHidden
        suppressToggleCallback = false
        prefs.edit().putBoolean(PREF_SHOW_BALANCE, !balanceHidden).apply()
        updateBalanceVisibility()
    }

    private fun updateBalanceVisibility() {
        val saldoDisplay = if (balanceHidden) "R$ ***" else lastSaldoText
        val limiteDisplay = if (balanceHidden) "Limite: R$ ***" else lastLimiteText
        saldoHome.text = saldoDisplay
        saldoQr.text = saldoDisplay
        limiteHome.text = limiteDisplay
        limiteQr.text = limiteDisplay
        val icon = if (balanceHidden) R.drawable.ic_eye_off else R.drawable.ic_eye_on
        balanceToggleHome.setImageResource(icon)
        balanceToggleQr.setImageResource(icon)
    }

    private fun renderPostos() {
        val funcionario = AppRepository.getFuncionario(funcionarioId)
        val empresaId = funcionario?.empresaId
        val postos = AppRepository.getPostosByConvenio(empresaId)
        val labels = postos.map { it.nome }
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        postoInput.setAdapter(adapter)
        postoInput.setOnItemClickListener { _, _, position, _ ->
            selectedPostoId = postos.getOrNull(position)?.id
            updateQrSummary()
        }
        if (postos.isNotEmpty() && selectedPostoId == null) {
            selectedPostoId = postos.first().id
            postoInput.setText(postos.first().nome, false)
        }
        updateQrSummary()
    }

    private fun renderTransacoes() {
        transacoesHomeList.removeAllViews()
        transacoesList.removeAllViews()
        val funcionario = AppRepository.getFuncionario(funcionarioId)
        val empresaId = funcionario?.empresaId
        val base = AppRepository.state.transacoes
            .filter { it.funcionarioId == funcionarioId }
            .let { AppRepository.filterTransacoesByConvenio(it, empresaId) }
            .sortedByDescending { AppRepository.parseTimestamp(it.timestamp) }

        val homeTransacoes = base.take(5)
        val reportTransacoes = applyReportFilters(filterByReportRange(base))

        renderTransacoesList(transacoesHomeList, homeTransacoes)
        renderTransacoesList(transacoesList, reportTransacoes)
    }

    private fun renderTransacoesList(container: LinearLayout, transacoes: List<Transacao>) {
        if (transacoes.isEmpty()) {
            addSimpleRow(container, "Sem transacoes", "Nenhuma movimentacao encontrada.")
            return
        }
        transacoes.forEach { tx ->
            val posto = AppRepository.getPosto(tx.postoId)
            val status = when {
                AppRepository.isTxDeclined(tx) -> TxStatus.DECLINED
                AppRepository.isTxPending(tx) -> TxStatus.PENDING
                else -> TxStatus.CONFIRMED
            }
            val statusLabel = when (status) {
                TxStatus.DECLINED -> "Recusada"
                TxStatus.PENDING -> "Pendente"
                TxStatus.CONFIRMED -> "Confirmada"
            }
            val title = "${posto?.nome ?: "Posto"} - ${AppRepository.formatCurrency(tx.valor)}"
            val subtitle = "$statusLabel - ${AppRepository.formatDateShort(tx.timestamp)}"
            addSimpleRow(container, title, subtitle, status)
        }
    }


    private fun applyReportFilter() {
        reportStartMs = parseReportDate(reportStart.text?.toString(), false)
        reportEndMs = parseReportDate(reportEnd.text?.toString(), true)
        renderTransacoes()
    }

    private fun filterByReportRange(transacoes: List<Transacao>): List<Transacao> {
        val start = reportStartMs
        val end = reportEndMs
        if (start == null && end == null) return transacoes
        return transacoes.filter { tx ->
            val ts = AppRepository.parseTimestamp(tx.timestamp)
            (start == null || ts >= start) && (end == null || ts <= end)
        }
    }

    private fun applyReportFilters(transacoes: List<Transacao>): List<Transacao> {
        var filtered = when (reportStatusFilter) {
            ReportStatusFilter.CONFIRMED -> transacoes.filter { AppRepository.isTxConfirmed(it) }
            ReportStatusFilter.PENDING -> transacoes.filter { AppRepository.isTxPending(it) }
            ReportStatusFilter.DECLINED -> transacoes.filter { AppRepository.isTxDeclined(it) }
            ReportStatusFilter.ALL -> transacoes
        }
        val query = reportQuery.trim().lowercase(Locale.getDefault())
        if (query.isNotBlank()) {
            filtered = filtered.filter { tx ->
                val posto = AppRepository.getPosto(tx.postoId)
                val content = listOf(
                    posto?.nome,
                    AppRepository.formatCurrency(tx.valor),
                    tx.id
                ).joinToString(" ").lowercase(Locale.getDefault())
                content.contains(query)
            }
        }
        return filtered
    }

    private fun parseReportDate(value: String?, endOfDay: Boolean): Long? {
        if (value.isNullOrBlank()) return null
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = format.parse(value) ?: return null
            val base = date.time
            if (endOfDay) base + 86_399_999 else base
        } catch (_: Exception) {
            Toast.makeText(this, "Data invalida.", Toast.LENGTH_SHORT).show()
            null
        }
    }

    private fun openSupportCall() {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:08001234567"))
        startActivity(intent)
    }

    private fun openSupportMail() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:suporte@credtank.com"))
        startActivity(intent)
    }

    private fun handlePostoNearest() {
        Toast.makeText(this, "Localizacao sera habilitada em breve.", Toast.LENGTH_SHORT).show()
    }

    private fun renderPostosList() {
        postosList.removeAllViews()
        val funcionario = AppRepository.getFuncionario(funcionarioId)
        val empresaId = funcionario?.empresaId
        val postos = AppRepository.getPostosByConvenio(empresaId)
        val query = postosQuery.trim().lowercase(Locale.getDefault())
        val filtered = if (query.isBlank()) {
            postos
        } else {
            postos.filter { posto ->
                posto.nome.lowercase(Locale.getDefault()).contains(query) ||
                    (posto.cnpj?.lowercase(Locale.getDefault())?.contains(query) == true)
            }
        }
        if (filtered.isEmpty()) {
            addSimpleRow(postosList, "Sem postos", "Nenhum posto conveniado.")
            return
        }
        filtered.forEach { posto ->
            val subtitle = posto.cnpj ?: "CNPJ nao informado"
            addSimpleRow(postosList, posto.nome, subtitle)
        }
    }

    private fun addSimpleRow(
        container: LinearLayout,
        title: String,
        subtitle: String,
        status: TxStatus? = null
    ) {
        val view = layoutInflater.inflate(R.layout.item_simple_line, container, false)
        view.findViewById<TextView>(R.id.item_title).text = title
        view.findViewById<TextView>(R.id.item_subtitle).text = subtitle
        val dot = view.findViewById<View>(R.id.item_status_dot)
        if (status == null) {
            dot.visibility = View.GONE
        } else {
            val colorRes = when (status) {
                TxStatus.CONFIRMED -> R.color.credtank_success
                TxStatus.PENDING -> R.color.credtank_warning
                TxStatus.DECLINED -> R.color.credtank_error
            }
            dot.visibility = View.VISIBLE
            val color = ContextCompat.getColor(this, colorRes)
            ViewCompat.setBackgroundTintList(dot, ColorStateList.valueOf(color))
        }
        FontManager.applyTo(view)
        container.addView(view)
    }

    private fun refreshPending() {
        val id = funcionarioId ?: return
        ApiClient.fetchPending(id) { result ->
            result.onSuccess { pending ->
                if (pending != null) {
                    mergePendingTx(pending)
                    pendingTx = pending
                    maybePromptPending(pending)
                } else {
                    pendingTx = null
                    pendingDialogShownFor = null
                }
                renderTransacoes()
                updateAlerts()
            }
            result.onFailure {
            }
        }
    }

    private fun mergePendingTx(tx: Transacao) {
        val existingIndex = AppRepository.state.transacoes.indexOfFirst { it.id == tx.id }
        if (existingIndex >= 0) {
            val existing = AppRepository.state.transacoes[existingIndex]
            if (existing.status != AppRepository.STATUS_PENDING && tx.status == AppRepository.STATUS_PENDING) {
                return
            }
            AppRepository.state.transacoes[existingIndex] = tx
        } else {
            AppRepository.state.transacoes.add(0, tx)
        }
    }

    private fun maybePromptPending(tx: Transacao) {
        if (pendingDialogShownFor == tx.id) return
        pendingDialogShownFor = tx.id
        val posto = AppRepository.getPosto(tx.postoId)
        val view = layoutInflater.inflate(R.layout.dialog_pending, null)
        FontManager.applyTo(view)
        val info = view.findViewById<TextView>(R.id.pending_info)
        val pinInput = view.findViewById<TextInputEditText>(R.id.pending_pin)
        info.text = "Posto: ${posto?.nome ?: "--"} - Valor: ${AppRepository.formatCurrency(tx.valor)}"
        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Confirmar transacao")
            .setView(view)
            .setCancelable(true)
            .setPositiveButton("Aprovar") { _, _ ->
                handlePendingDecision(tx, true, pinInput.text?.toString())
            }
            .setNegativeButton("Recusar") { _, _ ->
                handlePendingDecision(tx, false, pinInput.text?.toString())
            }
            .setNeutralButton("Agora nao") { _, _ ->
                pendingDialogShownFor = null
            }
            .show()
        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)?.isAllCaps = false
        dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE)?.isAllCaps = false
        dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL)?.isAllCaps = false
    }

    private fun handlePendingDecision(tx: Transacao, approve: Boolean, pinRaw: String?) {
        val auth = AppRepository.getColaboradorAuthByFuncionarioId(funcionarioId)
        if (auth?.senhaTransacao.isNullOrBlank()) {
            Toast.makeText(this, "Senha de transacao nao cadastrada.", Toast.LENGTH_SHORT).show()
            pendingDialogShownFor = null
            return
        }
        val pin = pinRaw?.trim().orEmpty()
        if (pin.isBlank()) {
            Toast.makeText(this, "Informe a senha de transacao.", Toast.LENGTH_SHORT).show()
            pendingDialogShownFor = null
            return
        }
        if (auth?.senhaTransacao != pin) {
            Toast.makeText(this, "Senha de transacao incorreta.", Toast.LENGTH_SHORT).show()
            pendingDialogShownFor = null
            return
        }
        tx.status = if (approve) AppRepository.STATUS_CONFIRMED else AppRepository.STATUS_DECLINED
        if (approve) {
            tx.confirmadoEm = nowIso()
        } else {
            tx.recusadoEm = nowIso()
        }
        ApiClient.saveState(AppRepository.state) {
            refreshState()
        }
    }

    private fun handleGenerateToken() {
        val funcionario = AppRepository.getFuncionario(funcionarioId)
        if (funcionario == null) {
            qrMessage.text = "Funcionario nao encontrado."
            return
        }
        val empresaId = funcionario.empresaId ?: ""
        val postoId = selectedPostoId ?: ""
        if (postoId.isBlank()) {
            qrMessage.text = "Selecione um posto."
            return
        }
        val rawValue = valorInput.text?.toString()?.trim().orEmpty()
        val valor = parseCurrency(rawValue)
        if (valor <= 0) {
            qrMessage.text = "Informe um valor valido."
            return
        }
        val saldo = AppRepository.saldoFuncionario(funcionarioId)
        if (valor > saldo) {
            qrMessage.text = "Valor acima do saldo disponivel."
            return
        }
        val ts = System.currentTimeMillis()
        val nonce = UUID.randomUUID().toString().take(8)
        val payloadJson = buildPayloadJson(
            empresaId = empresaId,
            funcionarioId = funcionario.id,
            postoId = postoId,
            valor = valor,
            ts = ts,
            nonce = nonce
        )
        val signature = signPayload(payloadJson)
        val token = "${base64Encode(payloadJson)}.$signature"
        generatedToken = token
        renderToken(token)
        qrMessage.text = "QR gerado com sucesso."
    }

    private fun renderToken(token: String) {
        stopTokenCountdown()
        val bitmap = generateQrBitmap(token, 360, 360)
        qrImage.setImageBitmap(bitmap)
        qrImage.visibility = View.VISIBLE
        tokenText.text = token
        tokenText.visibility = View.VISIBLE
        copyButton.visibility = View.VISIBLE
        shareButton.visibility = View.VISIBLE
        tokenTimer.visibility = View.VISIBLE
        startTokenCountdown()
    }

    private fun startTokenCountdown() {
        val totalMs = AppRepository.state.validadeMs
        if (totalMs <= 0) {
            tokenTimer.text = "Validade: --"
            return
        }
        tokenCountdown = object : CountDownTimer(totalMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000).coerceAtLeast(0)
                tokenTimer.text = "Validade: ${seconds}s"
            }

            override fun onFinish() {
                tokenTimer.text = "QR expirado"
            }
        }.start()
    }

    private fun stopTokenCountdown() {
        tokenCountdown?.cancel()
        tokenCountdown = null
    }

    private fun copyToken() {
        val token = generatedToken ?: return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("CredTank Token", token))
        qrMessage.text = "Token copiado."
    }

    private fun shareToken() {
        val token = generatedToken ?: return
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, token)
        startActivity(Intent.createChooser(intent, "Compartilhar token"))
    }

    private fun handleLogout() {
        stopTokenCountdown()
        SessionManager.clear(this)
        startActivity(Intent(this, LaunchActivity::class.java))
        finish()
    }

    private fun handlePasswordUpdate() {
        val auth = AppRepository.getColaboradorAuthByFuncionarioId(funcionarioId)
        if (auth == null) {
            passMsg.text = "Cadastro nao encontrado."
            return
        }
        val current = passCurrent.text?.toString()?.trim().orEmpty()
        val newPass = passNew.text?.toString()?.trim().orEmpty()
        val confirm = passConfirm.text?.toString()?.trim().orEmpty()
        if (newPass.isBlank() || confirm.isBlank()) {
            passMsg.text = "Preencha a nova senha e confirme."
            return
        }
        if (!auth.senha.isNullOrBlank()) {
            if (current.isBlank()) {
                passMsg.text = "Informe a senha atual."
                return
            }
            if (auth.senha != current) {
                passMsg.text = "Senha atual incorreta."
                return
            }
        }
        if (newPass.length < 4) {
            passMsg.text = "Nova senha muito curta."
            return
        }
        if (newPass != confirm) {
            passMsg.text = "Confirmacao nao confere."
            return
        }
        auth.senha = newPass
        passMsg.text = "Senha atualizada."
        ApiClient.saveState(AppRepository.state) {}
    }

    private fun handlePinUpdate() {
        val auth = AppRepository.getColaboradorAuthByFuncionarioId(funcionarioId)
        if (auth == null) {
            pinMsg.text = "Cadastro nao encontrado."
            return
        }
        val current = pinCurrent.text?.toString()?.trim().orEmpty()
        val newPin = pinNew.text?.toString()?.trim().orEmpty()
        val confirm = pinConfirm.text?.toString()?.trim().orEmpty()
        if (newPin.isBlank() || confirm.isBlank()) {
            pinMsg.text = "Preencha a nova senha e confirme."
            return
        }
        if (!Regex("^\\d{4}$").matches(newPin)) {
            pinMsg.text = "Senha deve ter 4 digitos."
            return
        }
        if (newPin != confirm) {
            pinMsg.text = "Confirmacao nao confere."
            return
        }
        if (!auth.senhaTransacao.isNullOrBlank()) {
            if (current.isBlank()) {
                pinMsg.text = "Informe a senha atual."
                return
            }
            if (auth.senhaTransacao != current) {
                pinMsg.text = "Senha atual incorreta."
                return
            }
        }
        auth.senhaTransacao = newPin
        pinMsg.text = "Senha de transacao atualizada."
        ApiClient.saveState(AppRepository.state) {}
    }

    private fun updateQrSummary() {
        val posto = selectedPostoId?.let { AppRepository.getPosto(it) }
        val rawValue = valorInput.text?.toString()?.trim().orEmpty()
        val valor = parseCurrency(rawValue)
        val saldo = AppRepository.saldoFuncionario(funcionarioId)
        val postoLabel = posto?.nome ?: "--"
        if (postoLabel == "--" && valor <= 0) {
            qrSummary.text = "Selecione um posto e valor para gerar."
            return
        }
        val valorLabel = if (valor > 0) AppRepository.formatCurrency(valor) else "--"
        qrSummary.text = "Posto: $postoLabel - Valor: $valorLabel - Saldo: ${AppRepository.formatCurrency(saldo)}"
    }

    private fun updateAlerts() {
        if (!prefs.getBoolean(PREF_NOTIF, true)) {
            alertMsg.text = "Alertas desativados nas preferencias."
            return
        }
        val limite = AppRepository.limiteFuncionario(funcionarioId)
        val saldo = AppRepository.saldoFuncionario(funcionarioId)
        if (pendingTx != null) {
            alertMsg.text = "Existe uma transacao pendente aguardando confirmacao."
            return
        }
        if (limite > 0 && saldo / limite <= 0.2) {
            alertMsg.text = "Seu saldo esta baixo. Considere ajustar o limite."
            return
        }
        alertMsg.text = "Nenhum alerta no momento."
    }

    private fun signPayload(payloadJson: String): String {
        val base = payloadJson + SECRET
        val digest = MessageDigest.getInstance("SHA-256").digest(base.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }

    private fun base64Encode(text: String): String {
        return android.util.Base64.encodeToString(text.toByteArray(), android.util.Base64.NO_WRAP)
    }

    private fun buildPayloadJson(
        empresaId: String,
        funcionarioId: String,
        postoId: String,
        valor: Double,
        ts: Long,
        nonce: String
    ): String {
        return buildString {
            append('{')
            append("\"empresa_id\":\"").append(jsonEscape(empresaId)).append("\",")
            append("\"funcionario_id\":\"").append(jsonEscape(funcionarioId)).append("\",")
            append("\"posto_id\":\"").append(jsonEscape(postoId)).append("\",")
            append("\"valor\":").append(formatJsonNumber(valor)).append(',')
            append("\"ts\":").append(ts).append(',')
            append("\"nonce\":\"").append(jsonEscape(nonce)).append("\"")
            append('}')
        }
    }

    private fun formatJsonNumber(value: Double): String {
        if (value == value.toLong().toDouble()) {
            return value.toLong().toString()
        }
        val normalized = BigDecimal.valueOf(value).stripTrailingZeros()
        return normalized.toPlainString()
    }

    private fun jsonEscape(value: String): String {
        val out = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> out.append("\\\\")
                '"' -> out.append("\\\"")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        out.append(String.format("\\u%04x", ch.code))
                    } else {
                        out.append(ch)
                    }
                }
            }
        }
        return out.toString()
    }

    private fun generateQrBitmap(text: String, width: Int, height: Int): Bitmap {
        val matrix: BitMatrix = MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        for (x in 0 until width) {
            for (y in 0 until height) {
                bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    private fun parseCurrency(value: String): Double {
        if (value.isBlank()) return 0.0
        val cleaned = value.replace("R$", "", true).replace(".", "").replace(",", ".")
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    private fun nowIso(): String {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
        format.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }

    private enum class ColabSection {
        HOME,
        ABASTECER,
        RELATORIOS,
        POSTOS,
        CONFIG
    }

    private enum class TxStatus {
        CONFIRMED,
        PENDING,
        DECLINED
    }

    private enum class ReportStatusFilter {
        ALL,
        CONFIRMED,
        PENDING,
        DECLINED
    }

    private class SimpleTextWatcher(private val onChange: (String) -> Unit) : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            onChange(s?.toString().orEmpty())
        }
    }

    companion object {
        const val EXTRA_FUNCIONARIO_ID = "funcionario_id"
        private const val SECRET = "CREDTANK-PORTAL-ASSINATURA"
        private const val PREFS_NAME = "credtank_prefs"
        private const val PREF_SHOW_BALANCE = "show_balance"
        private const val PREF_BIOMETRIA = "biometria_enabled"
        private const val PREF_NOTIF = "notif_enabled"
    }
}
