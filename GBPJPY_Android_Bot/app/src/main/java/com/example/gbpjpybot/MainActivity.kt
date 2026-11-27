package com.example.gbpjybot

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var engineState: TextView
    private var armed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(15, 23, 42))
        }
        fun label(text: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false): TextView =
            TextView(this).apply {
                this.text = text; textSize = size; setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 8, 0, 8)
            }
        root.addView(label("YVES GBPJPY BOT", 22f, Color.WHITE, true))
        root.addView(label("ANDROID EDITION · STRATEGY V1.6", 12f, Color.LTGRAY))
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.rgb(30, 41, 59))
        }
        status = label("ACCOUNT: METAQUOTES DEMO · NOT CONNECTED", 16f, Color.rgb(251, 191, 36), true)
        engineState = label("ENGINE: READY · WAITING FOR REAL MARKET DATA", 14f, Color.WHITE)
        card.addView(status); card.addView(engineState)
        card.addView(label("Symbol: GBPJPY   |   Entry: M15   |   Trend: H1", 13f, Color.LTGRAY))
        card.addView(label("EMA 50/200 · RSI 14 · ADX 14 (min 15) · ATR 14", 13f, Color.LTGRAY))
        card.addView(label("Score threshold: 5/6 · Trend mode: M15-led", 13f, Color.LTGRAY))
        card.addView(label("Risk: 0.5% · SL: 1.5 ATR · TP: 3 ATR", 13f, Color.LTGRAY))
        card.addView(label("Daily loss cap: 2% · Max trades/day: 3 · Max consecutive losses: 2", 13f, Color.LTGRAY))
        root.addView(card)
        root.addView(label("IMPORTANT", 14f, Color.rgb(251, 191, 36), true))
        root.addView(label("This is the first native Android build. Strategy calculations are implemented, but a verified MetaQuotes demo market-data and order-execution API has not been connected. The app will NOT invent prices, simulate trades, or send orders until that connection is verified.", 14f, Color.WHITE))
        val start = Button(this).apply { text = "ARM DEMO BOT (LOCAL ONLY)" }
        start.setOnClickListener {
            armed = !armed
            start.text = if (armed) "DISARM BOT" else "ARM DEMO BOT (LOCAL ONLY)"
            engineState.text = if (armed) "ENGINE ARMED LOCALLY · NO BROKER ORDERS POSSIBLE" else "ENGINE DISARMED · WAITING FOR REAL MARKET DATA"
        }
        root.addView(start)
        root.addView(label("No passwords are stored. Live trading is not implemented. Demo-only execution will remain disabled until broker connectivity, account type verification, and end-to-end tests are complete.", 12f, Color.LTGRAY))
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
    }
}
