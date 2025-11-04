package com.example.calculator3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

@Composable
fun App() {
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) { CalculatorScreen() }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    keyboardType: KeyboardType = KeyboardType.Number,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = {
            onChange(it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.replace(',', '.'))
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true
    )
}

@Composable
fun CalculatorScreen() {
    var pc by remember { mutableStateOf("5") }        // МВт
    var sigma1 by remember { mutableStateOf("1") }    // МВт
    var sigma2 by remember { mutableStateOf("0.25") } // МВт
    var delta by remember { mutableStateOf("5") }     // %
    var price by remember { mutableStateOf("7") }     // грн/кВт·год
    var hours by remember { mutableStateOf("24") }    // год/доба

    val scroll = rememberScrollState()

    val res1 = runCatching {
        ProfitCalculator.compute(
            pcMW = pc.toDouble(),
            sigmaMW = sigma1.toDouble(),
            deltaPerc = delta.toDouble(),
            priceUAHperKWh = price.toDouble(),
            hours = hours.toDouble()
        )
    }.getOrNull()

    val res2 = runCatching {
        ProfitCalculator.compute(
            pcMW = pc.toDouble(),
            sigmaMW = sigma2.toDouble(),
            deltaPerc = delta.toDouble(),
            priceUAHperKWh = price.toDouble(),
            hours = hours.toDouble()
        )
    }.getOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Калькулятор прибутку СЕС\n(±δ·Pc, нормальний закон похибки)",
            fontSize = 20.sp, fontWeight = FontWeight.SemiBold
        )

        NumberField("Pc — середньодобова потужність, МВт", pc) { pc = it }
        NumberField("σ₁ — СКВ (до вдосконалення), МВт", sigma1) { sigma1 = it }
        NumberField("σ₂ — СКВ (після вдосконалення), МВт", sigma2) { sigma2 = it }
        NumberField("δ — допуск небалансу, %", delta) { delta = it }
        NumberField("B — вартість електроенергії, грн/кВт·год", price) { price = it }
        NumberField("T — тривалість, год/добу", hours) { hours = it }

        Divider()

        ResultBlock(title = "До вдосконалення (σ₁)", res = res1)
        ResultBlock(title = "Після вдосконалення (σ₂)", res = res2)

        if (res1 != null && res2 != null) {
            val deltaNet = res2.netUAH - res1.netUAH
            Spacer(Modifier.height(8.dp))
            Text(
                "Приріст чистого прибутку = ${formatMoney(deltaNet)}",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Підказка з прикладу:\n" +
                    "Pc=5 МВт, σ₁=1 МВт, σ₂=0.25 МВт, δ=5%, B=7 грн/кВт·год, T=24 —\n" +
                    "очікуємо β₁≈20%, β₂≈68%, Net₁≈−504 тис. грн, Net₂≈302.4 тис. грн.",
            fontSize = 12.sp, textAlign = TextAlign.Start
        )
    }
}

@Composable
private fun ResultBlock(title: String, res: ProfitCalculator.Result?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (res == null) {
            Text("введіть коректні числа…", color = MaterialTheme.colorScheme.error)
            return
        }
        Text("Частка без небалансів β = ${pct(res.beta)}")
        Text("Енергія без небалансів W₊ = ${mwh(res.wGoodMWh)}")
        Text("Енергія з небалансами W₋ = ${mwh(res.wBadMWh)}")
        Text("Прибуток Π = ${formatMoney(res.profitUAH)}")
        Text("Штраф Ш = ${formatMoney(res.penaltyUAH)}")
        Text("Чистий результат = ${formatMoney(res.netUAH)}")
    }
}

private fun pct(v: Double) = String.format("%.2f%%", v * 100.0)
private fun mwh(v: Double) = String.format("%.1f МВт·год", v)
private fun formatMoney(v: Double): String {
    val sign = if (v < 0) "−" else ""
    val abs = kotlin.math.abs(v)
    return if (abs >= 1000.0) {
        String.format("%s%.1f тис. грн", sign, abs / 1000.0)
    } else {
        String.format("%s%.0f грн", sign, abs)
    }
}
