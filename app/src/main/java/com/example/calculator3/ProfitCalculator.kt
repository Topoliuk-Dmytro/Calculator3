package com.example.calculator3
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

object ProfitCalculator {

    private fun phi(x: Double): Double {
        // sign для отражения
        val sign = if (x < 0) -1.0 else 1.0
        val t = 1.0 / (1.0 + 0.3275911 * abs(x) / kotlin.math.sqrt(2.0)) // слегка “под erf”
        val a1 = 0.254829592
        val a2 = -0.284496736
        val a3 = 1.421413741
        val a4 = -1.453152027
        val a5 = 1.061405429
        val z = abs(x) / sqrt(2.0)
        val erfApprox = 1.0 - (((((a5 * t + a4) * t + a3) * t + a2) * t + a1) * t) * exp(-z * z)
        val erf = sign * erfApprox
        return 0.5 * (1.0 + erf) // Φ(x) = 0.5(1+erf(x/√2))
    }

    data class Result(
        val beta: Double,        // частка без небалансів, 0..1
        val wGoodMWh: Double,    // МВт·год
        val wBadMWh: Double,     // МВт·год
        val profitUAH: Double,
        val penaltyUAH: Double,
        val netUAH: Double
    )

    fun compute(
        pcMW: Double,          // середньодобова потужність Pc (МВт)
        sigmaMW: Double,       // σ (МВт)
        deltaPerc: Double,     // δ у %, напр. 5
        priceUAHperKWh: Double,// B (грн/кВт·год)
        hours: Double = 24.0
    ): Result {
        require(pcMW > 0 && sigmaMW > 0 && deltaPerc >= 0 && priceUAHperKWh >= 0 && hours >= 0)
        val delta = deltaPerc / 100.0
        val z = delta * pcMW / sigmaMW
        val beta = (2.0 * phi(z) - 1.0).coerceIn(0.0, 1.0)

        val wGood = pcMW * hours * beta
        val wBad = pcMW * hours * (1.0 - beta)

        val kWhPerMWh = 1000.0
        val profit = wGood * kWhPerMWh * priceUAHperKWh
        val penalty = wBad * kWhPerMWh * priceUAHperKWh
        val net = profit - penalty

        return Result(beta, wGood, wBad, profit, penalty, net)
    }
}
