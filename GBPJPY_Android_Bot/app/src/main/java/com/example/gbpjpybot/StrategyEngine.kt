package com.example.gbpjybot

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** OHLC candle. Lists supplied to the engine must be chronological: oldest first. */
data class Candle(val time: Long, val open: Double, val high: Double, val low: Double, val close: Double)

enum class TrendMode { STRICT_H1_M15, M15_LED }
enum class Direction { BUY, SELL, WAIT }

data class StrategyConfig(
    val fastEma: Int = 50,
    val slowEma: Int = 200,
    val rsiPeriod: Int = 14,
    val adxPeriod: Int = 14,
    val atrPeriod: Int = 14,
    val minScore: Int = 5,
    val minAdx: Double = 15.0,
    val trendMode: TrendMode = TrendMode.M15_LED,
    val stopLossAtr: Double = 1.5,
    val takeProfitAtr: Double = 3.0,
    val riskPercent: Double = 0.5,
    val dailyLossLimitPercent: Double = 2.0,
    val maxTradesPerDay: Int = 3,
    val maxConsecutiveLosses: Int = 2
)

data class Analysis(
    val direction: Direction,
    val candidate: Direction,
    val buyScore: Int,
    val sellScore: Int,
    val rsi: Double,
    val adx: Double,
    val atr: Double,
    val h1Fast: Double,
    val h1Slow: Double,
    val m15Fast: Double,
    val m15Slow: Double,
    val reason: String
)

/** Pure strategy layer. It never connects to a broker or submits orders. */
class StrategyEngine(private val config: StrategyConfig = StrategyConfig()) {
    fun analyse(m15: List<Candle>, h1: List<Candle>, newsClear: Boolean): Analysis? {
        val required = config.slowEma + 10
        if (m15.size < required || h1.size < required) return null
        val entryFast = ema(m15.map { it.close }, config.fastEma).last()
        val entrySlow = ema(m15.map { it.close }, config.slowEma).last()
        val trendFast = ema(h1.map { it.close }, config.fastEma).last()
        val trendSlow = ema(h1.map { it.close }, config.slowEma).last()
        val rsi = rsi(m15, config.rsiPeriod)
        val adx = adx(m15, config.adxPeriod)
        val atr = atr(m15, config.atrPeriod)
        val last = m15[m15.lastIndex]
        val previous = m15[m15.lastIndex - 1]

        var buy = 0
        var sell = 0
        if (trendFast > trendSlow) buy++ else if (trendFast < trendSlow) sell++
        if (entryFast > entrySlow) buy++ else if (entryFast < entrySlow) sell++
        if (last.close > entryFast) buy++ else if (last.close < entryFast) sell++
        if (rsi > 50.0) buy++ else if (rsi < 50.0) sell++
        if (last.close > last.open) buy++ else if (last.close < last.open) sell++
        if (last.close > previous.close) buy++ else if (last.close < previous.close) sell++

        val h1Up = trendFast > trendSlow
        val h1Down = trendFast < trendSlow
        val m15Up = entryFast > entrySlow
        val m15Down = entryFast < entrySlow
        val bullishAllowed = if (config.trendMode == TrendMode.STRICT_H1_M15) h1Up && m15Up else m15Up
        val bearishAllowed = if (config.trendMode == TrendMode.STRICT_H1_M15) h1Down && m15Down else m15Down
        val candidate = when {
            bullishAllowed && buy >= config.minScore -> Direction.BUY
            bearishAllowed && sell >= config.minScore -> Direction.SELL
            else -> Direction.WAIT
        }

        val reason = when {
            atr <= 0.0 -> "BLOCKED: ATR unavailable"
            adx < config.minAdx -> "BLOCKED: ADX below ${config.minAdx}"
            !newsClear -> "BLOCKED: high-impact GBP/JPY news window"
            candidate == Direction.WAIT -> "WAIT: score or trend condition not met"
            else -> "SIGNAL READY: ${candidate.name} candidate; execution connector not configured"
        }
        val finalDirection = if (atr > 0.0 && adx >= config.minAdx && newsClear) candidate else Direction.WAIT
        return Analysis(finalDirection, candidate, buy, sell, rsi, adx, atr,
            trendFast, trendSlow, entryFast, entrySlow, reason)
    }

    private fun ema(values: List<Double>, period: Int): List<Double> {
        val out = MutableList(values.size) { Double.NaN }
        if (values.size < period) return out
        var seed = values.take(period).average()
        out[period - 1] = seed
        val alpha = 2.0 / (period + 1.0)
        for (i in period until values.size) {
            seed = values[i] * alpha + seed * (1.0 - alpha)
            out[i] = seed
        }
        return out
    }

    private fun rsi(c: List<Candle>, period: Int): Double {
        if (c.size <= period) return Double.NaN
        var gain = 0.0; var loss = 0.0
        for (i in 1..period) {
            val d = c[i].close - c[i - 1].close
            if (d > 0) gain += d else loss -= d
        }
        var avgGain = gain / period; var avgLoss = loss / period
        for (i in period + 1 until c.size) {
            val d = c[i].close - c[i - 1].close
            avgGain = (avgGain * (period - 1) + max(d, 0.0)) / period
            avgLoss = (avgLoss * (period - 1) + max(-d, 0.0)) / period
        }
        return when {
            avgLoss == 0.0 && avgGain == 0.0 -> 50.0
            avgLoss == 0.0 -> 100.0
            else -> 100.0 - 100.0 / (1.0 + avgGain / avgLoss)
        }
    }

    private fun trueRanges(c: List<Candle>): List<Double> = (1 until c.size).map { i ->
        max(c[i].high - c[i].low, max(abs(c[i].high - c[i - 1].close), abs(c[i].low - c[i - 1].close)))
    }

    private fun atr(c: List<Candle>, period: Int): Double {
        val tr = trueRanges(c)
        if (tr.size < period) return Double.NaN
        var value = tr.take(period).average()
        for (i in period until tr.size) value = (value * (period - 1) + tr[i]) / period
        return value
    }

    private fun adx(c: List<Candle>, period: Int): Double {
        if (c.size < period * 2 + 2) return Double.NaN
        val tr = ArrayList<Double>(); val plus = ArrayList<Double>(); val minus = ArrayList<Double>()
        for (i in 1 until c.size) {
            val up = c[i].high - c[i - 1].high
            val down = c[i - 1].low - c[i].low
            plus += if (up > down && up > 0) up else 0.0
            minus += if (down > up && down > 0) down else 0.0
            tr += max(c[i].high - c[i].low, max(abs(c[i].high - c[i - 1].close), abs(c[i].low - c[i - 1].close)))
        }
        var smTr = tr.take(period).sum(); var smPlus = plus.take(period).sum(); var smMinus = minus.take(period).sum()
        val dx = ArrayList<Double>()
        fun appendDx() {
            val pdi = if (smTr == 0.0) 0.0 else 100.0 * smPlus / smTr
            val mdi = if (smTr == 0.0) 0.0 else 100.0 * smMinus / smTr
            dx += if (pdi + mdi == 0.0) 0.0 else 100.0 * abs(pdi - mdi) / (pdi + mdi)
        }
        appendDx()
        for (i in period until tr.size) {
            smTr = smTr - smTr / period + tr[i]
            smPlus = smPlus - smPlus / period + plus[i]
            smMinus = smMinus - smMinus / period + minus[i]
            appendDx()
        }
        if (dx.size < period) return Double.NaN
        var value = dx.take(period).average()
        for (i in period until dx.size) value = (value * (period - 1) + dx[i]) / period
        return value
    }
}

/** Broker-specific implementation must be supplied before this app can place orders. */
interface BrokerGateway {
    suspend fun connectDemo(): Boolean
    suspend fun submitMarketOrder(symbol: String, side: Direction, lots: Double, stopLoss: Double, takeProfit: Double): String
    suspend fun closePosition(positionId: String): Boolean
}

/** Risk sizing requires broker contract metadata; deliberately refuses guessed values. */
object RiskSizer {
    fun lots(equity: Double, riskPercent: Double, stopDistancePrice: Double,
             tickSize: Double, tickValuePerLot: Double, minLot: Double, lotStep: Double, maxLot: Double): Double? {
        if (equity <= 0 || riskPercent <= 0 || stopDistancePrice <= 0 || tickSize <= 0 ||
            tickValuePerLot <= 0 || minLot <= 0 || lotStep <= 0 || maxLot < minLot) return null
        val riskMoney = equity * riskPercent / 100.0
        val lossPerLot = stopDistancePrice / tickSize * tickValuePerLot
        if (lossPerLot <= 0) return null
        val raw = riskMoney / lossPerLot
        if (raw < minLot) return null
        return min(maxLot, kotlin.math.floor(raw / lotStep) * lotStep)
    }
}
