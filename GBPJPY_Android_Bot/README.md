# YVES GBPJPY BOT — Android starter (V1.6 strategy port)

This is the initial native Android Studio project scaffold for YVES GBPJPY BOT. Minimum Android version: Android 10 (API 29); the current project minimum is API 26 for broader compatibility, and the requested Android 10+ devices are supported. It is **not yet a connected trading bot or installable APK**.

## Implemented
- Native Android dashboard shell.
- Kotlin strategy layer for the V1.6 six closed-candle scoring conditions.
- M15-led trend mode (the V1.6 default) and strict H1/M15 mode.
- EMA 50/200, RSI 14, ADX 14, ATR 14 calculations.
- V1.6 defaults: minimum score 5/6, minimum ADX 15, risk 0.5%, SL 1.5 ATR, TP 3 ATR, 2% daily equity loss cap, max 3 trades/day, max 2 consecutive losses.
- Risk sizing helper that requires broker contract metadata rather than guessing.
- BrokerGateway interface marking the exact integration boundary.

## Not implemented / not claimed
- No live or demo market-data feed.
- No MetaQuotes MT4 demo login or order-execution connector.
- No economic-calendar provider.
- No background autonomous execution service.
- No APK has been built or tested on a device.

The official MT4 Android app does not expose a public interface for third-party apps to place trades in its logged-in account. A direct standalone app needs a documented, authorised broker API or another broker-approved integration. Do not enter MT4 passwords into an unverified app or API.

## Build
1. Install Android Studio on a computer.
2. Open this project folder (`GBPJPY_Android_Bot`).
3. Let Gradle sync using Android Gradle Plugin 8.7.3 / Kotlin 2.0.21.
4. Build > Build APK(s).

The initial app deliberately displays `BROKER: NOT CONNECTED`. It does not use fake prices or place pretend orders.

## Strategy input convention
`StrategyEngine.analyse()` expects chronological candle lists (oldest first), with the last item being the most recently CLOSED candle. Supply sufficient history (at least 210 bars) for EMA warm-up. Feed M15 candles and H1 candles separately. The caller must only call the analysis on a new closed M15 candle.

## Next required integration work
1. Obtain written confirmation from MetaQuotes or the relevant MT4 demo server operator of an authorised retail API / FIX / gateway and its demo endpoint. A MetaQuotes-Demo login alone is not an API credential.
2. Implement and security-review the broker adapter, including contract size, tick size/value, volume limits, stop-level rules, order status and reconnect behaviour.
3. Implement a GBP/JPY high-impact news calendar source equivalent to the MT5 filter (GBP and JPY, 30 minutes before/after).
4. Add persistent daily baseline, trade count, consecutive-loss tracking, break-even at 1R, trailing stop from 1.5R at 1 ATR, and CSV/cloud audit journal.
5. Validate indicator values against MT4/MT5 on identical historical candles and run demo-only integration tests before enabling execution.


## Project decisions (confirmed)
- App name: YVES GBPJPY BOT
- Mode: fully automatic, demo-only during development and validation
- Intended account: MetaQuotes MT4 demo
- Risk per trade: 0.5%
- Target platform: Android 10 or newer
- Strategy reference: `GBPJPY_Intelligent_Signal_Engine_V1_6.mq5` (MQL5 source). This is a strategy reference, not an MT4 EA; the Android Kotlin implementation is a separate port and must be validated against identical candle data.
