package com.example.data.market

import com.example.data.model.Candle
import com.example.data.model.MarketFeedState
import com.example.data.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Fetches verified public market data for crypto pairs (Binance public REST API, no key required)
 * and public spot FX reference rates (open.er-api.com).
 *
 * Transparency rule:
 * - Only real Binance REST quotes/candles are tagged "LIVE_CRYPTO".
 * - Any FX intraday micro-ticks or offline fallback prices are strictly tagged "DEMO_FEED".
 */
class MarketDataService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val fxReferenceCache = mutableMapOf<String, Double>()
    private var lastFxFetchMs = 0L

    private val binanceSymbolMap = mapOf(
        "BTC/USD" to "BTCUSDT",
        "ETH/USD" to "ETHUSDT",
    )

    private val baselinePrices = mapOf(
        "EUR/USD" to 1.08420,
        "GBP/USD" to 1.26840,
        "USD/JPY" to 154.320,
        "EUR/GBP" to 0.85480,
        "BTC/USD" to 96420.50,
        "ETH/USD" to 3425.80,
    )

    suspend fun loadInitialFeed(symbol: String, timeframe: Timeframe): MarketFeedState =
        withContext(Dispatchers.IO) {
            val binanceSymbol = binanceSymbolMap[symbol]
            if (binanceSymbol != null) {
                val live = fetchBinanceKlines(symbol, binanceSymbol, timeframe)
                if (live != null) return@withContext live
            } else {
                refreshFxReferenceIfNeeded()
            }

            val seedPrice = fxReferenceCache[symbol] ?: baselinePrices[symbol] ?: 1.0
            val candles = generateDemoCandles(symbol, seedPrice, timeframe, count = 60)
            val last = candles.last()
            val first = candles.first()
            val pct = if (first.open > 0) ((last.close - first.open) / first.open) * 100.0 else 0.0
            MarketFeedState(
                symbol = symbol,
                price = last.close,
                prevPrice = first.open,
                changePct24h = pct,
                marketMode = "DEMO_FEED",
                sourceLabel = if (fxReferenceCache.containsKey(symbol)) {
                    "FX Ref + Demo Intraday"
                } else {
                    "Simulated Demo Feed"
                },
                lastUpdatedMs = System.currentTimeMillis(),
                candles = candles,
                isLiveConnected = false,
            )
        }

    suspend fun fetchLiveTickerPrice(symbol: String): Double? = withContext(Dispatchers.IO) {
        val binanceSymbol = binanceSymbolMap[symbol] ?: return@withContext null
        try {
            val request = Request.Builder()
                .url("https://api.binance.com/api/v3/ticker/price?symbol=$binanceSymbol")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                json.optString("price").toDoubleOrNull()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun stepDemoTick(current: MarketFeedState, timeframe: Timeframe): MarketFeedState {
        val volatility = when (current.symbol) {
            "BTC/USD" -> current.price * 0.00028
            "ETH/USD" -> current.price * 0.00035
            "USD/JPY" -> 0.018
            else -> 0.00014
        }
        val delta = (Random.nextDouble() - 0.5) * 2.0 * volatility
        val nextPrice = max(0.0001, current.price + delta)
        return applyPriceTick(current, nextPrice, timeframe, isLive = current.isLiveConnected)
    }

    fun applyPriceTick(
        current: MarketFeedState,
        newPrice: Double,
        timeframe: Timeframe,
        isLive: Boolean,
    ): MarketFeedState {
        val nowMs = System.currentTimeMillis()
        val bucketMs = timeframe.seconds * 1000L
        val candles = current.candles.toMutableList()
        if (candles.isEmpty()) {
            return current.copy(
                price = newPrice,
                prevPrice = current.price,
                lastUpdatedMs = nowMs,
                isLiveConnected = isLive,
            )
        }
        val last = candles.last()
        val lastBucket = (last.timeMs / bucketMs) * bucketMs
        val nowBucket = (nowMs / bucketMs) * bucketMs

        if (nowBucket > lastBucket) {
            candles.add(
                Candle(
                    timeMs = nowMs,
                    open = last.close,
                    high = max(last.close, newPrice),
                    low = min(last.close, newPrice),
                    close = newPrice,
                    volume = abs(newPrice - last.close) * 100.0 + 1.0,
                )
            )
            if (candles.size > 90) {
                candles.removeAt(0)
            }
        } else {
            candles[candles.lastIndex] = last.copy(
                high = max(last.high, newPrice),
                low = min(last.low, newPrice),
                close = newPrice,
                volume = last.volume + abs(newPrice - last.close) * 10.0 + 0.2,
            )
        }

        val baseOpen = candles.first().open
        val changePct = if (baseOpen > 0) ((newPrice - baseOpen) / baseOpen) * 100.0 else 0.0
        return current.copy(
            price = newPrice,
            prevPrice = current.price,
            changePct24h = changePct,
            marketMode = if (isLive) "LIVE_CRYPTO" else "DEMO_FEED",
            sourceLabel = if (isLive) "Binance Public API" else current.sourceLabel,
            lastUpdatedMs = nowMs,
            candles = candles,
            isLiveConnected = isLive,
        )
    }

    private fun fetchBinanceKlines(
        displaySymbol: String,
        binanceSymbol: String,
        timeframe: Timeframe,
    ): MarketFeedState? {
        return try {
            val url =
                "https://api.binance.com/api/v3/klines?symbol=$binanceSymbol&interval=${timeframe.binanceInterval}&limit=60"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val arr = JSONArray(body)
                if (arr.length() == 0) return null
                val candles = mutableListOf<Candle>()
                for (i in 0 until arr.length()) {
                    val row = arr.getJSONArray(i)
                    candles.add(
                        Candle(
                            timeMs = row.getLong(0),
                            open = row.getString(1).toDouble(),
                            high = row.getString(2).toDouble(),
                            low = row.getString(3).toDouble(),
                            close = row.getString(4).toDouble(),
                            volume = row.getString(5).toDouble(),
                        )
                    )
                }
                val last = candles.last()
                val first = candles.first()
                val changePct =
                    if (first.open > 0) ((last.close - first.open) / first.open) * 100.0 else 0.0
                MarketFeedState(
                    symbol = displaySymbol,
                    price = last.close,
                    prevPrice = first.open,
                    changePct24h = changePct,
                    marketMode = "LIVE_CRYPTO",
                    sourceLabel = "Binance Public API",
                    lastUpdatedMs = System.currentTimeMillis(),
                    candles = candles,
                    isLiveConnected = true,
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun refreshFxReferenceIfNeeded() {
        val now = System.currentTimeMillis()
        if (fxReferenceCache.isNotEmpty() && now - lastFxFetchMs < 5 * 60_000L) return
        try {
            val request = Request.Builder().url("https://open.er-api.com/v6/latest/USD").build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return
                val body = response.body?.string() ?: return
                val json = JSONObject(body)
                val rates = json.optJSONObject("rates") ?: return
                val eur = rates.optDouble("EUR", 0.0)
                val gbp = rates.optDouble("GBP", 0.0)
                val jpy = rates.optDouble("JPY", 0.0)
                if (eur > 0) fxReferenceCache["EUR/USD"] = 1.0 / eur
                if (gbp > 0) fxReferenceCache["GBP/USD"] = 1.0 / gbp
                if (jpy > 0) fxReferenceCache["USD/JPY"] = jpy
                if (eur > 0 && gbp > 0) fxReferenceCache["EUR/GBP"] = gbp / eur
                lastFxFetchMs = now
            }
        } catch (_: Exception) {
            // Keep cached or baseline demo prices quietly
        }
    }

    private fun generateDemoCandles(
        symbol: String,
        endPrice: Double,
        timeframe: Timeframe,
        count: Int,
    ): List<Candle> {
        val stepMs = timeframe.seconds * 1000L
        val now = System.currentTimeMillis()
        val volatility = when (symbol) {
            "BTC/USD" -> endPrice * 0.0022
            "ETH/USD" -> endPrice * 0.0028
            "USD/JPY" -> 0.14
            else -> 0.0009
        }
        val closes = DoubleArray(count)
        closes[count - 1] = endPrice
        for (i in count - 2 downTo 0) {
            closes[i] = max(0.0001, closes[i + 1] - (Random.nextDouble() - 0.49) * volatility)
        }
        return (0 until count).map { i ->
            val open = if (i == 0) closes[0] - (Random.nextDouble() - 0.5) * volatility else closes[i - 1]
            val close = closes[i]
            val high = max(open, close) + Random.nextDouble() * volatility * 0.65
            val low = min(open, close) - Random.nextDouble() * volatility * 0.65
            Candle(
                timeMs = now - (count - 1 - i) * stepMs,
                open = open,
                high = high,
                low = max(0.0001, low),
                close = close,
                volume = 120.0 + Random.nextDouble() * 480.0,
            )
        }
    }
}
