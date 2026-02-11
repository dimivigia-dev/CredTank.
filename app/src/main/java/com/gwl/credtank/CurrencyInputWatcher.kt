package com.gwl.credtank

import android.text.Editable
import android.text.TextWatcher
import com.google.android.material.textfield.TextInputEditText
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class CurrencyInputWatcher(private val input: TextInputEditText) : TextWatcher {
    private var updating = false

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

    override fun afterTextChanged(s: Editable?) {
        if (updating) return
        updating = true
        val raw = s?.toString().orEmpty()
        val digits = raw.replace(Regex("\\D"), "")
        if (digits.isEmpty()) {
            input.setText("")
            updating = false
            return
        }
        val value = digits.toLongOrNull() ?: 0L
        val formatted = format(value)
        input.setText(formatted)
        input.setSelection(formatted.length)
        updating = false
    }

    private fun format(value: Long): String {
        val symbols = DecimalFormatSymbols(Locale("pt", "BR"))
        val format = DecimalFormat("#,##0.00", symbols)
        return format.format(value / 100.0)
    }
}
