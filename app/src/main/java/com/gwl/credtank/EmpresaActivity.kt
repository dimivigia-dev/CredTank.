package com.gwl.credtank

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class EmpresaActivity : AppCompatActivity() {
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var empresaNome: TextView
    private lateinit var empresaSub: TextView
    private lateinit var mesInput: AutoCompleteTextView
    private lateinit var aplicarButton: MaterialButton
    private lateinit var kpiFuncionarios: TextView
    private lateinit var kpiTransacoes: TextView
    private lateinit var kpiTotal: TextView
    private lateinit var kpiLimite: TextView
    private lateinit var kpiSaldo: TextView
    private lateinit var kpiPercent: TextView
    private lateinit var resumoTotal: TextView
    private lateinit var limitProgress: LinearProgressIndicator
    private lateinit var convenioList: LinearLayout
    private lateinit var convenioSave: MaterialButton
    private lateinit var convenioMsg: TextView
    private lateinit var consumoList: LinearLayout
    private lateinit var postosTopList: LinearLayout
    private lateinit var shareButton: MaterialButton
    private lateinit var logoutButton: MaterialButton

    private var empresaId: String? = null
    private val monthOptions = mutableListOf<MonthOption>()
    private var selectedMonth: MonthOption? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_empresa)
        FontManager.applyTo(findViewById(android.R.id.content))

        swipeRefresh = findViewById(R.id.empresa_swipe)
        empresaNome = findViewById(R.id.empresa_nome)
        empresaSub = findViewById(R.id.empresa_sub)
        mesInput = findViewById(R.id.empresa_mes)
        aplicarButton = findViewById(R.id.empresa_aplicar)
        kpiFuncionarios = findViewById(R.id.empresa_kpi_funcionarios)
        kpiTransacoes = findViewById(R.id.empresa_kpi_transacoes)
        kpiTotal = findViewById(R.id.empresa_kpi_total)
        kpiLimite = findViewById(R.id.empresa_kpi_limite)
        kpiSaldo = findViewById(R.id.empresa_kpi_saldo)
        kpiPercent = findViewById(R.id.empresa_kpi_percent)
        resumoTotal = findViewById(R.id.empresa_resumo_total)
        limitProgress = findViewById(R.id.empresa_limit_progress)
        convenioList = findViewById(R.id.empresa_convenio_list)
        convenioSave = findViewById(R.id.empresa_convenio_save)
        convenioMsg = findViewById(R.id.empresa_convenio_msg)
        consumoList = findViewById(R.id.empresa_consumo_list)
        postosTopList = findViewById(R.id.empresa_posto_list)
        shareButton = findViewById(R.id.empresa_share)
        logoutButton = findViewById(R.id.empresa_logout)

        empresaId = intent.getStringExtra(EXTRA_EMPRESA_ID)
            ?: SessionManager.getSession(this)?.empresaId

        if (empresaId.isNullOrBlank()) {
            startActivity(Intent(this, LaunchActivity::class.java))
            finish()
            return
        }

        aplicarButton.setOnClickListener { renderDashboard() }
        convenioSave.setOnClickListener { handleConvenioSave() }
        shareButton.setOnClickListener { shareResumo() }
        logoutButton.setOnClickListener { handleLogout() }

        swipeRefresh.setOnRefreshListener { refreshState() }

        refreshState()

        val root = findViewById<android.view.View>(R.id.empresa_root)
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
                setupMonthOptions()
                renderDashboard()
                swipeRefresh.isRefreshing = false
            }
            result.onFailure {
                convenioMsg.text = "Falha ao carregar dados."
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun setupMonthOptions() {
        monthOptions.clear()
        val now = Calendar.getInstance()
        for (i in 0..11) {
            val cal = Calendar.getInstance().apply { time = now.time; add(Calendar.MONTH, -i) }
            val label = SimpleDateFormat("MM/yyyy", Locale("pt", "BR")).format(cal.time)
            val start = Calendar.getInstance().apply {
                set(Calendar.YEAR, cal.get(Calendar.YEAR))
                set(Calendar.MONTH, cal.get(Calendar.MONTH))
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val end = Calendar.getInstance().apply {
                set(Calendar.YEAR, cal.get(Calendar.YEAR))
                set(Calendar.MONTH, cal.get(Calendar.MONTH))
                set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
            monthOptions.add(MonthOption(label, start, end))
        }
        val labels = monthOptions.map { it.label }
        mesInput.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, labels))
        if (selectedMonth == null && monthOptions.isNotEmpty()) {
            selectedMonth = monthOptions.first()
            mesInput.setText(monthOptions.first().label, false)
        }
        mesInput.setOnItemClickListener { _, _, position, _ ->
            selectedMonth = monthOptions.getOrNull(position)
        }
    }

    private fun renderDashboard() {
        val empresa = AppRepository.getEmpresa(empresaId)
        empresaNome.text = empresa?.nome ?: "Empresa"
        empresaSub.text = empresa?.cnpj?.let { "CNPJ: $it" } ?: "Dashboard corporativo"

        val funcionarios = AppRepository.state.funcionarios.filter { it.empresaId == empresaId }
        val funcionariosAtivos = funcionarios.filter { it.ativo }
        val rangeStart = selectedMonth?.start
        val rangeEnd = selectedMonth?.end
        var transacoes = AppRepository.state.transacoes.filter { tx ->
            tx.empresaId == empresaId &&
                (rangeStart == null || AppRepository.parseTimestamp(tx.timestamp) >= rangeStart) &&
                (rangeEnd == null || AppRepository.parseTimestamp(tx.timestamp) <= rangeEnd)
        }
        transacoes = AppRepository.filterTransacoesByConvenio(transacoes, empresaId)
        val transacoesConfirmadas = transacoes.filter { AppRepository.isTxConfirmed(it) }
        val total = transacoesConfirmadas.sumOf { it.valor }
        val limiteTotal = funcionarios.sumOf { AppRepository.limiteFuncionario(it.id) }
        val saldoTotal = kotlin.math.max(0.0, limiteTotal - total)
        val percent = if (limiteTotal > 0) ((total / limiteTotal) * 100).toInt() else 0

        kpiFuncionarios.text = "Funcionarios ativos: ${funcionariosAtivos.size}"
        kpiTransacoes.text = "Transacoes no mes: ${transacoesConfirmadas.size}"
        kpiTotal.text = "Total consumido: ${AppRepository.formatCurrency(total)}"
        kpiLimite.text = "Limite total: ${AppRepository.formatCurrency(limiteTotal)}"
        kpiSaldo.text = "Saldo estimado: ${AppRepository.formatCurrency(saldoTotal)}"
        limitProgress.progress = percent.coerceIn(0, 100)
        kpiPercent.text = "$percent% utilizado"
        resumoTotal.text = "Total consumido: ${AppRepository.formatCurrency(total)}"

        renderConvenioList()
        renderConsumoList(funcionarios, transacoesConfirmadas)
        renderTopPostos(transacoesConfirmadas)
    }

    private fun renderConvenioList() {
        convenioList.removeAllViews()
        val empresa = AppRepository.getEmpresa(empresaId)
        if (empresa == null) {
            convenioMsg.text = "Empresa nao encontrada."
            return
        }
        val ids = AppRepository.getEmpresaConvenioIds(empresaId)
        val allowed = ids?.toSet() ?: AppRepository.state.postos.map { it.id }.toSet()
        AppRepository.state.postos.forEach { posto ->
            val checkbox = CheckBox(this).apply {
                text = "${posto.nome} - ${posto.cnpj ?: "CNPJ nao informado"}"
                tag = posto.id
                isChecked = allowed.contains(posto.id)
            }
            convenioList.addView(checkbox)
        }
        if (ids != null && ids.isEmpty()) {
            convenioMsg.text = "Nenhum posto selecionado."
        } else {
            convenioMsg.text = ""
        }
    }

    private fun handleConvenioSave() {
        val empresa = AppRepository.getEmpresa(empresaId) ?: return
        val selected = mutableListOf<String>()
        for (i in 0 until convenioList.childCount) {
            val view = convenioList.getChildAt(i)
            if (view is CheckBox && view.isChecked) {
                val id = view.tag as? String
                if (!id.isNullOrBlank()) {
                    selected.add(id)
                }
            }
        }
        empresa.postosConvenio = selected
        convenioMsg.text = if (selected.isEmpty()) {
            "Nenhum posto selecionado."
        } else {
            "Postos conveniados atualizados."
        }
        ApiClient.saveState(AppRepository.state) {
            refreshState()
        }
    }

    private fun renderConsumoList(funcionarios: List<Funcionario>, transacoes: List<Transacao>) {
        consumoList.removeAllViews()
        if (funcionarios.isEmpty()) {
            addSimpleRow(consumoList, "Sem funcionarios", "Nenhum colaborador cadastrado.")
            return
        }
        funcionarios.forEach { func ->
            val txs = transacoes.filter { it.funcionarioId == func.id }
            val total = txs.sumOf { it.valor }
            val status = if (func.ativo) "" else " (Inativo)"
            val title = "${func.nome}$status"
            val subtitle = "${txs.size} abastecimentos - ${AppRepository.formatCurrency(total)}"
            addSimpleRow(consumoList, title, subtitle)
        }
    }

    private fun addSimpleRow(container: LinearLayout, title: String, subtitle: String) {
        val view = layoutInflater.inflate(R.layout.item_simple_line, container, false)
        view.findViewById<TextView>(R.id.item_title).text = title
        view.findViewById<TextView>(R.id.item_subtitle).text = subtitle
        FontManager.applyTo(view)
        container.addView(view)
    }

    private fun handleLogout() {
        SessionManager.clear(this)
        startActivity(Intent(this, LaunchActivity::class.java))
        finish()
    }

    

    private fun renderTopPostos(transacoes: List<Transacao>) {
        postosTopList.removeAllViews()
        if (transacoes.isEmpty()) {
            addSimpleRow(postosTopList, "Sem postos", "Nenhuma transacao encontrada.")
            return
        }
        val grouped = transacoes.groupBy { it.postoId }
            .mapValues { entry -> entry.value.sumOf { it.valor } }
            .toList()
            .sortedByDescending { it.second }
            .take(5)

        grouped.forEach { (postoId, total) ->
            val posto = AppRepository.getPosto(postoId)
            val title = posto?.nome ?: "Posto"
            val subtitle = "Total: ${AppRepository.formatCurrency(total)}"
            addSimpleRow(postosTopList, title, subtitle)
        }
    }

    private fun shareResumo() {
        val resumo = buildString {
            append(empresaNome.text).append("\n")
            append(kpiFuncionarios.text).append("\n")
            append(kpiTransacoes.text).append("\n")
            append(kpiTotal.text).append("\n")
            append(kpiLimite.text).append("\n")
            append(kpiSaldo.text).append("\n")
        }
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, resumo)
        startActivity(Intent.createChooser(intent, "Compartilhar resumo"))
    }

    data class MonthOption(val label: String, val start: Long, val end: Long)

    companion object {
        const val EXTRA_EMPRESA_ID = "empresa_id"
    }
}
