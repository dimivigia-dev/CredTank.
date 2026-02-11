package com.gwl.credtank

import android.content.Context

data class Session(
    val role: String,
    val userId: String? = null,
    val empresaId: String? = null,
    val funcionarioId: String? = null,
    val postoId: String? = null
)

object SessionManager {
    private const val PREFS = "credtank_session"
    private const val KEY_ROLE = "role"
    private const val KEY_USER = "user_id"
    private const val KEY_EMPRESA = "empresa_id"
    private const val KEY_FUNCIONARIO = "funcionario_id"
    private const val KEY_POSTO = "posto_id"

    fun saveSession(context: Context, session: Session) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ROLE, session.role)
            .putString(KEY_USER, session.userId)
            .putString(KEY_EMPRESA, session.empresaId)
            .putString(KEY_FUNCIONARIO, session.funcionarioId)
            .putString(KEY_POSTO, session.postoId)
            .apply()
    }

    fun getSession(context: Context): Session? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val role = prefs.getString(KEY_ROLE, null) ?: return null
        return Session(
            role = role,
            userId = prefs.getString(KEY_USER, null),
            empresaId = prefs.getString(KEY_EMPRESA, null),
            funcionarioId = prefs.getString(KEY_FUNCIONARIO, null),
            postoId = prefs.getString(KEY_POSTO, null)
        )
    }

    fun clear(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}
