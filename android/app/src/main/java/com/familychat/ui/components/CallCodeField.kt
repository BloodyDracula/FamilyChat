package com.familychat.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.familychat.R
import com.familychat.utils.CodeFormatter

@Composable
fun CallCodeField(
    digits: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = if (digits.isEmpty()) "" else CodeFormatter.formatDisplay(digits),
        onValueChange = { onValueChange(CodeFormatter.digitsOnly(it)) },
        modifier = modifier,
        label = { Text(stringResource(R.string.call_code_hint)) },
        placeholder = { Text(stringResource(R.string.call_code_placeholder)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}
