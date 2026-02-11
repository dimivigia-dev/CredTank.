package com.gwl.credtank

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object AppRepository {
    const val STATUS_PENDING = "pendente_confirmacao"
    const val STATUS_CONFIRMED = "confirmada"
    const val STATUS_DECLINED = "recusada"

    var state: AppState = AppState()

    fun updateState(newState: AppState) {
        state = newState
    }

    fun getEmpresa(id: String?): Empresa? {
        if (id.isNullOrBlank()) return null
        return state.empresas.find { it.id == id }
    }

    fun getPosto(id: String?): Posto? {
        if (id.isNullOrBlank()) return null
        return state.postos.find { it.id == id }
    }

    fun getFuncionario(id: String?): Funcionario? {
        if (id.isNullOrBlank()) return null
        return state.funcionarios.find { it.id == id }
    }

    fun getFuncionarioByCpf(cpf: String?): Funcionario? {
        val normalized = normalizeCpf(cpf)
        return state.funcionarios.find { normalizeCpf(it.cpf) == normalized }
    }

    fun getColaboradorAuthByCpf(cpf: String?): ColaboradorAuth? {
        val normalized = normalizeCpf(cpf)
        return state.colaboradoresAuth.find { normalizeCpf(it.cpf) == normalized }
    }

    fun getColaboradorAuthByFuncionarioId(funcionarioId: String?): ColaboradorAuth? {
        if (funcionarioId.isNullOrBlank()) return null
        return state.colaboradoresAuth.find { it.funcionarioId == funcionarioId }
    }

    fun getUsuarioByEmail(email: String?): Usuario? {
        if (email.isNullOrBlank()) return null
        val lower = email.trim().lowercase(Locale.getDefault())
        return state.usuarios.find { it.email?.trim()?.lowercase(Locale.getDefault()) == lower }
    }

    fun getEmpresaConvenioIds(empresaId: String?): List<String>? {
        val empresa = getEmpresa(empresaId) ?: return null
        val ids = empresa.postosConvenio ?: return null
        return ids.filter { it.isNotBlank() }
    }

    fun getPostosByConvenio(empresaId: String?): List<Posto> {
        val ids = getEmpresaConvenioIds(empresaId) ?: return state.postos.toList()
        val allowed = ids.toSet()
        return state.postos.filter { allowed.contains(it.id) }
    }

    fun filterTransacoesByConvenio(transacoes: List<Transacao>, empresaId: String?): List<Transacao> {
        val ids = getEmpresaConvenioIds(empresaId) ?: return transacoes
        val allowed = ids.toSet()
        return transacoes.filter { allowed.contains(it.postoId) }
    }

    fun isTxPending(tx: Transacao?): Boolean {
        return tx?.status == STATUS_PENDING
    }

    fun isTxConfirmed(tx: Transacao?): Boolean {
        return tx?.status == STATUS_CONFIRMED || (tx?.status == null)
    }

    fun isTxDeclined(tx: Transacao?): Boolean {
        return tx?.status == STATUS_DECLINED
    }

    fun normalizeCpf(value: String?): String {
        if (value.isNullOrBlank()) return ""
        return value.replace(Regex("\\D"), "")
    }

    fun parseFechamentoDia(value: String?): Int {
        val match = Regex("(\\d{1,2})").find(value ?: "")
        val day = match?.groupValues?.get(1)?.toIntOrNull() ?: 30
        return when {
            day < 1 -> 1
            day > 31 -> 31
            else -> day
        }
    }

    private fun clampFechamentoDay(day: Int, year: Int, month: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return min(day, lastDay)
    }

    private fun buildFechamentoDate(day: Int, reference: Calendar): Calendar {
        val year = reference.get(Calendar.YEAR)
        val month = reference.get(Calendar.MONTH)
        val safeDay = clampFechamentoDay(day, year, month)
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, safeDay)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun getEmpresaPeriodoInicio(empresa: Empresa?, referenceDate: Date = Date()): Long? {
        if (empresa == null) return null
        val day = parseFechamentoDia(empresa.fechamento)
        val reference = Calendar.getInstance().apply { time = referenceDate }
        val atual = buildFechamentoDate(day, reference)
        if (referenceDate.time >= atual.timeInMillis) {
            return atual.timeInMillis
        }
        val prevMonth = Calendar.getInstance().apply {
            time = referenceDate
            add(Calendar.MONTH, -1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val prev = buildFechamentoDate(day, prevMonth)
        return prev.timeInMillis
    }

    fun limiteEmpresa(empresaId: String?): Double {
        val empresa = getEmpresa(empresaId)
        val limite = empresa?.limiteMensal
        return if (limite != null && !limite.isNaN()) limite else state.limitePadrao
    }

    fun limiteFuncionario(funcionarioId: String?): Double {
        val funcionario = getFuncionario(funcionarioId)
        if (funcionario == null) return state.limitePadrao
        val limite = funcionario.limiteMensal
        return if (limite != null && !limite.isNaN()) limite else limiteEmpresa(funcionario.empresaId)
    }

    fun gastoFuncionario(funcionarioId: String?): Double {
        val funcionario = getFuncionario(funcionarioId) ?: return 0.0
        val empresa = getEmpresa(funcionario.empresaId)
        val periodoInicio = getEmpresaPeriodoInicio(empresa)
        return state.transacoes
            .filter { tx ->
                tx.funcionarioId == funcionarioId &&
                    isTxConfirmed(tx) &&
                    (periodoInicio == null || parseTimestamp(tx.timestamp) >= periodoInicio)
            }
            .sumOf { it.valor }
    }

    fun saldoFuncionario(funcionarioId: String?): Double {
        return max(0.0, limiteFuncionario(funcionarioId) - gastoFuncionario(funcionarioId))
    }

    fun parseTimestamp(value: String?): Long {
        if (value.isNullOrBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val format = SimpleDateFormat(pattern, Locale.getDefault())
                if (pattern.contains("'Z'")) {
                    format.timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                val date = format.parse(value)
                if (date != null) {
                    return date.time
                }
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    fun formatCurrency(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale("pt", "BR"))
        val format = DecimalFormat("#,##0.00", symbols)
        return "R$ ${format.format(value)}"
    }

    fun formatDateShort(value: String?): String {
        val ts = parseTimestamp(value)
        if (ts == 0L) return "--"
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))
        return fmt.format(Date(ts))
    }
}
