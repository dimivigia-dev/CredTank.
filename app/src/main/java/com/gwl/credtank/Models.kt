package com.gwl.credtank

import com.google.gson.annotations.SerializedName

data class ApiResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("data") val data: AppState? = null,
    @SerializedName("error") val error: String? = null
)

data class PendingResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("pending") val pending: Transacao? = null,
    @SerializedName("error") val error: String? = null
)

data class AppState(
    @SerializedName("limitePadrao") var limitePadrao: Double = 500.0,
    @SerializedName("validadeMs") var validadeMs: Long = 90_000,
    @SerializedName("empresas") var empresas: MutableList<Empresa> = mutableListOf(),
    @SerializedName("postos") var postos: MutableList<Posto> = mutableListOf(),
    @SerializedName("funcionarios") var funcionarios: MutableList<Funcionario> = mutableListOf(),
    @SerializedName("usuarios") var usuarios: MutableList<Usuario> = mutableListOf(),
    @SerializedName("colaboradoresAuth") var colaboradoresAuth: MutableList<ColaboradorAuth> = mutableListOf(),
    @SerializedName("transacoes") var transacoes: MutableList<Transacao> = mutableListOf(),
    @SerializedName("logs") var logs: MutableList<LogEntry> = mutableListOf()
)

data class Empresa(
    @SerializedName("id") var id: String = "",
    @SerializedName("nome") var nome: String = "",
    @SerializedName("cnpj") var cnpj: String? = null,
    @SerializedName("fechamento") var fechamento: String? = null,
    @SerializedName("limiteMensal") var limiteMensal: Double? = null,
    @SerializedName("postosConvenio") var postosConvenio: List<String>? = null,
    @SerializedName("logoData") var logoData: String? = null
)

data class Posto(
    @SerializedName("id") var id: String = "",
    @SerializedName("nome") var nome: String = "",
    @SerializedName("codigoMaquininha") var codigoMaquininha: String? = null,
    @SerializedName("codigoAcesso") var codigoAcesso: String? = null,
    @SerializedName("cnpj") var cnpj: String? = null,
    @SerializedName("localizacao") var localizacao: String? = null,
    @SerializedName("lat") var lat: Double? = null,
    @SerializedName("lng") var lng: Double? = null
)

data class Funcionario(
    @SerializedName("id") var id: String = "",
    @SerializedName("nome") var nome: String = "",
    @SerializedName("matricula") var matricula: String? = null,
    @SerializedName("cpf") var cpf: String? = null,
    @SerializedName("empresaId") var empresaId: String? = null,
    @SerializedName("ativo") var ativo: Boolean = true,
    @SerializedName("limiteMensal") var limiteMensal: Double? = null,
    @SerializedName("fotoData") var fotoData: String? = null
)

data class Usuario(
    @SerializedName("id") var id: String = "",
    @SerializedName("nome") var nome: String = "",
    @SerializedName("email") var email: String? = null,
    @SerializedName("senha") var senha: String? = null,
    @SerializedName("role") var role: String? = null,
    @SerializedName("empresaId") var empresaId: String? = null,
    @SerializedName("postoId") var postoId: String? = null
)

data class ColaboradorAuth(
    @SerializedName("id") var id: String = "",
    @SerializedName("funcionarioId") var funcionarioId: String = "",
    @SerializedName("cpf") var cpf: String? = null,
    @SerializedName("senha") var senha: String? = null,
    @SerializedName("senhaTransacao") var senhaTransacao: String? = null
)

data class Transacao(
    @SerializedName("id") var id: String = "",
    @SerializedName("funcionarioId") var funcionarioId: String? = null,
    @SerializedName("empresaId") var empresaId: String? = null,
    @SerializedName("postoId") var postoId: String? = null,
    @SerializedName("valor") var valor: Double = 0.0,
    @SerializedName("timestamp") var timestamp: String? = null,
    @SerializedName("status") var status: String? = null,
    @SerializedName("aprovadoEm") var aprovadoEm: String? = null,
    @SerializedName("confirmadoEm") var confirmadoEm: String? = null,
    @SerializedName("recusadoEm") var recusadoEm: String? = null
)

data class LogEntry(
    @SerializedName("id") var id: String = "",
    @SerializedName("tipo") var tipo: String? = null,
    @SerializedName("descricao") var descricao: String? = null,
    @SerializedName("timestamp") var timestamp: String? = null
)
