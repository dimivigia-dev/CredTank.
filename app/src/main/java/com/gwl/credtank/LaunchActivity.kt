package com.gwl.credtank

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class LaunchActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_launch)
        FontManager.applyTo(findViewById(android.R.id.content))

        val cardColaborador = findViewById<MaterialCardView>(R.id.card_colaborador)
        val cardEmpresa = findViewById<MaterialCardView>(R.id.card_empresa)
        val cardMaquininha = findViewById<MaterialCardView>(R.id.card_maquininha)
        val resumeButton = findViewById<MaterialButton>(R.id.launch_resume)
        val root = findViewById<android.view.View>(R.id.launch_root)

        val session = SessionManager.getSession(this)
        if (session != null) {
            resumeButton.visibility = android.view.View.VISIBLE
            resumeButton.setOnClickListener {
                when (session.role) {
                    Roles.COLABORADOR -> {
                        val intent = Intent(this, MainActivity::class.java)
                        intent.putExtra(MainActivity.EXTRA_FUNCIONARIO_ID, session.funcionarioId)
                        startActivity(intent)
                    }
                    Roles.EMPRESA -> {
                        val intent = Intent(this, EmpresaActivity::class.java)
                        intent.putExtra(EmpresaActivity.EXTRA_EMPRESA_ID, session.empresaId)
                        startActivity(intent)
                    }
                    Roles.MAQUININHA -> {
                        val intent = Intent(this, MaquininhaActivity::class.java)
                        intent.putExtra(MaquininhaActivity.EXTRA_POSTO_ID, session.postoId)
                        startActivity(intent)
                    }
                }
            }
        } else {
            resumeButton.visibility = android.view.View.GONE
        }

        cardColaborador.setOnClickListener { openLogin(Roles.COLABORADOR) }
        cardEmpresa.setOnClickListener { openLogin(Roles.EMPRESA) }
        cardMaquininha.setOnClickListener { openLogin(Roles.MAQUININHA) }

        root?.let { view ->
            view.alpha = 0f
            view.translationY = 24f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(420)
                .setStartDelay(60)
                .start()
        }
    }

    private fun openLogin(role: String) {
        val intent = Intent(this, LoginActivity::class.java)
        intent.putExtra(LoginActivity.EXTRA_ROLE, role)
        startActivity(intent)
    }
}
