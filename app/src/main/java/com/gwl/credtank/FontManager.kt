package com.gwl.credtank

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.provider.FontRequest
import androidx.core.provider.FontsContractCompat
import java.lang.ref.WeakReference

object FontManager {
    private const val PROVIDER_AUTHORITY = "com.google.android.gms.fonts"
    private const val PROVIDER_PACKAGE = "com.google.android.gms"
    private const val PRIMARY_QUERY = "Space Grotesk"
    private const val FALLBACK_QUERY = "Sora"

    private var primaryTypeface: Typeface? = null
    private var loading = false
    private val pending = mutableListOf<WeakReference<View>>()

    fun applyTo(root: View?) {
        if (root == null) return
        primaryTypeface?.let { applyTypeface(root, it) } ?: run {
            pending.add(WeakReference(root))
            if (!loading) {
                loading = true
                requestFont(root.context.applicationContext, PRIMARY_QUERY,
                    onSuccess = { typeface ->
                        primaryTypeface = typeface
                        loading = false
                        flush(typeface)
                    },
                    onFailure = {
                        requestFont(root.context.applicationContext, FALLBACK_QUERY,
                            onSuccess = { typeface ->
                                primaryTypeface = typeface
                                loading = false
                                flush(typeface)
                            },
                            onFailure = {
                                loading = false
                                pending.clear()
                            }
                        )
                    }
                )
            }
        }
    }

    private fun flush(typeface: Typeface) {
        val views = pending.toList()
        pending.clear()
        views.forEach { ref ->
            ref.get()?.let { applyTypeface(it, typeface) }
        }
    }

    private fun applyTypeface(view: View, typeface: Typeface) {
        when (view) {
            is TextView -> {
                val style = view.typeface?.style ?: Typeface.NORMAL
                view.setTypeface(typeface, style)
            }
            is ViewGroup -> {
                for (i in 0 until view.childCount) {
                    applyTypeface(view.getChildAt(i), typeface)
                }
            }
        }
    }

    private fun requestFont(
        context: Context,
        query: String,
        onSuccess: (Typeface) -> Unit,
        onFailure: () -> Unit
    ) {
        val certs = getProviderCertificates(context) ?: run {
            onFailure()
            return
        }
        val request = FontRequest(PROVIDER_AUTHORITY, PROVIDER_PACKAGE, query, certs)
        FontsContractCompat.requestFont(
            context,
            request,
            object : FontsContractCompat.FontRequestCallback() {
                override fun onTypefaceRetrieved(typeface: Typeface) {
                    onSuccess(typeface)
                }

                override fun onTypefaceRequestFailed(reason: Int) {
                    onFailure()
                }
            },
            Handler(Looper.getMainLooper())
        )
    }

    private fun getProviderCertificates(context: Context): List<List<ByteArray>>? {
        return try {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(PROVIDER_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(PROVIDER_PACKAGE, PackageManager.GET_SIGNATURES).signatures
            }
            listOf(signatures.map { it.toByteArray() })
        } catch (_: Exception) {
            null
        }
    }
}
