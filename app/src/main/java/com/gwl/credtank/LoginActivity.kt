package com.gwl.credtank

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class LoginActivity : AppCompatActivity() {
    private lateinit var role: String

    private lateinit var fieldCpf: TextInputLayout
    private lateinit var fieldEmail: TextInputLayout
    private lateinit var fieldCodigo: TextInputLayout
    private lateinit var fieldSenha: TextInputLayout
    private lateinit var fieldPin: TextInputLayout

    private lateinit var inputCpf: TextInputEditText
    private lateinit var inputEmail: TextInputEditText
    private lateinit var inputCodigo: TextInputEditText
    private lateinit var inputSenha: TextInputEditText
    private lateinit var inputPin: TextInputEditText

    private lateinit var loginButton: MaterialButton
    private lateinit var biometricButton: MaterialButton
    private lateinit var forgotButton: TextView
    private lateinit var loginMessage: TextView
    private lateinit var loginProgress: LinearProgressIndicator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        FontManager.applyTo(findViewById(android.R.id.content))

        role = intent.getStringExtra(EXTRA_ROLE) ?: Roles.COLABORADOR

        fieldCpf = findViewById(R.id.field_cpf)
        fieldEmail = findViewById(R.id.field_email)
        fieldCodigo = findViewById(R.id.field_codigo)
        fieldSenha = findViewById(R.id.field_senha)
        fieldPin = findViewById(R.id.field_pin)

        inputCpf = findViewById(R.id.input_cpf)
        inputEmail = findViewById(R.id.input_email)
        inputCodigo = findViewById(R.id.input_codigo)
        inputSenha = findViewById(R.id.input_senha)
        inputPin = findViewById(R.id.input_pin)

        loginButton = findViewById(R.id.login_button)
        biometricButton = findViewById(R.id.login_biometric)
        forgotButton = findViewById(R.id.login_forgot)
        loginMessage = findViewById(R.id.login_message)
        loginProgress = findViewById(R.id.login_progress)

        findViewById<ImageButton>(R.id.login_back).setOnClickListener { finish() }

        configureByRole()

        loginButton.setOnClickListener { handleLogin() }
        biometricButton.setOnClickListener { handleBiometricLogin() }
        forgotButton.setOnClickListener { handleForgotPassword() }

        val root = findViewById<View>(R.id.login_root)
        root?.let { view ->
            view.alpha = 0f
            view.translationY = 20f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(380)
                .setStartDelay(80)
                .start()
        }
    }

    private fun configureByRole() {
        val title = findViewById<TextView>(R.id.login_title)
        val subtitle = findViewById<TextView>(R.id.login_subtitle)
        when (role) {
            Roles.COLABORADOR -> {
                title.text = "Ola"
                subtitle.text = "Entre com CPF e senha"
                fieldCpf.visibility = View.VISIBLE
                fieldSenha.visibility = View.VISIBLE
                fieldEmail.visibility = View.GONE
                fieldCodigo.visibility = View.GONE
                fieldPin.visibility = View.GONE
            }
            Roles.EMPRESA -> {
                title.text = "Ola"
                subtitle.text = "Entre com email e senha"
                fieldEmail.visibility = View.VISIBLE
                fieldSenha.visibility = View.VISIBLE
                fieldCpf.visibility = View.GONE
                fieldCodigo.visibility = View.GONE
                fieldPin.visibility = View.GONE
            }
            Roles.MAQUININHA -> {
                title.text = "Ola"
                subtitle.text = "Digite o codigo e a senha do posto"
                fieldCodigo.visibility = View.VISIBLE
                fieldPin.visibility = View.VISIBLE
                fieldCpf.visibility = View.GONE
                fieldEmail.visibility = View.GONE
                fieldSenha.visibility = View.GONE
            }
        }
        val session = SessionManager.getSession(this)
        val canBiometric = session != null && session.role == role
        val biometricEnabled = getSharedPreferences("credtank_prefs", MODE_PRIVATE)
            .getBoolean("biometria_enabled", true)
        if (role == Roles.MAQUININHA) {
            biometricButton.visibility = View.GONE
            forgotButton.visibility = View.GONE
        } else {
            biometricButton.visibility = if (biometricEnabled) View.VISIBLE else View.GONE
            biometricButton.isEnabled = canBiometric && biometricEnabled
            biometricButton.alpha = if (canBiometric) 1f else 0.5f
            forgotButton.visibility = View.VISIBLE
        }
    }

    private fun handleLogin() {
        setMessage("Carregando dados...", false)
        loginButton.isEnabled = false
        loginProgress.visibility = View.VISIBLE
        ApiClient.fetchState { result ->
            loginButton.isEnabled = true
            loginProgress.visibility = View.GONE
            result.onFailure {
                setMessage("Falha ao conectar. Tente novamente.", true)
            }
            result.onSuccess { state ->
                AppRepository.updateState(state)
                when (role) {
                    Roles.COLABORADOR -> loginColaborador()
                    Roles.EMPRESA -> loginEmpresa()
                    Roles.MAQUININHA -> loginMaquininha()
                }
            }
        }
    }

    private fun loginColaborador() {
        val cpf = inputCpf.text?.toString()?.trim().orEmpty()
        val senha = inputSenha.text?.toString()?.trim().orEmpty()
        if (cpf.isBlank() || senha.isBlank()) {
            setMessage("Informe CPF e senha.", true)
            return
        }
        val auth = AppRepository.getColaboradorAuthByCpf(cpf)
        if (auth == null) {
            setMessage("CPF nao encontrado.", true)
            return
        }
        if (auth.senha != senha) {
            setMessage("Senha incorreta.", true)
            return
        }
        val funcionario = AppRepository.getFuncionario(auth.funcionarioId)
        if (funcionario == null) {
            setMessage("Cadastro do colaborador nao encontrado.", true)
            return
        }
        SessionManager.saveSession(
            this,
            Session(role = Roles.COLABORADOR, funcionarioId = funcionario.id)
        )
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra(MainActivity.EXTRA_FUNCIONARIO_ID, funcionario.id)
        startActivity(intent)
        finish()
    }

    private fun loginEmpresa() {
        val email = inputEmail.text?.toString()?.trim().orEmpty()
        val senha = inputSenha.text?.toString()?.trim().orEmpty()
        if (email.isBlank() || senha.isBlank()) {
            setMessage("Informe email e senha.", true)
            return
        }
        val user = AppRepository.getUsuarioByEmail(email)
        if (user == null || user.role != Roles.EMPRESA) {
            setMessage("Empresa nao encontrada.", true)
            return
        }
        if (user.senha != senha) {
            setMessage("Senha incorreta.", true)
            return
        }
        SessionManager.saveSession(
            this,
            Session(role = Roles.EMPRESA, userId = user.id, empresaId = user.empresaId)
        )
        val intent = Intent(this, EmpresaActivity::class.java)
        intent.putExtra(EmpresaActivity.EXTRA_EMPRESA_ID, user.empresaId)
        startActivity(intent)
        finish()
    }

    private fun loginMaquininha() {
        val codigo = inputCodigo.text?.toString()?.trim().orEmpty()
        val pin = inputPin.text?.toString()?.trim().orEmpty()
        if (codigo.isBlank() || pin.isBlank()) {
            setMessage("Informe codigo e acesso.", true)
            return
        }
        val posto = AppRepository.state.postos.find { it.codigoMaquininha == codigo }
        if (posto == null) {
            setMessage("Codigo de maquininha invalido.", true)
            return
        }
        if (posto.codigoAcesso != pin) {
            setMessage("Codigo de acesso incorreto.", true)
            return
        }
        SessionManager.saveSession(
            this,
            Session(role = Roles.MAQUININHA, postoId = posto.id)
        )
        val intent = Intent(this, MaquininhaActivity::class.java)
        intent.putExtra(MaquininhaActivity.EXTRA_POSTO_ID, posto.id)
        startActivity(intent)
        finish()
    }

    private fun handleBiometricLogin() {
        val session = SessionManager.getSession(this)
        if (session == null || session.role != role) {
            setMessage("Faça login uma vez para ativar a biometria.", true)
            return
        }
        val biometricManager = BiometricManager.from(this)
        val canAuth = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            setMessage("Biometria indisponivel neste dispositivo.", true)
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                when (session.role) {
                    Roles.COLABORADOR -> {
                        val intent = Intent(this@LoginActivity, MainActivity::class.java)
                        intent.putExtra(MainActivity.EXTRA_FUNCIONARIO_ID, session.funcionarioId)
                        startActivity(intent)
                    }
                    Roles.EMPRESA -> {
                        val intent = Intent(this@LoginActivity, EmpresaActivity::class.java)
                        intent.putExtra(EmpresaActivity.EXTRA_EMPRESA_ID, session.empresaId)
                        startActivity(intent)
                    }
                    Roles.MAQUININHA -> {
                        val intent = Intent(this@LoginActivity, MaquininhaActivity::class.java)
                        intent.putExtra(MaquininhaActivity.EXTRA_POSTO_ID, session.postoId)
                        startActivity(intent)
                    }
                }
                finish()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                setMessage(errString.toString(), true)
            }
        })
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Entrar com biometria")
            .setSubtitle("Confirme sua identidade")
            .setNegativeButtonText("Cancelar")
            .build()
        prompt.authenticate(promptInfo)
    }

    private fun handleForgotPassword() {
        val message = if (role == Roles.COLABORADOR) {
            "A redefinicao deve ser feita pela empresa ou administrador."
        } else {
            "Solicite ao administrador da plataforma."
        }
        setMessage(message, false)
    }

    private fun setMessage(text: String, isError: Boolean) {
        loginMessage.text = text
        loginMessage.setTextColor(if (isError) 0xFFD64545.toInt() else 0xFF5A6677.toInt())
    }

    companion object {
        const val EXTRA_ROLE = "role"
    }
}
