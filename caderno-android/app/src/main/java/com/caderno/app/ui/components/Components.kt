package com.caderno.app.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caderno.app.ui.theme.LocalPaper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Campo de texto com pauta e margem, como uma folha de caderno. */
@Composable
fun LinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Comece a escrever…",
) {
    val paper = LocalPaper.current
    val lineHeight = 30.sp
    val topPad: Dp = 6.dp
    val marginX: Dp = 36.dp
    val linePx = with(LocalDensity.current) { lineHeight.toPx() }
    val style = TextStyle(
        fontSize = 17.sp,
        lineHeight = lineHeight,
        color = MaterialTheme.colorScheme.onSurface,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        ),
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = style,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier
            .drawBehind {
                val stroke = 1.dp.toPx()
                var y = topPad.toPx() + linePx
                while (y < size.height) {
                    drawLine(paper.line, Offset(0f, y), Offset(size.width, y), stroke)
                    y += linePx
                }
                val mx = marginX.toPx() - 10.dp.toPx()
                drawLine(paper.margin, Offset(mx, 0f), Offset(mx, size.height), 1.5.dp.toPx())
            }
            .padding(start = marginX, top = topPad, end = 16.dp, bottom = 24.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = paper.hint))
                inner()
            }
        },
    )
}

@Composable
fun ColorDots(
    colors: List<Color>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    dotSize: Dp = 30.dp,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEachIndexed { i, c ->
            Box(
                Modifier
                    .size(dotSize)
                    .background(c, CircleShape)
                    .border(
                        width = if (i == selected) 2.dp else 1.dp,
                        color = if (i == selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(i) },
            ) {
                if (i == selected) {
                    Icon(
                        Icons.Filled.Check, contentDescription = "Selecionada",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(5.dp),
                    )
                }
            }
        }
    }
}

/** Abre os seletores nativos de data e hora em sequência. */
fun pickDateTime(context: Context, initial: Long?, onPicked: (Long) -> Unit) {
    val cal = Calendar.getInstance().apply {
        if (initial != null) timeInMillis = initial else {
            add(Calendar.HOUR_OF_DAY, 1); set(Calendar.MINUTE, 0)
        }
    }
    DatePickerDialog(context, { _, y, m, d ->
        TimePickerDialog(context, { _, h, min ->
            cal.set(y, m, d, h, min, 0)
            cal.set(Calendar.MILLISECOND, 0)
            onPicked(cal.timeInMillis)
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), DateFormat.is24HourFormat(context)).show()
    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
        datePicker.minDate = System.currentTimeMillis() - 1000
    }.show()
}

private val ptBR = Locale("pt", "BR")

fun formatDateTime(millis: Long): String {
    val now = Calendar.getInstance()
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    val sameDay = now.get(Calendar.YEAR) == c.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)
    now.add(Calendar.DAY_OF_YEAR, 1)
    val tomorrow = now.get(Calendar.YEAR) == c.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)
    val time = SimpleDateFormat("HH:mm", ptBR).format(Date(millis))
    return when {
        sameDay -> "Hoje, $time"
        tomorrow -> "Amanhã, $time"
        else -> SimpleDateFormat("dd/MM/yyyy HH:mm", ptBR).format(Date(millis))
    }
}

fun formatShortDate(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy", ptBR).format(Date(millis))

fun wordCount(text: String): Int = text.split(Regex("\\s+")).count { it.isNotBlank() }
