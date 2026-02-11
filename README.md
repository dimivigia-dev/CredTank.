# CredTank Android

Abrir a pasta `android` no Android Studio.

Para gerar o APK de teste:
1) Build > Build Bundle(s) / APK(s) > Build APK(s)
2) O APK fica em `android/app/build/outputs/apk/debug/app-debug.apk`

Para release (Play Store), gere um keystore e configure a assinatura no `android/app/build.gradle`.

Observacoes:
- O app agora e 100% nativo, com telas separadas para Colaborador, Empresa e Maquininha.
- Notificacoes push dependem de configuracao do Firebase (ainda nao incluida).
