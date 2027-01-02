<div align="center">

# MC Stock Market

**《我的世界》动态股市与金融生态 Mod · Dynamic Stock Market & Financial Ecosystem for Minecraft**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-52A535?style=for-the-badge)](https://www.minecraft.net/)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1%2B-F27405?style=for-the-badge)](https://neoforged.net/)
[![Java](https://img.shields.io/badge/Java-21-007396?style=for-the-badge)](https://adoptium.net/)
[![Version](https://img.shields.io/badge/Version-v2.0.0-2563EB?style=for-the-badge)](https://github.com/leifwong18/minecraft-stock-market-mod/releases/tag/v2.0.0)
[![License](https://img.shields.io/badge/License-MIT-7C3AED?style=for-the-badge)](#license)

**Languages / 語言切換**  
[English](#english) · [粵語 (繁體中文-香港)](#粵語-繁體中文-香港) · [繁體中文 (台灣)](#繁體中文-台灣) · [简体中文](#简体中文)

</div>

---

## English

**MC Stock Market** (by **Leif Wong**) is a comprehensive dynamic financial ecosystem mod for **Minecraft `1.21.1` (NeoForge)**. It transforms vanilla survival into a living **CR (Credit Point)** economy: a stock exchange synchronized with the Overworld day/night cycle (daily K-lines, daytime trading, night closure, sleep-to-opening-gap), 6 sector-based corporations plus the MC-600 Index ETF, two-tier Major Shareholders & Corporate Board voting, short-term binary options, a Stock Redstone Sensor, a 24h Central Bank AMM FX pool, commercial loans & IGS private security, a full-registry dynamic survival vending machine & handheld online express shop, a midnight Black Market trader, wax-sealed ruin certificates, seamless 2D `6×4` Wall OLED LED screens, a custom Securities Broker counter, and 22 advancements — where everyday mining, building, farming, brewing, enchanting, combat, shopping, and underground trades probabilistically move the market, and your holdings feed real survival perks back into the world.

### Table of Contents (English)
- [1. Items, Blocks, Financial Relics, Ruin Loot & NPCs](#1-items-blocks-financial-relics-ruin-loot--npcs)
- [2. Six Financial Halls, Board Voting, Binary Options & Full-Registry Shop](#2-six-financial-halls-board-voting-binary-options--full-registry-shop)
- [3. Listed Companies, ETF & Two-Tier Shareholder Perks](#3-listed-companies-etf--two-tier-shareholder-perks)
- [4. Realistic Daily K-Lines, Night Closure, Pricing Engine & Math Formulas](#4-realistic-daily-k-lines-night-closure-pricing-engine--math-formulas)
- [5. What Gameplay Actions Move the Market? (Exact Probabilities & Sentiment)](#5-what-gameplay-actions-move-the-market-exact-probabilities--sentiment)
- [6. Central Bank FX (AMM), Margin Liquidation, Ranks, Loans, Earnings, Breakers & Redstone Sensor](#6-central-bank-fx-amm-margin-liquidation-ranks-loans-earnings-breakers--redstone-sensor)
- [7. Languages, Commands, Test Campus Map & Building from Source](#7-languages-commands-test-campus-map--building-from-source)

---

### 1. Items, Blocks, Financial Relics, Ruin Loot & NPCs

Built with dozens of custom 16×16 Minecraft pixel-art textures and **100% crisp, zero-blur native Minecraft GUIs** across every screen:

| Item / Block | Recipe / Acquisition | Core Purpose & Interaction |
| :--- | :--- | :--- |
| **Portable Stock Terminal** (`stock_phone`) | 5× Iron Ingot + 1× Glass Pane + 1× Redstone + 1× Emerald | Right-click anywhere to open the financial terminal; **permanently exempt from overdue debt seizure**. |
| **Exchange Terminal** (`stock_terminal`) | 6× Iron Block + 1× Glass + 1× Portable Terminal + 1× Redstone Block | Placeable trading workstation; also serves as the **Securities Broker villager's POI workstation**. |
| **Wall Market LED Screen** (`stock_led_board`) | 5× Iron Ingot + 1× Glowstone Dust + 2× Redstone + 1× Comparator (yields `2`) | Seamless multi-block OLED wall up to **`6×4`** (`96`-block render distance) displaying live `● OPEN / 🌙 CLOSED / HALT` badges and trading day; **Right-Click** opens a dedicated zero-blur config screen to select display mode (Overview / Big K-Line / FX Wall), tracked symbol, and redstone alert rules. |
| **Stock Redstone Sensor** (`stock_redstone_sensor`) | 1× Observer + 1× Comparator + 4× Redstone + 2× Iron Ingot + 1× Emerald | **New in v2.0.0**: Right-click to configure 4 redstone output modes (`ABOVE` threshold → 15, `BELOW` threshold → 15, `CHANGE_ANALOG` 0–15, `MARKET_STATUS` 0 Open / 5 Night / 10 Winter / 15 Breaker). Zero-lag 40-tick updates drive lamps, note blocks, and pistons! |
| **CR Self-Service Vending Machine** (`cr_vending_machine`) | 2× Iron Block + 2× Glass + 2× Emerald + 1× Chest + 2× Redstone (also generates in villages/ruins) | **`1×2` tall** cabinet; dynamically rotates **36 daily sell + 20 daily buyback** offers from the entire safe vanilla survival item registry with stock- and macro-linked prices; includes a **Multiplayer NBT Free Market**. |
| **Handheld Online Shop Terminal** (`online_shop_terminal`) | 4× Iron Ingot + 1× Ender Pearl + 1× Glass Pane + 2× Emerald + 1× Paper | Order vending items from anywhere (`5%` shipping, `3–25 CR`); **same-day orders bundle into 1 single-slot Express Parcel with 50% extra shipping refunded** and an unboxing animation; **exempt from debt seizure**; orders & refunds probabilistically move **EEX**. |
| **Daily Financial Newspaper** (`daily_newspaper`) | 3× Paper + 1× Ink Sac + 1× Emerald (or 1-click top tab / inventory view) | Crisp zero-blur broadsheet showing macro season, top gainers/losers, vending spotlights, richest trader, and headlines. |
| **Physical Stock Certificate** (`stock_certificate`) | Blank certificates found in ruins loot, or withdrawn in Exchange [Supply & Perks] | **Blank**: Right-click to open issue desk, Shift+Right-Click to print 1 share of your largest holding.<br>**Issued** (enchantment glint): Frameable, tradeable face-to-face, drops on death, right-click to redeem instantly. |
| **Financial Relics & Relic Bar** | Ruins loot / Black Market; equip in the dedicated **Relic Bar** (top tab or `E` inventory button — active without holding!) | **Golden Abacus** (`golden_abacus`): **-30%** fees (including Close-All & Options);<br>**Insider Pocket Watch** (`insider_pocket_watch`): boosts Broker tip accuracy **`70% → 85%`**;<br>**Hedging Talisman** (`hedging_talisman`): halves SEC windfall tax & crash/liquidation penalties. |
| **Wax-Sealed Ruins Loot** | Tiered loot: Villages/Shipwrecks (T1) → Nether Fortresses/Bastions (T2) → End Cities/Ships (T3) | `ancient_stock_certificate` & `distressed_junk_bond`: Right-click plays an interactive **wax-seal unsealing animation** for blue-chip shares, junk bond payouts, or gag paper. |
| **Play Guide Book** (`stock_guide_book`) | Free on first join (or 1× Book + 1× Emerald) | 10-chapter interactive multilingual handbook covering trading, probabilities, perks, and redstone automation. |
| **Securities Broker Villager** (Custom Counter NPC) | Place an Exchange Terminal near an unemployed villager (non-invulnerable) | Right-click opens a **standalone Broker Counter UI** (completely replacing vanilla trades): 1-click Insider Tips (`30 CR` or `3 Emeralds`, `70%` / `85%` accuracy with exact landing ETA), CR Financial Supply Shop, and **IGS Iron Golem Security** hiring (actively defends against monsters & Debt Collectors). |
| **Midnight Black Market Trader** (Underground NPC) | Spawns at night (or `/stock admin blackmarket`) | Sells 5 underground items: **Leaked Earnings Draft** (daily cooldown), **PR Amnesty Letter**, **Express Airdrop Pass**, **Short Sniper Order** (0-fee short + wider liquidation cushion), and Ancient Certificates; **every purchase probabilistically ripples related stocks!** |
| **Experimental Showcase Module (#6)** | `wall_street_bull_statue` & `profit_curve_frame` (isolated package, toggleable via `enableExperimentalShowcase`) | **Wall Street Bull Statue**: `Shift+Right-Click` toggles Golden Bull / Obsidian Bear; Right-Click prints live macro & sector brief.<br>**Asset Curve Frame**: Wall BER rendering the placer's live net-worth curve; Right-Click toggles Privacy Mode. |

---

### 2. Six Financial Halls, Board Voting, Binary Options & Full-Registry Shop

Six native Minecraft Creative-style top tabs give instant access (`E` or `ESC` closes anytime), with a floating green/red feedback banner on every action:

1. **Stock Exchange** (5 clean sub-tabs)
   - **[Trade]**: 40 dense daily OHLC candlesticks (Lv.2+ MA5, Lv.3+ MA10), live `● OPEN / 🌙 CLOSED` countdown & trading day badge; minimalist `Qty EditBox + MAX` with **Long / Short** and **Spot 1x / 2x / 3x / 5x** (full **T+0**, Lv.0 rookies can short immediately).
   - **[Orders]**: **Take-Profit (TP)** and **Stop-Loss (SL)** limit sell orders that execute automatically even while offline.
   - **[Supply & Perks]**: Daily corporate physical supply orders, two-tier shareholder status, certificate withdrawal, and quick IGS guard hiring.
   - **[History]**: Last 20 trades across spot, margin, options, FX, dividends, vending, and supply contracts.
   - **[Options] (New in v2.0.0)**: Buy **Short-Term Binary `CALL` / `PUT` Options** expiring at **Today's Close** or **3-Day Close**, across 3 strike tiers (`±3%` `2.0×/1.8×`, `±6%` `3.3×/2.8×`, `±10%` `5.2×/4.2×`), `20–2000 CR` premium. **Max loss is strictly capped at your upfront premium — zero liquidation, zero debt!**
2. **Central Bank FX**
   - **[Physical Exchange (Open 24h)]**: Two-way **Emerald (`EMR/CR`), Diamond (`DIA/CR`), Netherite Ingot (`NET/CR`)** ⇄ CR conversion using AMM exponential pricing & stepped slippage; stays open 24h even during night market closure.
   - **[FX Contracts (Market Hours)]**: Open leveraged **Long / Short** currency contracts up to `5x`.
3. **Commercial Loans**
   - Credit limit, principal, macro-scaled daily interest, and 1-click borrow/repay; overdue loans execute strict asset clawback (pending online orders & leveraged/FX positions → cash → stocks → undervalued inventory salvage; `stock_phone` & `online_shop_terminal` permanently exempt) plus Iron Golem Debt Collectors.
4. **Positions & Corporate Board Meeting (New in v2.0.0)**
   - Paginated overview of all **Spot / Stock Contracts / FX Contracts / Options** with filter pills, 1-click close, and Close-All.
   - Built-in **[Board Meeting]** button (or `/stock board`): every 2 trading days at close, Tier 2 Board Directors vote on 4 strategic corporate dilemmas (**2.5% Special Cash Dividend vs R&D**, **Share Buyback vs Secondary Offering**, **Defensive Reserve vs High-Stakes M&A**, **ST Restructuring vs Leveraged Turnaround**); single-player resolves immediately, multiplayer tallies share-weighted votes.
5. **Relic Bar** · **Daily Financial Newspaper**: 1-click zero-blur access from the top tab bar.
6. **Full-Registry Dynamic Vending & Online Express**: Scans `BuiltInRegistries.ITEM` for all safe vanilla survival items (strictly excluding command blocks, bedrock, barriers, spawn eggs, etc.) + 8 curated safe collectibles, rotating **36 daily sell + 20 daily buyback** offers; pre-delivery online refunds deduct a `20%` shipping cancellation fee (min `1 CR`) to block zero-cost sentiment spam.

---

### 3. Listed Companies, ETF & Two-Tier Shareholder Perks

**Two-Tier Strict `AND` Thresholds** (no overdue debt; **both share count AND market value required**, blocking penny-stock cheese; configurable in `mc_stock_market-server.toml`):
- **Tier 1 — Major Shareholder**: `≥ 100 unlocked shares` **AND** `≥ 15,000 CR value` → survival perks, weekly physical dividends, 25% IGS security discount.
- **Tier 2 — Board Director**: `≥ 300 unlocked shares` **AND** `≥ 50,000 CR value` → **Board Meeting voting**, special cash dividends, and Super Bull ultimate perk upgrades!

| Code | Corporation | Sector | Daily Supply Order (100% `+45`, max 2/day) | Tier 1 Major Shareholder Perk (≥100 sh & ≥15k CR) | Super Bull Ultimate Perk (`≥ 140 CR` / ETF `≥ 135 CR`, Board Director) |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | Deepslate Mining | Mining & Smelting | 32 Iron Ingots → `+95 CR` | Haste I (`Y < 0` Haste II) + `30%` bonus `+4` mining XP | Haste II + bonus ore drops (`50%` major / `25%` global) + smelting XP |
| **IGS** | Iron Golem Security | Defense & Security | 32 Arrows → `+100 CR` | Resistance I + 18-block Golem guard + mob bounty (`200 CR/day` cap) + `< 30%` HP emergency shield (90s CD) | Periodic Absorption I + `+5 CR` mob bounty (daily cap enforced) |
| **BKC** | Block Construction | Infrastructure | 64 Stone Bricks → `+80 CR` | Native 1.21.1 **`+1.5`** block reach + Builder Haste I + `14%` safe-whitelist block rebate | **`+2.5`** block reach + **`25%`** whitelist block rebate + `+8 CR` per 32 valid blocks (`120 CR/day` cap) |
| **EEX** | End Express | Interdimensional Logistics | 8 Ender Pearls → `+120 CR` | Speed I + zero pearl fall damage + pearl/rocket conservation | Speed II + Jump II + **`35%`** chance to save Ender Pearls & Elytra Rockets |
| **VAG** | Villager AgriFood | Farming & Food | 32 Wheat → `+85 CR` | `-35%` hunger exhaustion + **guaranteed 2× crop harvest** | Slow auto-feed + **`40%`** twin baby animals on breeding |
| **RST** | Redstone Tech | Tech & Enchanting | 16 Redstone Blocks → `+110 CR` | Reduced enchanting cost + bonus XP | **`-40%`** enchanting level cost + **`+65%`** XP from all sources |
| **ETF** | MC-600 Index ETF | Market Index | — (equal-weight average of 6 stocks) | Hero of the Village I + Luck I | Global **Golden Age**: everyone gets Hero I + Luck I & `+1 CR` bonus on mining/fishing/kills |

---

### 4. Realistic Daily K-Lines, Night Closure, Pricing Engine & Math Formulas

Driven by a **dual-engine model** (autonomous regime/macro evolution + player/world/black-market shocks) synchronized directly to Overworld time:

| Cadence | Default Schedule | Config Key (`mc_stock_market-server.toml`) | Role |
| :--- | :---: | :--- | :--- |
| **Intraday Live Micro-Tick** | **Every 2 seconds** (`40 ticks`, open hours only) | `live_refresh_ticks` | Updates live spot price and dynamically shapes today's forming daily candle |
| **Daily K-Line Open / Close** | **1 Trading Day = 1 Overworld Day** (`06:00` Open → `19:00` Close) | `enable_night_market_close` | Morning Bell discharges overnight sentiment into a `±6%` Opening Gap; Evening Bell seals the daily K-line, settles expiring options & board votes, and starts Night Closure (sleeping rings Morning Bell immediately!) |
| **4 Macro Economic Seasons** | Rotates every **3–5 trading days** | Built-in | `Boom` / `Recovery` / `Stagflation` / `Winter` — scales market drift, loan interest rates, and vending prices |

#### 4.1 2-Second Intraday Micro-Tick Formula (`stepIntradayTick`)

$$
\Delta r_{\text{micro}} = \mathrm{clamp}\Big(r_{\text{noise}}^{\mu} + r_{\text{regime}}^{\mu} + r_{\text{rot}}^{\mu} + r_{\text{sent}}^{\mu},\ -0.012,\ +0.012\Big)
$$

$$
P_{t+1} = \max\big(5.0,\ P_t \cdot (1 + \Delta r_{\text{micro}})\big), \qquad S_{t+1} = 0.96 \cdot S_t
$$

- **Micro noise**: $r_{\text{noise}}^{\mu} = \mathrm{clamp}(\mathcal{N}(0,1) \cdot 0.0022 \cdot \sigma_{\text{regime}},\ -0.007,\ +0.007)$
- **Micro regime drift**: $r_{\text{regime}}^{\mu} = 0.08 \cdot \mu_{\text{regime}}$
- **Micro rotation**: Hot `★` `+0.0014`, Cold `-0.0012`, others `0`
- **Micro sentiment bleed**: $r_{\text{sent}}^{\mu} = 0.010 \cdot \tanh(S_t / 60)$

#### 4.2 Daily Open Gap & Close Settlement Formula (`openTradingDay` / `closeTradingDay`)

- **Morning Opening Gap**: Overnight sentiment $S_{\text{night}}$ discharges at `06:00` (or upon sleeping) as $\Delta_{\text{gap}} = \mathrm{clamp}(0.06 \cdot \tanh(S_{\text{night}} / 55),\ -0.06,\ +0.06)$, opening a fresh daily K-line candle.
- **Daily Close Settlement**:

$$
\Delta R_{\text{raw}} = r_{\text{noise}} + r_{\text{regime}} + r_{\text{rot}} + r_{\text{sent}} + r_{\text{rev}} + r_{\text{inst}} + r_{\text{macro}}
$$

$$
\Delta R = \mathrm{clamp}\big(\Delta R_{\text{raw}},\ -L,\ +L\big), \qquad P_{\text{close}} = \max\big(5.0,\ P_{\text{open}} \cdot (1 + \Delta R)\big)
$$

| Component | Exact Formula | Notes & Parameters |
| :--- | :--- | :--- |
| **Noise** (`r_noise`) | $\mathrm{clamp}(\mathcal{N}(0,1)\cdot 0.015 \cdot \sigma_{\text{regime}},\ -0.045,\ +0.045)$ | Reduced `-35%` during Board [Defensive Reserve] |
| **Regime Drift** (`r_regime`) | $0.75 \times \mu_{\text{regime}}$ | 5 independent stock trend regimes |
| **Sector Rotation** (`r_rot`) | Hot `+0.008` / Cold `-0.007` / others `0` | Periodic institutional sector rotation |
| **Sentiment Shock** (`r_sent`) | $0.085 \times \tanh(S / 55)$ | Downside shocks cushioned `-30%` during Board [Share Buyback] |
| **Mean Reversion** (`r_rev`) | $0.010 \times \ln\big(P_{\text{base}}^{\text{eff}} / \max(5.0,\ P_{\text{open}})\big)$ | `100 CR` default anchor, permanently boosted by Board Equity Offerings |
| **Institutional Flow** (`r_inst`) | `P > 180`: $-\min(0.028, \frac{P-180}{1600})$; `P < 40` (non-ST): $+\min(0.025, \frac{40-P}{950})$ | Profit-taking near highs, bargain buying near lows |
| **Price Limits & Inertia** | Normal `±12%`, `*ST` `±6%` | Carries **55%** sentiment inertia: $S_{\text{next}} = 0.55 \cdot S$ |
| **MC-600 ETF** | $P_{\text{ETF}} = \frac{1}{6}\sum_{i=1}^{6} P_i$ | Exact equal-weight average of all 6 stocks |

#### 4.3 Autonomous Market Regimes (`MarketRegime`)

| Regime | Roll Probability | Base Drift (`μ`) | Volatility (`σ`) | Behavior |
| :--- | :---: | :---: | :---: | :--- |
| `SIDEWAYS` | **25%** | `0.000` | `1.00×` | Range-bound consolidation |
| `SLOW_BULL` | **25%** | `+0.012` | `1.15×` | Steady upward trend |
| `SLOW_BEAR` | **20%** | `-0.012` | `1.15×` | Gradual pullback |
| `CRAZY_BULL` | **15%** | `+0.028` | `1.45×` | High-momentum breakout rally |
| `CRASH_PANIC` | **15%** | `-0.026` | `1.50×` | Volatile panic sell-off |

#### 4.4 Anti-Exploit Decay, Adaptive Scaling & Gentle SEC Windfall Tax

1. **Multi-Layer Anti-Exploit Guards**: Silk Touch mining ignored; dimension-aware 512-block placement LRU prevents place-and-break loops; wooden/stone tool crafting excluded; anvil requires genuine repair/enchant merge (renaming ignored).
2. **60-Second Marginal Decay**: Within any **60s (`1200 ticks`)** window per player per stock: `0–50` sentiment = **100%**, `50–100` = **30%**, `> 100` = **0%**.
3. **Adaptive Player-Count Scaling (`AdaptiveMode`)**:

| Mode | Online Players | Per-Player Cycle Cap | World/Boss Multiplier (`env`) | Macro News Interval |
| :--- | :---: | :---: | :---: | :---: |
| `SOLO` | `≤ 1` | `±65.0` | `2.5×` | Every `6` cycles |
| `SMALL` | `2 – 5` | `±45.0` | `1.6×` | Every `8` cycles |
| `MULTI` | `≥ 6` | `±30.0` | `1.1×` | Every `12` cycles |

4. **Gentle SEC Windfall Tax**: Profits `≤ 400 CR` are **100% exempt**. Only triggers when a single sell nets `> 400 CR` within `6` cycles of buying AND the player contributed `≥ 25` sentiment (`≥ 80%` of server total) → **25%** tax (halved by [Hedging Talisman]).

---

### 5. What Gameplay Actions Move the Market? (Exact Probabilities & Sentiment)

Survival, commerce, and underground actions roll **probabilistically** (nighttime actions accumulate in overnight sentiment for the next morning's Opening Gap!). Estimated price impact:

$$
\text{estPct} = 11\% \times \tanh\left(\frac{S_{\text{applied}}}{55}\right)
$$

| Tier | Trigger Chance | Gameplay Action | Target | Raw `ΔS` | Economic Rationale |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **Frequent** | **28%** | Mine Coal/Copper/Lapis · Iron/Gold/Nether Gold · Nether Quartz Ore | `DSM` | `-2.5` / `-5.5` / `-4.0` | Higher ore supply lowers mining margins |
| **Frequent** | **28%** | Mine Redstone Ore · Break Redstone components | `RST` | `-6.0` / `-6.0` | Surplus redstone or dismantled circuits |
| **Frequent** | **28%** | Harvest mature crops · Eat regular food · Bonemeal growth (22%) | `VAG` | `-3.5` / `+6.0` / `+2.5` | Harvest supply vs food & fertilizer demand |
| **Frequent** | **28%** | Place valid building blocks · Break bricks/glass · Chop natural logs (25%) | `BKC` | `+2.5` / `-2.0` / `-3.0` | Construction demand vs demolition/lumber supply |
| **Frequent** | **28%** | Kill common hostile mobs · Block attack with Shield (25%) | `IGS` | `-4.0` / `+3.5` | Safer perimeter vs active defense demand |
| **Frequent** | **30%** | Place Rails/Powered Rails · Use Wind Charge/Ender Pearl/Firework (35–50%) | `EEX` | `+4.5` / `+2.0~+5.5` | Rail transit & express travel consumables |
| **Commerce** | **35%–65%** | Villager Trade (35%) · Vending Buy/Sell (45%) · Online Order/Refund (65%/55%) | `VAG`/`BKC`/`EEX`/Linked | `±3.0 ~ ±11.0` | Retail volume, courier rush or refund volatility (bidirectional) |
| **Medium** | **50%** | Mine Emerald Ore · Smelt Metal Ingots · Real Anvil Repair/Combine | `DSM` | `-8.0` / `+2.5×qty` / `+15.0` | Rare supply vs metallurgy consumption |
| **Medium** | **50%** | Place/Craft Redstone parts, 1.21 Crafter (`crafter`), Copper Bulb (`copper_bulb`) | `RST` | `+8.0` / `+12.0` | Automation hardware installations |
| **Medium** | **50%** | Craft Iron/Diamond/Netherite Gear or 1.21 Mace (`mace`) | `DSM` + `IGS` | `+10/+22/+50` (`IGS` `0.45×`) | Metal usage & equipment procurement |
| **Medium** | **50%** | Brew/Drink Potions · Fishing · Fine Food · Butcher Livestock | `RST` / `VAG` | `+7.0/+4.0` · `+12/+14/-6.5` | Alchemy R&D & fine dining vs meat supply |
| **Medium** | **50%** | Kill Enderman/Shulker · Kill 1.21 Breeze (`breeze`)/Bogged (`bogged`) | `EEX` / `IGS` | `-7.5` / `+9.0` | Dimensional supply vs Trial Chamber threat |
| **Black Market** | **55%–70%** | Purchase any of the 5 Midnight Black Market items | Linked / `EEX` / Market | Bidirectional `±8.0 ~ ±22.0` | Underground capital flows shake related sectors |
| **High-Value** | **58%** | Mine Diamond / Ancient Debris · Place Shulker Box · Enchant · Breed · Dimension Travel | Linked | `-20/-40` · `+20` · `+18/+38` · `+16` · `+30` | Rare ore shocks & high-tier logistics/R&D surges |
| **High-Value** | **58%** | Creeper Explosion · TNT Blast · Trigger Totem of Undying (60%) | `IGS` / `BKC` | `+25/+12` · `+38` · `+18.0` | Disaster claims, reconstruction & near-death alerts |
| **Major Event** | **78%** | Place Beacon / Conduit · Sleep Night · Player Death · Slay Ender Dragon / Wither / Warden | `DSM`/`IGS`/`EEX` | `±28 ~ ±130×env` | Mega-projects, panic waves & world-boss victories |
| **Contract** | **100%** | **Corporate Physical Supply Order** (max 2/stock/player/day) | Target Stock | **`+45.0`** (guaranteed) | Earn `80–120 CR` & boost price + weekly earnings |

> **World & FX Couplings**: Dusk `VAG +15×env` · Rain `VAG +6.0` · Full Moon `IGS +20×env` · New Moon `IGS -15×env` · Village Raid `IGS +45×env` · Thunderstorm `RST -10×env` · Depositing Diamonds into FX injects `-2.0/gem` into `DSM`; depositing Emeralds injects `+0.2/gem` into `VAG`.

---

### 6. Central Bank FX (AMM), Margin Liquidation, Ranks, Loans, Earnings, Breakers & Redstone Sensor

#### 6.1 Central Bank FX AMM Exponential Curve & Stepped Slippage

Each FX pool tracks net imbalance `I` (deposits raise `I` and lower rate; withdrawals lower `I` and raise rate):

$$
\text{Spot}(I) = \mathrm{clamp}\!\left(R_{\text{base}} \cdot \exp\!\left(-k \cdot \frac{I}{\text{Scale}}\right),\ R_{\min},\ R_{\max}\right)
$$

- **Per-Unit Midpoint Slippage**: Every unit prices at midpoint `I ± 0.5`, guaranteeing zero round-trip arbitrage; exceeding the daily soft cap doubles impact (`2k`) and adds a **5%** surcharge.

| FX Pair | Backing Gem | Base Rate | `[Min, Max]` | Impact `k` | Depth `Scale` | Deposit/Withdraw Fee | Default Soft Cap |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`EMR/CR`** | Emerald | `10 CR` | `[4, 22]` | `0.32` | `256` | `1.2%` / `1.5%` | `128` |
| **`DIA/CR`** | Diamond | `100 CR` | `[50, 240]` | `0.28` | `64` | `1.0%` / `1.2%` | `32` |
| **`NET/CR`** | Netherite Ingot | `800 CR` | `[450, 1650]` | `0.25` | `16` | `1.0%` / `1.5%` | `8` |

#### 6.2 Taxes, 85% Online Liquidation, Trader Ranks & Commercial Loans

- **Fees**: Spot buy `0.3%`, sell `0.8% × Rank Discount` (FIFO); FX contract open/close `0.2%`; [Golden Abacus] cuts ALL fees (including Close-All & Options) by **-30%**.
- **85% Online Liquidation**: $\text{Margin} = (P_{\text{entry}} \cdot Q) / \text{Leverage}$ ; liquidates at `≤ -85%` margin **only while online** (strict offline protection), rolling shortfalls into enforceable debt.
- **Commercial Loans & Anti-Hiding Clawback**: 7-MC-day term, `2%/day` normal / `5%/day` overdue interest (macro-scaled); overdue accounts enforce **① Clawback pending online orders & leveraged/FX positions → ② Cash → ③ Stocks → ④ Undervalued inventory salvage (`stock_phone` & `online_shop_terminal` permanently exempt)** + attackable Iron Golem Debt Collectors.

| Rank | Title | Realized PnL | Loan Limit | Max Orders | Sell Stamp Duty | Max Leverage | Unlocks |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| Lv.0 | Market Rookie | `0 CR` | `1,000 CR` | `3` | `100%` | `2x` (Shorts enabled) | Base K-lines, Options & all halls |
| Lv.1 | Day Trader | `5,000 CR` | `3,000 CR` | `5` | `90%` | `3x` | Higher leverage & order slots |
| Lv.2 | Wall Street Wolf | `25,000 CR` | `10,000 CR` | `8` | `80%` | `5x` | **MA5** moving average |
| Lv.3 | Capital Tycoon | `100,000 CR` | `30,000 CR` | `12` | `70%` | `5x` | **MA5 + MA10** dual moving averages |
| Lv.4 | Oracle of Omaha | `500,000 CR` | `100,000 CR` | Unlimited | `50%` | `5x` | Server-wide VIP join announcement |

#### 6.3 Weekly Earnings Gap, Dividends, Breakers, ST Restructuring & Redstone Sensor Math

- **Weekly Earnings Gap** (every 7 MC days):

$$
\text{Gap} = \mathrm{clamp}\!\left(0.08 \times \frac{E_{\text{actual}} - E_{\text{expected}}}{\max(50,\ |E_{\text{expected}}| + 50)},\ -0.12,\ +0.12\right)
$$

- **Weekly Cash Dividends**: **1.5%** on stocks, **1.7%** on MC-600 ETF; Board Special Dividend adds **2.5%**.
- **Circuit Breaker**: `≥ 3` stocks `≤ -10%` or ETF `≤ -7.5%` → halts trading for `3` cycles.
- **ST & Bankruptcy Restructuring**: `10` cycles `< 10 CR` tags `*ST` (`±6%` limit); `10` cycles `< 6 CR` while `*ST` triggers restructuring — properly settles **all LONG and profitable SHORT contracts** + options before relisting at `100 CR`.
- **LED Comparator Analog Output**: $\text{Analog} = \mathrm{clamp}\big(\mathrm{round}(\frac{P - 0.5 P_{\text{base}}}{1.5 P_{\text{base}}} \times 15),\ 0,\ 15\big)$
- **Stock Redstone Sensor 4-Mode Power Table**:

| Mode | Redstone Power (`0–15`) | Automation Ideas |
| :--- | :--- | :--- |
| `ABOVE` | `15` when `price >= threshold`, else `0` | Auto-ring bells, launch fireworks, open vault doors |
| `BELOW` | `15` when `price <= threshold`, else `0` | Trigger warning lamps & alarms on market dips |
| `CHANGE_ANALOG` | Linear `0..15` across `[-12%, +12%]` (`0% → 8`) | Live analog bar meter or pitch-shifted note blocks |
| `MARKET_STATUS` | Open `0` / Night Closed `5` / Winter `10` / Breaker `15` | Auto-lock trading floor doors at night or flash red alerts on breaker |

---

### 7. Languages, Commands, Test Campus Map & Building from Source

- **4 Built-in Localized Languages (843 keys, 100% parity)**: `en_us` (English), `zh_cn` (Simplified Chinese), `zh_tw` (Traditional Chinese - Taiwan), and `zh_hk` (Traditional Chinese - Hong Kong / Authentic Cantonese), plus **22 Advancements**.
- **Player Commands**: `/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock pos` · `/stock board` · `/stock relics` · `/stock daily` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **Admin Commands**: `/stock admin open|close` · `/stock admin board <CODE>` · `/stock admin setdirector <player> <CODE>` · `/stock admin step <N>` · `/stock admin setprice|sentiment|limit|news|st|breaker|earnings|macro|vendrefresh|deliver|blackmarket|fx|debt|give|rank|reset`
- **Official Showcase World**: Download `MC_Stock_Market_TestCampus_v2.0.0.zip` — a neat, orderly 7-zone test campus (`doDaylightCycle = true`) demonstrating every single v1.0–v2.0.0 feature including live Redstone Sensor circuits, Board/Options desk, 1×2 Vending, Black Market, IGS Security arena, and the Experimental Showcase pedestals.
- **Installation & Source Build**: Install **Minecraft `1.21.1`** + **NeoForge `21.1+`** (Java 21), drop `mc_stock_market-2.0.0.jar` into `mods/`. Build and run all 42 unit tests from source:
  ```bash
  ./gradlew clean test build
  ```

---

## 粵語 (繁體中文-香港)

**MC Stock Market**（作者：**Leif Wong**）係專為 **Minecraft `1.21.1`（NeoForge）** 打造嘅完整動態金融生態模組。佢喺原版生存世界起咗成個用 **CR（信用點）** 運作嘅真實金融體系：同 MC 主世界日夜同步嘅日 K 線證券交易所（日頭開市、夜晚收市、瞓覺過夜即刻響早市開市鐘兼出裂口）、6 大行業上市企業同 MC-600 指數基金、兩級大股東同董事會投票、短期二元期權、股市紅石感應器、央行外匯 AMM 流動性池、商業銀行借貸同收數安保、全生存物品註冊表動態售賣機同手提網購速遞、半夜黑市暗盤、遺跡蠟封股權證、2D `6×4` 牆身 OLED 大芒、獨立證券經紀同 22 項金融成就——你平時掘礦、起屋、種田、釀藥、附魔、打怪、網購定買黑市貨都會按機率郁動個市，持股特權同宏觀週期亦會實打實反哺原版生存！

### 目錄導航（粵語）
- [一、物品、方塊、金融聖物、遺跡寶藏同 NPC（粵語）](#一物品方塊金融聖物遺跡寶藏同-npc粵語)
- [二、六大金融大廳、董事會投票、短期期權同全註冊表商場（粵語）](#二六大金融大廳董事會投票短期期權同全註冊表商場粵語)
- [三、六大上市企業、ETF 同兩級大股東生存反哺（粵語）](#三六大上市企業etf-同兩級大股東生存反哺粵語)
- [四、現實日 K 線、夜晚收市、定價引擎同核心數學公式（粵語）](#四現實日-k-線夜晚收市定價引擎同核心數學公式粵語)
- [五、邊啲遊戲行為會影響股市？（粵語完整明細）](#五邊啲遊戲行為會影響股市粵語完整明細)
- [六、央行外匯（AMM）、孖展斬倉、段位、借貸、財報、熔斷同紅石感應公式（粵語）](#六央行外匯amm孖展斬倉段位借貸財報熔斷同紅石感應公式粵語)
- [七、多語言支援、指令大全、體驗地圖同安裝編譯（粵語）](#七多語言支援指令大全體驗地圖同安裝編譯粵語)

---

### 一、物品、方塊、金融聖物、遺跡寶藏同 NPC（粵語）

本模組內置幾十張原創 16×16 MC 像素貼圖，全部介面用 **100% 清晰零模糊原生 MC 像素面板風格**，核心物品同方塊全部可以喺生存模式合成、買賣或者去遺跡執到：

| 物品 / 方塊 | 拎法 / 合成配方 | 核心用途同互動玩法 |
| :--- | :--- | :--- |
| **手提炒股機** (`stock_phone`) | 鐵錠 ×5 + 玻璃片 ×1 + 紅石 ×1 + 綠寶石 ×1 | 隨時隨地右鍵開金融大廳；**欠債逾期強制抄家清袋時永久豁免唔會被沒收**。 |
| **交易所終端機** (`stock_terminal`) | 鐵方塊 ×6 + 玻璃 ×1 + 手提炒股機 ×1 + 紅石方塊 ×1 | 擺喺屋企右鍵開交易所；亦係 **證券經紀村民嘅工作台**。 |
| **牆身大市 LED 芒** (`stock_led_board`) | 鐵錠 ×5 + 螢石粉 ×1 + 紅石 ×2 + 紅石比較器 ×1（出 `2` 塊） | 支援最大 **`6×4`** 無縫 OLED 拼牆（視距 `96` 格），即時顯示 `● 開市 / 🌙 收市 / 熔斷` 同交易日；**普通右鍵**開獨立零模糊設定頁，任轉 3 種模式（大市總覽 / 單股大 K 線 / 央行外匯牆）、監控股票同紅石警報；黐住擺自動拼大兼繼承設定。 |
| **股市紅石感應器** (`stock_redstone_sensor`) | 偵測器 ×1 + 紅石比較器 ×1 + 紅石 ×4 + 鐵錠 ×2 + 綠寶石 ×1 | **v2.0.0 新增**：右鍵開零模糊設定頁，支援 4 種紅石訊號模式（`股價 >= 門檻` 滿格 15 / `股價 <= 門檻` 滿格 15 / `今日升跌幅 0–15 模擬訊號` / `市場狀態 0開·5休·10寒冬·15熔斷`），每 40 tick 零窒機推紅石燈、音符盒同活塞！ |
| **立式 CR 自助售賣機** (`cr_vending_machine`) | 鐵方塊 ×2 + 玻璃 ×2 + 綠寶石 ×2 + 儲物箱 ×1 + 紅石 ×2（亦會自然生成喺村莊/遺跡） | **`1×2` 格高**立式機身；每日由全原版生存註冊表隨機輪換 **36 格貨架 + 20 格回收**，價錢跟對應股票同宏觀週期浮動；多人模式仲有**玩家自由市場**（完整保留附魔/NBT）。 |
| **手提網購終端** (`online_shop_terminal`) | 鐵錠 ×4 + 終界珍珠 ×1 + 玻璃片 ×1 + 綠寶石 ×2 + 紙 ×1 | 隨時上網落單買售賣機貨（運費 `5%`，`3~25 CR`），**同一日落幾張單自動合併做 1 個單格速遞包裹兼退返 50% 多餘運費**，右鍵拆包裹仲有開箱動畫；**欠債抄家永久豁免**；落單同退單都會按機率影響 **EEX 終界速運**股價。 |
| **《華爾街財經快報》** (`daily_newspaper`) | 紙 ×3 + 墨囊 ×1 + 綠寶石 ×1（或者喺終端頂部/背包一撳即睇） | 清晰零模糊報紙介面，睇晒今日宏觀週期、升跌幅榜、售賣機抵買推介、首富榜同頭條新聞。 |
| **實體股權證** (`stock_certificate`) | 空白證喺遺跡寶箱搵到，或者喺交易所【實業與特權】簽發 | **空白股權證**：右鍵開簽發頁，潛行+右鍵自動將持股最多嘅股票印 1 股出來。<br>**已簽發股權證**（附魔發光）：可以擺展示框或者當面過戶，死咗會跌，右鍵即刻入返倉。 |
| **金融聖物 & 專屬聖物欄** | 遺跡寶箱 / 黑市罕有執到，擺入終端頂部或者按 `E` 開背包【金融聖物欄】即自動生效（唔使拎上手！） | **黃金算盤** (`golden_abacus`)：交易/平倉/期權手續費 **-30%**；<br>**內幕懷錶** (`insider_pocket_watch`)：經紀貼士準確率 **`70% → 85%`**；<br>**避險護符** (`hedging_talisman`)：暴利稅/斬倉懲罰減半。 |
| **塵封股權證 & 陳年垃圾債** | 按難度分層刷喺村莊/沉船（T1）→ 地獄堡壘/堡壘遺跡（T2）→ 終界城/終界船（T3） | 右鍵觸發**精緻火漆蠟封拆封動畫**！隨機開出藍籌股大禮包、高息垃圾債派錢或者廢紙彩蛋。 |
| **《MC 股市遊玩指南》** (`stock_guide_book`) | 首次入服免費送（或者 書 ×1 + 綠寶石 ×1） | 10 章互動多語言手冊，寫晒交易玩法、升跌機率、大股東同紅石攻略。 |
| **證券經紀村民**（獨立櫃檯 NPC） | 喺無業村民隔籬擺「交易所終端機」轉職（非無敵） | 普通右鍵直接開**全新獨立證券經紀櫃檯**（徹底取代原版村民交易）：一撳畀 `30 CR` 或者 `3 綠寶石` 買內幕貼士（`70%` 基礎 / 懷錶 `85%`，有精準落地倒數）、CR 直購金融裝備、請 **IGS 鐵魔像私人保鑣**（識主動打收數佬同怪物）。 |
| **半夜黑市商人**（限時暗盤 NPC） | 夜晚隨機現身（或者 `/stock admin blackmarket`） | 賣 5 樣暗盤秘寶：**洩漏業績草稿**（每日冷卻）、**公關豁免函**、**速遞空投通行證**、**淡倉狙擊密令**（沽空免息免手續費 + 斬倉線更鬆）、塵封股權證；**每次喺黑市買嘢都會按機率震動對應板塊！** |
| **試運行展示模組（#6）** | `wall_street_bull_statue` / `profit_curve_frame`（獨立封裝，可以喺設定檔 `enableExperimentalShowcase` 一鍵開關） | **華爾街金牛雕像**：`Shift+右鍵` 切換黃金金牛 / 黑曜石大熊形態，右鍵播報宏觀同領升領跌快訊；<br>**身家收益曲線畫框**：牆身即時畫出放置者嘅身家走勢線，右鍵切換私隱模式收埋銀碼。 |

---

### 二、六大金融大廳、董事會投票、短期期權同全註冊表商場（粵語）

視窗頂部有 **6 個原生 MC 創造欄風格頁籤**一撳直達（按 `E` 或 `ESC` 隨時閂），每次落單都會喺頂部彈出醒目綠/紅即時提示橫幅：

1. **證券交易所**（5 個清爽分頁）
   - **【交易】**：即時睇 40 支日 K 線陰陽燭（Lv.2+ 解鎖 MA5，Lv.3+ 解鎖 MA10）、頂部即時顯示 `● 開市 / 🌙 收市` 倒數同交易日；極簡落單欄 `股數輸入框 + MAX`，任揀 **做多（揸貨）/ 做空（沽空）** 同 **現貨 1x / 2x / 3x / 5x**（全面 **T+0**，Lv.0 新手一開波就可以沽空）。
   - **【掛單】**：設好 **止賺（TP）** 同 **止蝕（SL）** 限價盤，離線照常觸發，下次入服自動報捷。
   - **【實業與特權】**：做每日企業實物供貨單、睇兩級大股東同大牛市狀態、印實體股權證或者快手請 IGS 保鑣。
   - **【紀錄】**：記低最近 20 筆買賣、沽空、期權、外匯、派息、售賣機同供貨流水。
   - **【期權】（v2.0.0 新增）**：買 **短期二元睇升（CALL）/ 睇跌（PUT）期權**，揀 **今日收市 / 3 日收市** 同 3 檔目標幅（`±3%` 賠率 `2.0×/1.8×` · `±6%` 賠率 `3.3×/2.8×` · `±10%` 賠率 `5.2×/4.2×`），期權金 `20~2000 CR`，**最多輸晒期權金，唔會爆倉、唔會欠債**（收市前 50 秒停買即日單防偷雞）。
2. **央行外匯大廳**
   - **【實物兌換（24h 照開）】**：原版 **綠寶石 (`EMR/CR`)、鑽石 (`DIA/CR`)、獄髓錠 (`NET/CR`)** 同 CR 雙向任換，用 AMM 指數定價加逐粒階梯滑價，夜晚收市照常換得。
   - **【外匯合約（跟股市開收市）】**：用 CR 開匯率 **做多 / 沽空** 孖展合約（最高 `5x`）。
3. **商業銀行借貸大廳**
   - 睇晒段位額度、欠款本金同跟宏觀週期浮動嘅利率、違約規則同一撳借還；逾期會嚴格按次序追數（先追回未派到嘅網購同孖展/外匯倉，再扣現金、強制斬倉賣股，最後按回收保底價清袋抵債；`stock_phone` 同 `online_shop_terminal` 永久豁免）兼召喚鐵魔像收數佬。
4. **我的持倉大廳 & 股東董事會（v2.0.0 新增）**
   - 分頁睇晒全部 **現貨 / 股票孖展 / 外匯合約 / 短期期權**，支援分類篩選、單張平倉同一鍵全平。
   - 頂部有 **【董事會開會】** 掣（或者 `/stock board`）：每 2 個交易日收市自動開會，二級董事可以就 4 大公司大計投票（**派 2.5% 特別現金息 vs 豪砸研發**、**回購托價 vs 批股擴產**、**穩陣防禦對沖 vs 豪賭併購**、**ST 重組保殼 vs 槓桿絕地反擊**）；單人投票即刻拍板生效，多人按持股權重計票。
5. **金融聖物欄** · **《華爾街財經快報》**：一撳開關聖物裝備格同零模糊每日快報。
6. **全生存註冊表動態售賣機 & 速遞網購**：自動掃描 `BuiltInRegistries.ITEM` 全部安全原版生存物品（嚴格剔除指令方塊/基岩/屏障/生怪蛋等）+ 8 件安全收藏稀品，每日輪換 **36 格在售 + 20 格回收**；未到貨前隨時退單（扣 `20%` 運費手續費，最少 `1 CR`，防白嫖刷市）。

---

### 三、六大上市企業、ETF 同兩級大股東生存反哺（粵語）

**兩級嚴格 `AND` 門檻**（無逾期欠債前提下**一定要同時夠股數同市值**，杜絕買平價仙股偷雞；數值可以喺 `mc_stock_market-server.toml` 自訂）：
- **一級大股東（Major Shareholder）**：`已解鎖持股 ≥ 100 股` **加埋** `持倉市值 ≥ 15,000 CR` → 解鎖常規生存 Buff、每週實物派息同 IGS 保鑣 25% 折扣。
- **二級董事會成員（Board Director）**：`已解鎖持股 ≥ 300 股` **加埋** `持倉市值 ≥ 50,000 CR` → 解鎖 **董事會投票權**、特別現金股息，仲有大牛市二階終極強化 Buff！

| 代碼 | 公司名稱 | 核心板塊 | 企業供貨單（100% 利好 `+45`，每日限 2 單） | 一級大股東常規特權（≥100股 & ≥15,000 CR） | 大牛市二階終極強化（股價 `≥ 140 CR` / ETF `≥ 135 CR`，董事生效） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩礦業 | 採礦冶金 | 32 鐵錠 → `+95 CR` | 挖掘加速 I（`Y < 0` 升 II）+ 掘礦 `30%` 額外 `+4` 經驗 | 挖掘加速 II + 掘礦額外跌礦石（大股東 `50%` / 全服 `25%`）+ 燒礦額外經驗 |
| **IGS** | 鐵魔像安保 | 防禦安保 | 32 箭矢 → `+100 CR` | 抗性 I + 18 格鐵魔像護主 + 打怪賞金（上限 `200 CR/日`）+ 殘血 `< 30%` 救命護盾（90s 冷卻） | 週期性傷害吸收 I + 打怪賞金升到 `+5 CR`（受每日上限保護） |
| **BKC** | 方塊建工 | 基建建材 | 64 石磚 → `+80 CR` | 原生 1.21.1 建造手長 **`+1.5` 格** + 建造挖掘加速 I + `14%` 安全建材白名單回贈 | 手長 **`+2.5` 格** + **`25%`** 白名單建材回贈 + 全服每放 32 格有效建材派 `+8 CR` 補貼（上限 `120 CR/日`） |
| **EEX** | 終界速運 | 維度物流 | 8 終界珍珠 → `+120 CR` | 迅捷 I + 珍珠免跌傷 + 珍珠/煙花慳料 | 迅捷 II + 跳躍提升 II + **`35%`** 唔扣終界珍珠同鞘翅煙花 |
| **VAG** | 村民農食 | 農業食品 | 32 小麥 → `+85 CR` | 肚餓消耗 `-35%` + 成熟作物**必定雙倍收成** | 自動慢慢回飽食度 + 動物繁殖 **`40%`** 生孖胎 |
| **RST** | 紅石科技 | 電路附魔 | 16 紅石方塊 → `+110 CR` | 附魔台慳等級 + 經驗加乘 | 附魔消耗 **`-40%`** + 經驗獲取 **`+65%`** |
| **ETF** | MC-600 指數基金 | 大市指數 | —（等權追蹤 6 股均價） | 村莊英雄 I + 幸運 I | 全服**黃金時代**：人人享村莊英雄 I + 幸運 I，掘礦/釣魚/打怪額外 `+1 CR` |

---

### 四、現實日 K 線、夜晚收市、定價引擎同核心數學公式（粵語）

股市由 **雙引擎模型**（系統自主行市 + 玩家/世界/黑市事件衝擊）驅動，同 Minecraft 主世界時間完全同步：

| 節拍類型 | 預設機制 | 設定鍵（`mc_stock_market-server.toml`） | 核心作用 |
| :--- | :---: | :--- | :--- |
| **盤中即時微波動** | **每 2 秒**（`40 ticks`，淨係開市時段） | `live_refresh_ticks` | 順滑跳動即時價、高低位，動態畫出今日日 K 線 |
| **日 K 線開市同收市** | **1 交易日 = 1 個 MC 主世界日**（`06:00` 開 → `19:00` 收） | `enable_night_market_close` | 早市響鐘釋放隔夜情緒裂口（`±6%`）；收市響鐘鎖定日 K 線、結算到期期權同董事會提案、進入夜晚休市（瞓覺過夜即刻響鐘開市！） |
| **四大宏觀經濟週期** | 每 **3~5 個交易日** 輪換 | 內置 | `繁榮期 Boom` / `復甦期 Recovery` / `滯脹期 Stagflation` / `寒冬期 Winter`，動態調整大市漂移、借貸利率同售賣機物價 |

#### 4.1 盤中 2 秒即時微波動公式（`stepIntradayTick`）

$$
\Delta r_{\text{micro}} = \mathrm{clamp}\Big(r_{\text{noise}}^{\mu} + r_{\text{regime}}^{\mu} + r_{\text{rot}}^{\mu} + r_{\text{sent}}^{\mu},\ -0.012,\ +0.012\Big)
$$

$$
P_{t+1} = \max\big(5.0,\ P_t \cdot (1 + \Delta r_{\text{micro}})\big), \qquad S_{t+1} = 0.96 \cdot S_t
$$

- **微隨機波動**： $r_{\text{noise}}^{\mu} = \mathrm{clamp}(\mathcal{N}(0,1) \cdot 0.0022 \cdot \sigma_{\text{regime}},\ -0.007,\ +0.007)$
- **微趨勢漂移**： $r_{\text{regime}}^{\mu} = 0.08 \cdot \mu_{\text{regime}}$
- **微板塊輪動**：熱門股 `★` 取 `+0.0014`，冷門股取 `-0.0012`，其餘取 `0`
- **微情緒釋放**： $r_{\text{sent}}^{\mu} = 0.010 \cdot \tanh(S_t / 60)$

#### 4.2 交易日開/收市結算公式（`openTradingDay` / `closeTradingDay`）

- **早市隔夜裂口**：夜晚儲落嘅隔夜情緒 $S_{\text{night}}$ 喺第二朝 `06:00`（或者瞓醒天光）按 $\Delta_{\text{gap}} = \mathrm{clamp}(0.06 \cdot \tanh(S_{\text{night}} / 55),\ -0.06,\ +0.06)$ 一次過開出裂口價，開啟新一支日 K 線。
- **日線收市結算**：

$$
\Delta R_{\text{raw}} = r_{\text{noise}} + r_{\text{regime}} + r_{\text{rot}} + r_{\text{sent}} + r_{\text{rev}} + r_{\text{inst}} + r_{\text{macro}}
$$

$$
\Delta R = \mathrm{clamp}\big(\Delta R_{\text{raw}},\ -L,\ +L\big), \qquad P_{\text{close}} = \max\big(5.0,\ P_{\text{open}} \cdot (1 + \Delta R)\big)
$$

| 分量 | 精確公式 | 說明同參數 |
| :--- | :--- | :--- |
| **隨機波動** (`r_noise`) | $\mathrm{clamp}(\mathcal{N}(0,1)\cdot 0.015 \cdot \sigma_{\text{regime}},\ -0.045,\ +0.045)$ | 董事會【防禦儲備】生效期間波幅額外 `-35%` |
| **趨勢漂移** (`r_regime`) | $0.75 \times \mu_{\text{regime}}$ | 5 大自主市場狀態獨立演化 |
| **板塊輪動** (`r_rot`) | 熱門股 `+0.008` / 冷門股 `-0.007` / 其餘 `0` | 大戶定期輪炒領升同領跌板塊 |
| **情緒衝擊** (`r_sent`) | $0.085 \times \tanh(S / 55)$ | 董事會【回購托價】生效期間跌勢衝擊減免 `30%` |
| **均值回歸** (`r_rev`) | $0.010 \times \ln\big(P_{\text{base}}^{\text{eff}} / \max(5.0,\ P_{\text{open}})\big)$ | 基準價預設 `100 CR`，受董事會批股擴產長遠估值影響 |
| **大戶食糊/撈底** (`r_inst`) | `P > 180` 時取 $-\min(0.028, \frac{P-180}{1600})$；`P < 40` 且非 ST 時取 $+\min(0.025, \frac{40-P}{950})$ | 高位大戶派貨食糊、低位資金撈底承接 |
| **升跌停同慣性** | 正常股 `±12%`，`*ST` 股 `±6%` | 收市後情緒留返 **55%** 慣性： $S_{\text{next}} = 0.55 \cdot S$ |
| **MC-600 ETF** | $P_{\text{ETF}} = \frac{1}{6}\sum_{i=1}^{6} P_i$ | 精確等權追蹤 6 大個股即時均價 |

#### 4.3 五大自主趨勢狀態（`MarketRegime`）機率表

| 趨勢狀態 | 抽中機率 | 基礎漂移 (`μ`) | 波幅乘數 (`σ`) | 行情特徵 |
| :--- | :---: | :---: | :---: | :--- |
| `SIDEWAYS`（橫行上落） | **25%** | `0.000` | `1.00×` | 溫和區間上落 |
| `SLOW_BULL`（慢牛向上） | **25%** | `+0.012` | `1.15×` | 穩步震盪向上 |
| `SLOW_BEAR`（陰跌回吐） | **20%** | `-0.012` | `1.15×` | 慢慢陰跌尋底 |
| `CRAZY_BULL`（狂牛急升） | **15%** | `+0.028` | `1.45×` | 放量急扯主升浪 |
| `CRASH_PANIC`（恐慌散水） | **15%** | `-0.026` | `1.50×` | 高波幅急插洗倉 |

#### 4.4 防洗版機制、人數自適應同溫和暴利調節稅

1. **多層防出千過濾**：絲綢之觸（Silk Touch）掘礦唔觸發；分維度 LRU 快取（每維度 512 格）防自擺自拆；泥土/鵝卵石/木石平價工具合成唔觸發；鐵砧淨係計真實修裝/附魔合併，齋改名唔觸發。
2. **60 秒滾動邊際遞減**：同一個玩家對同一隻股喺任何 **60 秒（`1200 ticks`）** 內累積情緒絕對值：`0~50` 生效 **100%**，`50~100` 衰減到 **30%**，超過 `100` 為 **0%**。
3. **人數自適應上限（`AdaptiveMode`）**：

| 伺服器模式 | 線上人數判定 | 單人單週期情緒上限 | 環境/Boss 事件倍率 (`env`) | AI 宏觀新聞間隔 |
| :--- | :---: | :---: | :---: | :---: |
| `SOLO`（單人） | `≤ 1` 人 | `±65.0` | `2.5×` | 每 `6` 週期 |
| `SMALL`（小服） | `2 ~ 5` 人 | `±45.0` | `1.6×` | 每 `8` 週期 |
| `MULTI`（多人） | `≥ 6` 人 | `±30.0` | `1.1×` | 每 `12` 週期 |

4. **溫和內幕暴利調節稅**：單筆賺 `≤ 400 CR` **100% 免罰**；淨係當單筆賣出賺超過 `400 CR`、近 `6` 週期買入、而且自己推咗 `≥ 25` 情緒兼佔全服 `≥ 80%` 先抽 **25%** 調節稅（裝咗【避險護符】減半）。

---

### 五、邊啲遊戲行為會影響股市？（粵語完整明細）

日常生存、買賣同黑市行為都係按稀有度分級**機率觸發**（夜晚收市期間做嘅行為會儲落隔夜情緒池，第二朝開市一次過跳空釋放！），預估升跌幅估算公式：

$$
\text{estPct} = 11\% \times \tanh\left(\frac{S_{\text{applied}}}{55}\right)
$$

| 觸發級別 | 觸發機率 | 具體遊戲行為 | 影響股票 | 原始情緒 `ΔS` | 升跌邏輯 |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **高頻日常** | **28%** | 掘煤/銅/青金石礦 · 鐵/金/地獄金礦 · 地獄石英礦 | `DSM` | `-2.5` / `-5.5` / `-4.0` | 礦石供應多咗壓低礦價 |
| **高頻日常** | **28%** | 掘紅石礦 · 拆紅石零件方塊 | `RST` | `-6.0` / `-6.0` | 紅石貨多或者拆電路 |
| **高頻日常** | **28%** | 收割成熟農作物 · 食普通食物 · 骨粉催熟（22%） | `VAG` | `-3.5` / `+6.0` / `+2.5` | 糧食供應同餐飲/化肥需求 |
| **高頻日常** | **28%** | 放有效建築方塊 · 拆石磚/磚/玻璃 · 斬自然原木（25%） | `BKC` | `+2.5` / `-2.0` / `-3.0` | 開工起樓、清拆同木材供應 |
| **高頻日常** | **28%** | 殺普通怪物 · 舉盾格擋攻擊（25%） | `IGS` | `-4.0` / `+3.5` | 治安好轉 vs 遇襲防禦需求 |
| **高頻日常** | **30%** | 鋪鐵軌/動力鐵軌 · 掟風彈/終界珍珠/鞘翅煙花（35%~50%） | `EEX` | `+4.5` / `+2.0~+5.5` | 鐵路基建同速運耗材需求 |
| **商貿聯動** | **35%~65%** | 村民交易（35%）· 售賣機買賣（45%）· 網購落單/退單（65%/55%） | `VAG`/`BKC`/`EEX`/對應股 | `±3.0 ~ ±11.0` | 商業消費、速遞旺季爆單或退貨波動（雙向機率） |
| **中頻進階** | **50%** | 掘綠寶石礦 · 熔爐燒金屬錠 · 鐵砧真實修裝/合併 | `DSM` | `-8.0` / `+2.5×量` / `+15.0` | 稀礦供應同金屬消耗 |
| **中頻進階** | **50%** | 放/合成紅石元件、1.21 合成器 (`crafter`)、銅燈 (`copper_bulb`) | `RST` | `+8.0` / `+12.0` | 自動化裝機同科技硬件訂單 |
| **中頻進階** | **50%** | 合成鐵/鑽/獄髓裝或者 1.21 重錘 (`mace`) | `DSM` + `IGS` | `+10/+22/+50`（`IGS` 為 `0.45×`） | 金屬消耗同軍備採購雙重利好 |
| **中頻進階** | **50%** | 釀藥水 / 飲藥水 · 釣魚 · 食高級食物 · 劏牲畜 | `RST` / `VAG` | `+7.0/+4.0` · `+12/+14/-6.5` | 製藥研發同高級餐飲/肉類供應 |
| **中頻進階** | **50%** | 殺終界使者/界伏蚌 · 殺 1.21 旋風使者 (`breeze`)/沼骸 (`bogged`) | `EEX` / `IGS` | `-7.5` / `+9.0` | 物流耗材供應 vs 試煉高危安保 |
| **黑市暗盤** | **55%~70%** | 買黑市 5 樣暗盤貨（業績草稿/豁免函/空投證/狙擊令/塵封證） | 對應板塊 / `EEX` / 全市場 | 雙向 `±8.0 ~ ±22.0` | 半夜地下大單搞到相關板塊大上大落 |
| **稀有高值** | **58%** | 掘鑽石礦 / 遠古遺骸 · 放界伏盒 · 附魔台 · 動物繁殖 · 跨維度傳送 | 對應板塊 | `-20/-40` · `+20` · `+18/+38` · `+16` · `+30` | 頂級礦產供應同高端物流/研發爆發 |
| **稀有高值** | **58%** | 苦力怕爆炸 · TNT 爆破 · 觸發不死圖騰（60%） | `IGS` / `BKC` | `+25/+12` · `+38` · `+18.0` | 災害賠付、災後重建同死裡逃生 |
| **全服大事** | **78%** | 放烽火台 / 海靈核心 · 瞓覺跳夜 · 玩家陣亡 · 殺終界龍 / 凋零怪 / 伏守者 | `DSM`/`IGS`/`EEX` | `±28 ~ ±130×env` | 里程碑工程、市場恐慌同世界級 Boss 戰 |
| **商業合約** | **100%** | **企業實物供貨單**（每隻股每人每日限 2 單） | 對應個股 | **`+45.0`**（必觸發） | 交貨即袋 `80~120 CR` 兼暴力推升股價同業績分 |

> **自然世界同外匯聯動**：入夜 `VAG +15×env` · 落雨 `VAG +6.0` · 滿月 `IGS +20×env` · 新月 `IGS -15×env` · 村莊突襲 `IGS +45×env` · 雷暴 `RST -10×env` · 央行存鑽石每粒推 `DSM -2.0`，存綠寶石每粒推 `VAG +0.2`。

---

### 六、央行外匯（AMM）、孖展斬倉、段位、借貸、財報、熔斷同紅石感應公式（粵語）

#### 6.1 央行外匯 AMM 指數定價同階梯滑價

外匯池計住失衡度 `I`（存入令 `I` 升、匯率跌；取出令 `I` 跌、匯率升）：

$$
\text{Spot}(I) = \mathrm{clamp}\!\left(R_{\text{base}} \cdot \exp\!\left(-k \cdot \frac{I}{\text{Scale}}\right),\ R_{\min},\ R_{\max}\right)
$$

- **逐粒中點階梯滑價**：每粒按中點 `I ± 0.5` 計價，完全無套利漏洞；超過每日軟上限後衝擊加倍（`2k`）再加收 **5%** 超限稅。

| 貨幣對 | 實物錨定 | 基準價 | 區間 `[Min, Max]` | 衝擊係數 `k` | 池深度 `Scale` | 存入/取出費率 | 預設每日軟上限 |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`EMR/CR`** | 綠寶石 | `10 CR` | `[4, 22]` | `0.32` | `256` | `1.2%` / `1.5%` | `128` |
| **`DIA/CR`** | 鑽石 | `100 CR` | `[50, 240]` | `0.28` | `64` | `1.0%` / `1.2%` | `32` |
| **`NET/CR`** | 獄髓錠 | `800 CR` | `[450, 1650]` | `0.25` | `16` | `1.0%` / `1.5%` | `8` |

#### 6.2 稅費、孖展 85% 強制斬倉、段位成長同商業借貸

- **交易稅費**：現貨買入 `0.3%`，賣出 `0.8% × 段位折扣`（FIFO）；外匯孖展開/平倉費 `0.2%`；裝咗【黃金算盤】全部手續費（包括一鍵全平同期權）**-30%**。
- **保證金同 85% 線上斬倉**： $\text{Margin} = (P_{\text{entry}} \cdot Q) / \text{Leverage}$ ；浮蝕去到保證金 **85%** 淨係會斬線上玩家（離線嚴格保護），穿倉負數自動轉做強制債務。
- **商業借貸同防藏產抄家**：預設 7 個 MC 日還款期，正常日息 `2%` / 逾期日息 `5%`（跟宏觀週期浮動）；逾期按次序執行 **① 追繳待派送網購同孖展/外匯倉 → ② 扣 CR 現金 → ③ 強制斬倉賣股 → ④ 保底回收價清袋抵債（手提炒股機同網購終端永久豁免）** 兼召喚鐵魔像收數佬。

| 段位 | 稱號 | 累積已實現淨盈利 | 銀行信貸額度 | 最大掛單數 | 賣出印花稅 | 最大槓桿 | 專屬解鎖 |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| Lv.0 | 股市新手 | `0 CR` | `1,000 CR` | `3` | `100%` | `2x`（支援沽空） | 基礎 K 線、期權同全大廳 |
| Lv.1 | 短線游資 | `5,000 CR` | `3,000 CR` | `5` | `90%` | `3x` | 進階孖展同更多掛單 |
| Lv.2 | 華爾街之狼 | `25,000 CR` | `10,000 CR` | `8` | `80%` | `5x` | 解鎖 K 線 **MA5** 均線 |
| Lv.3 | 資本巨鱷 | `100,000 CR` | `30,000 CR` | `12` | `70%` | `5x` | 解鎖 **MA5 + MA10** 雙均線 |
| Lv.4 | 股神巴菲特 | `500,000 CR` | `100,000 CR` | 無上限 | `50%` | `5x` | 全服上線尊貴播報 |

#### 6.3 財報季跳空、派息、熔斷、ST 破產同紅石感應器公式

- **每週業績跳空**（每 7 個 MC 日）：

$$
\text{Gap} = \mathrm{clamp}\!\left(0.08 \times \frac{E_{\text{actual}} - E_{\text{expected}}}{\max(50,\ |E_{\text{expected}}| + 50)},\ -0.12,\ +0.12\right)
$$

- **每週現金派息**：個股 **1.5%**，MC-600 ETF **1.7%**；董事會通過派特別息時額外派多 **2.5%** 袋袋平安。
- **全市場熔斷**：單週期 `≥ 3` 隻個股跌 `≤ -10%` 或者 ETF 跌 `≤ -7.5%` → 停牌 `3` 週期。
- **ST 同破產重組**：連續 `10` 週期 `< 10 CR` 戴帽 `*ST`（升跌停 `±6%`）；`*ST` 連續 `10` 週期 `< 6 CR` 破產重組——按現價結算**全部揸倉同贏錢淡倉**並清退到期期權，之後以 `100 CR` 重新上市。
- **LED 大芒紅石比較器輸出**： $\text{Analog} = \mathrm{clamp}\big(\mathrm{round}(\frac{P - 0.5 P_{\text{base}}}{1.5 P_{\text{base}}} \times 15),\ 0,\ 15\big)$
- **股市紅石感應器 4 模式輸出**：

| 模式 | 紅石強度（`0–15`） | 典型自動化玩法 |
| :--- | :--- | :--- |
| `ABOVE`（高過門檻） | `price >= threshold` 出 `15`，否則 `0` | 股價到價自動響鐘、放煙花、開金庫門 |
| `BELOW`（低過門檻） | `price <= threshold` 出 `15`，否則 `0` | 跌穿警界線即着紅石燈響警報 |
| `CHANGE_ANALOG`（升跌模擬） | `[-12%, +12%]` 線性映射去 `0..15`（`0% → 8`） | 推紅石燈條/音符盒即時睇今日升跌力度 |
| `MARKET_STATUS`（市場狀態） | 正常開市 `0` / 夜晚收市 `5` / 寒冬 `10` / 熔斷 `15` | 收市自動鎖交易所鐵門、熔斷全屋着紅燈 |

---

### 七、多語言支援、指令大全、體驗地圖同安裝編譯（粵語）

- **四套原生本地化語言（共 843 條 100% 對齊）**：`zh_cn`（简体中文）· `zh_tw`（繁體中文-台灣）· `zh_hk`（繁體中文-香港 / 地道粵語，喺遊戲語言揀「繁體中文 (香港特別行政區)」即刻玩到！）· `en_us`（English），內置 **22 項原版進度成就**。
- **玩家指令**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock pos` · `/stock board` · `/stock relics` · `/stock daily` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **管理員指令**：`/stock admin open|close` · `/stock admin board <代碼>` · `/stock admin setdirector <玩家> <代碼>` · `/stock admin step <N>` · `/stock admin setprice|sentiment|limit|news|st|breaker|earnings|macro|vendrefresh|deliver|blackmarket|fx|debt|give|rank|reset`
- **官方全功能體驗地圖**：配套極簡整齊 7 分區實機存檔 `MC_Stock_Market_TestCampus_v2.0.0.zip`（自然日夜循環、齊晒紅石感應器電路、董事會/期權、1×2 售賣機、黑市、收數保鑣對戰區同試運行金牛雕像）。
- **安裝同原始碼編譯**：裝好 **Minecraft `1.21.1`** + **NeoForge `21.1+`**（Java 21），喺 Releases 下載 `mc_stock_market-2.0.0.jar` 放入 `mods/` 資料夾；運行全部 42 項單元測試同編譯：
  ```bash
  ./gradlew clean test build
  ```

---

## 繁體中文 (台灣)

**MC Stock Market**（作者：**Leif Wong**）是一款為 **Minecraft `1.21.1`（NeoForge）** 打造的完整動態金融生態模組。它在原版生存世界中建構了由 **CR（信用點）** 驅動的真實金融社會：同步 MC 主世界日夜的日 K 線證券交易所（白天開盤、夜間休市、睡覺觸發早盤跳空）、6 大產業上市企業與 MC-600 指數基金、兩級大股東與董事會投票表決、短期二元選擇權、股市紅石感測器、央行外匯 AMM 流動性池、商業銀行借貸與催收安保、全生存物品註冊表動態售貨機與手持網購快遞、午夜黑市暗盤、遺跡蠟封股權證、2D `6×4` 牆面 OLED 大螢幕、獨立證券經紀人與 22 項金融進度——玩家日常的挖礦、建造、農牧、釀造、附魔、打怪、網購與黑市交易都會依機率牽動行情，而持股特權與宏觀週期也會深度反哺原版生存。

### 目錄導覽（繁體中文）
- [一、物品、方塊、金融聖物、遺跡寶藏與 NPC（繁中）](#一物品方塊金融聖物遺跡寶藏與-npc繁中)
- [二、六大金融大廳、董事會表決、短期選擇權與全註冊表商城（繁中）](#二六大金融大廳董事會表決短期選擇權與全註冊表商城繁中)
- [三、六大上市企業、ETF 與兩級大股東生存反哺（繁中）](#三六大上市企業etf-與兩級大股東生存反哺繁中)
- [四、現實日 K 線、夜間休市、定價引擎與核心數學公式（繁中）](#四現實日-k-線夜間休市定價引擎與核心數學公式繁中)
- [五、哪些遊戲行為會影響股市？（繁中完整明細）](#五哪些遊戲行為會影響股市繁中完整明細)
- [六、央行外匯（AMM）、槓桿斷頭、等級、貸款、財報、熔斷與紅石感測公式（繁中）](#六央行外匯amm槓桿斷頭等級貸款財報熔斷與紅石感測公式繁中)
- [七、多語言支援、指令大全、體驗地圖與安裝建置（繁中）](#七多語言支援指令大全體驗地圖與安裝建置繁中)

---

### 一、物品、方塊、金融聖物、遺跡寶藏與 NPC（繁中）

本模組內建數十張原創 16×16 MC 像素美術貼圖，全部介面採用 **100% 清晰零模糊原生 MC 像素面板風格**，核心物品與方塊皆可在生存模式合成、交易或探索遺跡取得：

| 物品 / 方塊 | 取得方式 / 合成配方 | 核心用途與互動方式 |
| :--- | :--- | :--- |
| **可攜式股市終端** (`stock_phone`) | 鐵錠 ×5 + 玻璃片 ×1 + 紅石 ×1 + 綠寶石 ×1 | 隨身右鍵隨時開啟金融大廳；**貸款逾期強制清包抵債時的永久豁免物品**。 |
| **交易所終端機** (`stock_terminal`) | 鐵方塊 ×6 + 玻璃 ×1 + 可攜式股市終端 ×1 + 紅石方塊 ×1 | 放置於基地右鍵開啟交易大廳；同時作為 **證券經紀人村民的工作站方塊**。 |
| **牆面大盤 LED 螢幕** (`stock_led_board`) | 鐵錠 ×5 + 螢石粉 ×1 + 紅石 ×2 + 紅石比較器 ×1（產出 `2` 塊） | 支援橫向 × 縱向最大 **`6×4`** 無縫 OLED 拼幕（視距 `96` 格），即時顯示 `● 開盤 / 🌙 休市 / 熔斷` 狀態與交易日；**普通右鍵**開啟獨立零模糊設定頁，自由切換 3 種模式（全市場總覽 / 單股大 K 線 / 央行外匯牆）、監控標的與紅石告警規則；緊貼放置自動擴幕並繼承設定。 |
| **股市紅石感測器** (`stock_redstone_sensor`) | 偵測器 ×1 + 紅石比較器 ×1 + 紅石 ×4 + 鐵錠 ×2 + 綠寶石 ×1 | **v2.0.0 新增**：右鍵開啟零模糊設定介面，支援 4 種紅石輸出模式（`股價 >= 閾值` 滿格 15 / `股價 <= 閾值` 滿格 15 / `當日漲跌幅 0–15 類比量` / `市場狀態 0開·5休·10寒冬·15熔斷`），每 40 tick 零卡頓驅動紅石燈、音符盒與活塞！ |
| **立式 CR 自助售貨機** (`cr_vending_machine`) | 鐵方塊 ×2 + 玻璃 ×2 + 綠寶石 ×2 + 儲物箱 ×1 + 紅石 ×2（亦自然生成於村莊/遺跡） | **`1×2` 格高**立式機身；每日從全原版生存註冊表自動輪換 **36 格在售 + 20 格回收**，價格隨對應股票與宏觀週期動態浮動；多人模式內建**玩家自由交易市場**（完整保留附魔/NBT）。 |
| **手持網購終端** (`online_shop_terminal`) | 鐵錠 ×4 + 終界珍珠 ×1 + 玻璃片 ×1 + 綠寶石 ×2 + 紙 ×1 | 隨時隨地網購售貨機商品（運費 `5%`，`3~25 CR`），**同日多單自動合併為 1 個單格快遞包裹並退還 50% 多餘運費**，右鍵包裹自帶開箱動畫；**逾期清包豁免**；網購與退單皆會依機率影響 **EEX 終界速運**股價。 |
| **《華爾街財經快報》** (`daily_newspaper`) | 紙 ×3 + 墨囊 ×1 + 綠寶石 ×1（或在終端頂部/物品欄一鍵直達） | 清晰零模糊報紙介面，展示當日宏觀週期、漲跌幅榜、售貨機爆款推薦、首富榜與市場頭條。 |
| **實體股權證** (`stock_certificate`) | 空白證可於遺跡儲物箱發現，或在交易所【實業與特權】簽發 | **空白股權證**：右鍵開啟簽發頁，潛行+右鍵自動簽發持股最多股票的 1 股。<br>**已簽發股權證**（附魔發光）：可展示或面對面交易，死亡掉落，右鍵即刻兌現回證券帳戶。 |
| **金融聖物 & 專屬聖物欄** | 遺跡儲物箱 / 黑市稀有取得，放入終端頂部或 `E` 鍵物品欄【金融聖物欄】即自動生效（無須手持！） | **黃金算盤** (`golden_abacus`)：交易/平倉/選擇權手續費 **-30%**；<br>**內幕懷錶** (`insider_pocket_watch`)：經紀人線報準確率 **`70% → 85%`**；<br>**避險護符** (`hedging_talisman`)：暴利稅/斷頭懲罰減半。 |
| **塵封股權證 & 陳年垃圾債** | 依難度分層刷出於村莊/沉船（T1）→ 地獄堡壘/堡壘遺跡（T2）→ 終界城/終界船（T3） | 右鍵觸發**精緻蠟封開封動畫**！隨機開出藍籌股大禮包、高息垃圾債兌付或廢紙彩蛋。 |
| **《MC 股市遊玩指南》** (`stock_guide_book`) | 首次進入伺服器免費贈送（或 書 ×1 + 綠寶石 ×1） | 10 章節互動式多語言手冊，完整收錄交易規則、漲跌機率、大股東與紅石玩法。 |
| **證券經紀人村民**（獨立櫃檯 NPC） | 於無業村民旁放置「交易所終端機」轉職（非無敵） | 普通右鍵直接開啟**全新獨立證券經紀人櫃檯**（徹底取代原版村民交易）：一鍵花 `30 CR` 或 `3 綠寶石` 買內幕線報（`70%` 基礎 / 懷錶 `85%`，含精準落地倒數）、CR 金融設備直購、僱用 **IGS 鐵魔像私人安保**（可主動迎戰催收員與怪物）。 |
| **午夜黑市商人**（限時暗盤 NPC） | 夜間隨機現身（或 `/stock admin blackmarket`） | 出售 5 種暗盤道具：**洩漏財報草稿**（每日冷卻）、**公關豁免函**、**快遞空投通行證**、**空頭狙擊密令**（做空免息免手續費 + 更寬斷頭緩衝）、塵封股權證；**每次黑市消費均依機率引發對應板塊暗盤異動！** |
| **試運行展示模組（#6）** | `wall_street_bull_statue` / `profit_curve_frame`（獨立封裝，可在設定檔 `enableExperimentalShowcase` 一鍵開關） | **華爾街公牛雕像**：`Shift+右鍵` 切換黃金公牛 / 黑曜石巨熊形態，右鍵播報宏觀與領漲領跌簡報；<br>**資產收益曲線相框**：牆面即時繪製放置者的淨資產走勢曲線，右鍵切換隱私模式隱藏具體數字。 |

---

### 二、六大金融大廳、董事會表決、短期選擇權與全註冊表商城（繁中）

視窗頂部提供 **6 個原生 MC 創造欄風格頁籤**一鍵直達（按 `E` 或 `ESC` 隨時關閉），每次操作均在頂部彈出醒目綠/紅即時回饋橫幅：

1. **證券交易所**（5 個清爽子頁籤）
   - **【交易】**：即時查看 40 根日 K 線蠟燭圖（Lv.2+ 解鎖 MA5，Lv.3+ 解鎖 MA10）、頂部即時顯示 `● 開盤 / 🌙 休市` 倒數與交易日；極簡下單欄 `數量輸入框 + MAX`，自由切換 **做多 / 做空** 與 **現貨 1x / 2x / 3x / 5x**（全面 **T+0**，Lv.0 新手開局即可做空）。
   - **【掛單】**：掛設 **停利（TP）** 與 **停損（SL）** 限價賣單，離線照常觸發並於下次上線播報成交摘要。
   - **【實業與特權】**：提交每日企業實物供貨訂單、查看兩級大股東與牛市狀態、簽發實體股權證或快捷僱用 IGS 安保。
   - **【紀錄】**：追蹤最近 20 筆買賣、做空、選擇權、外匯、配息、售貨與供貨流水。
   - **【選擇權】（v2.0.0 新增）**：買入 **短期二元買權（CALL）/ 賣權（PUT）**，自由選擇 **今日收盤 / 3 日收盤** 與 3 檔目標幅度（`±3%` 賠率 `2.0×/1.8×` · `±6%` 賠率 `3.3×/2.8×` · `±10%` 賠率 `5.2×/4.2×`），權利金 `20~2000 CR`，**最大虧損僅限權利金，絕不斷頭、絕不負債**（收盤前 50 秒禁買當日單防狙擊）。
2. **央行外匯大廳**
   - **【實物兌換（24h 開放）】**：原版 **綠寶石 (`EMR/CR`)、鑽石 (`DIA/CR`)、獄髓錠 (`NET/CR`)** 與 CR 雙向自由兌換，採用 AMM 指數定價與逐顆階梯滑價，夜間休市時段照常可用。
   - **【外匯合約（隨股市開休市）】**：用 CR 開立匯率 **做多 / 做空** 槓桿合約（最高 `5x`）。
3. **商業銀行貸款大廳**
   - 展示等級額度、目前本金與隨宏觀週期浮動的利率、違約規則與一鍵借還；逾期將嚴格依序清繳（先追繳待派送網購與槓桿/外匯合約，再扣現金、強平股票，最後依保底回收價清包抵債；`stock_phone` 與 `online_shop_terminal` 永久豁免）並召喚鐵魔像催收員。
4. **我的持倉大廳 & 股東董事會（v2.0.0 新增）**
   - 分頁總覽全部 **現貨 / 股票合約 / 外匯合約 / 短期選擇權**，支援依分類篩選、單筆平倉與一鍵全平。
   - 頂部內建 **【董事會表決】** 按鈕（或 `/stock board`）：每 2 個交易日收盤自動召開，二級董事會成員可對 4 大戰略二選一議題投票（**2.5% 特別現金股利 vs 激進研發**、**庫藏股護盤 vs 現金增資**、**穩健防禦儲備 vs 跨界併購豪賭**、**ST 債務重整 vs 槓桿逆轉**）；單人投票立刻生效，多人依持股權重計票。
5. **金融聖物欄** · **《華爾街財經快報》**：一鍵開關聖物裝配槽與零模糊每日快報。
6. **全生存註冊表動態售貨機 & 快遞網購**：自動掃描 `BuiltInRegistries.ITEM` 全部安全原版生存物品（嚴格排除指令方塊/基岩/屏障/生怪蛋等）+ 8 件安全收藏稀有物，每日輪換 **36 格在售 + 20 格回收**；網購到貨前隨時可申請退單（扣除 `20%` 運費違約金，最低 `1 CR`，防白嫖刷行情）。

---

### 三、六大上市企業、ETF 與兩級大股東生存反哺（繁中）

**兩級嚴苛 `AND` 門檻**（貸款未逾期前提下**必須同時滿足股數與市值**，杜絕低價仙股卡門檻；數值可在 `mc_stock_market-server.toml` 自由調整）：
- **一級大股東（Major Shareholder）**：`已解鎖持股 ≥ 100 股` **且** `持倉市值 ≥ 15,000 CR` → 解鎖常規生存 Buff、週度實物股利與 IGS 安保 25% 折扣。
- **二級董事會席位（Board Director）**：`已解鎖持股 ≥ 300 股` **且** `持倉市值 ≥ 50,000 CR` → 解鎖 **董事會戰略投票權**、特別現金股利，以及超級牛市二階終極強化 Buff！

| 代碼 | 公司名稱 | 核心賽道 | 企業供貨訂單（100% 利多 `+45`，每日限 2 單） | 一級大股東常規特權（≥100股 & ≥15,000 CR） | 超級牛市二階終極強化（股價 `≥ 140 CR` / ETF `≥ 135 CR`，董事會生效） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩礦業 | 採礦冶金 | 32 鐵錠 → `+95 CR` | 挖掘加速 I（`Y < 0` 升挖掘加速 II）+ 挖礦 `30%` 額外 `+4` 經驗 | 挖掘加速 II + 挖礦額外掉礦石（大股東 `50%` / 全服 `25%`）+ 冶煉額外經驗 |
| **IGS** | 鐵魔像安保 | 防禦安保 | 32 箭矢 → `+100 CR` | 抗性 I + 18 格鐵魔像護衛 + 殺怪賞金（上限 `200 CR/日`）+ 殘血 `< 30%` 救命護盾（90s 冷卻） | 週期性傷害吸收 I + 殺怪賞金提升至 `+5 CR`（受每日上限防刷保護） |
| **BKC** | 方塊建工 | 基建建材 | 64 石磚 → `+80 CR` | 原生 1.21.1 互動距離 **`+1.5` 格** + 建造挖掘加速 I + `14%` 安全建材白名單返還 | 互動距離 **`+2.5` 格** + **`25%`** 白名單建材返還 + 全服每放 32 格有效建材補貼 `+8 CR`（上限 `120 CR/日`） |
| **EEX** | 終界速運 | 維度物流 | 8 終界珍珠 → `+120 CR` | 迅捷 I + 珍珠免摔傷 + 珍珠/煙火節省 | 迅捷 II + 跳躍提升 II + **`35%`** 不消耗終界珍珠與鞘翅煙火 |
| **VAG** | 村民農食 | 農業食品 | 32 小麥 → `+85 CR` | 飢餓消耗 `-35%` + 成熟作物**必定雙倍掉落** | 自動緩慢回飽食度 + 動物繁殖 **`40%`** 雙胞胎幼崽 |
| **RST** | 紅石科技 | 電路附魔 | 16 紅石方塊 → `+110 CR` | 附魔台消耗減免 + 經驗取得提升 | 附魔等級消耗 **`-40%`** + 經驗取得 **`+65%`** |
| **ETF** | MC-600 指數基金 | 大盤指數 | —（等權追蹤 6 股均價） | 村莊英雄 I + 幸運 I | 全服**黃金時代**：全員享村莊英雄 I + 幸運 I，挖礦/釣魚/殺怪額外 `+1 CR` |

---

### 四、現實日 K 線、夜間休市、定價引擎與核心數學公式（繁中）

股市由 **雙引擎模型**（系統自主演化 + 玩家/世界/黑市事件衝擊）驅動，並與 Minecraft 主世界時間深度同步：

| 節拍類型 | 預設機制 | 設定鍵（`mc_stock_market-server.toml`） | 核心作用 |
| :--- | :---: | :--- | :--- |
| **盤中即時微波動** | **每 2 秒**（`40 ticks`，僅開盤時段） | `live_refresh_ticks` | 平滑更新當日即時現價、最高/最低價，動態繪製今日日 K 線 |
| **日 K 線開盤與收盤** | **1 交易日 = 1 個 MC 主世界日**（`06:00` 開 → `19:00` 收） | `enable_night_market_close` | 早盤敲鐘釋放隔夜情緒跳空（`±6%`）；晚盤敲鐘定格日 K 線、結算到期選擇權與董事會提案、進入夜間休市（睡覺跳過黑夜立即開盤！） |
| **四大宏觀經濟週期** | 每 **3~5 個交易日** 輪換 | 內建 | `繁榮期 Boom` / `復甦期 Recovery` / `停滯性通膨 Stagflation` / `寒冬期 Winter`，動態調節全市場漂移、貸款利率與售貨機物價 |

#### 4.1 盤中 2 秒即時微波動公式（`stepIntradayTick`）

$$
\Delta r_{\text{micro}} = \mathrm{clamp}\Big(r_{\text{noise}}^{\mu} + r_{\text{regime}}^{\mu} + r_{\text{rot}}^{\mu} + r_{\text{sent}}^{\mu},\ -0.012,\ +0.012\Big)
$$

$$
P_{t+1} = \max\big(5.0,\ P_t \cdot (1 + \Delta r_{\text{micro}})\big), \qquad S_{t+1} = 0.96 \cdot S_t
$$

- **微隨機波動**： $r_{\text{noise}}^{\mu} = \mathrm{clamp}(\mathcal{N}(0,1) \cdot 0.0022 \cdot \sigma_{\text{regime}},\ -0.007,\ +0.007)$
- **微趨勢漂移**： $r_{\text{regime}}^{\mu} = 0.08 \cdot \mu_{\text{regime}}$
- **微板塊輪動**：熱門股 `★` 取 `+0.0014`，冷門股取 `-0.0012`，其餘取 `0`
- **微情緒釋放**： $r_{\text{sent}}^{\mu} = 0.010 \cdot \tanh(S_t / 60)$

#### 4.2 交易日開/收盤結算公式（`openTradingDay` / `closeTradingDay`）

- **早盤隔夜跳空**：夜間累積的隔夜情緒 $S_{\text{night}}$ 在次日 `06:00`（或睡覺天亮）依 $\Delta_{\text{gap}} = \mathrm{clamp}(0.06 \cdot \tanh(S_{\text{night}} / 55),\ -0.06,\ +0.06)$ 一次性形成跳空開盤價，並開啟新一根日 K 線。
- **日線收盤結算**：

$$
\Delta R_{\text{raw}} = r_{\text{noise}} + r_{\text{regime}} + r_{\text{rot}} + r_{\text{sent}} + r_{\text{rev}} + r_{\text{inst}} + r_{\text{macro}}
$$

$$
\Delta R = \mathrm{clamp}\big(\Delta R_{\text{raw}},\ -L,\ +L\big), \qquad P_{\text{close}} = \max\big(5.0,\ P_{\text{open}} \cdot (1 + \Delta R)\big)
$$

| 分量 | 精確公式 | 說明與參數 |
| :--- | :--- | :--- |
| **隨機波動** (`r_noise`) | $\mathrm{clamp}(\mathcal{N}(0,1)\cdot 0.015 \cdot \sigma_{\text{regime}},\ -0.045,\ +0.045)$ | 董事會【防禦儲備】生效期間波動率額外 `-35%` |
| **趨勢漂移** (`r_regime`) | $0.75 \times \mu_{\text{regime}}$ | 5 大自主市場狀態獨立演化 |
| **板塊輪動** (`r_rot`) | 熱門股 `+0.008` / 冷門股 `-0.007` / 其餘 `0` | 機構定期輪換領漲與領跌板塊 |
| **情緒衝擊** (`r_sent`) | $0.085 \times \tanh(S / 55)$ | 董事會【庫藏股護盤】生效期間負面衝擊減免 `30%` |
| **均值回歸** (`r_rev`) | $0.010 \times \ln\big(P_{\text{base}}^{\text{eff}} / \max(5.0,\ P_{\text{open}})\big)$ | 基準價預設 `100 CR`，受董事會現金增資永久估值中樞影響 |
| **機構獲利了結/抄底** (`r_inst`) | `P > 180` 時取 $-\min(0.028, \frac{P-180}{1600})$；`P < 40` 且非 ST 時取 $+\min(0.025, \frac{40-P}{950})$ | 高檔獲利了結、低檔抄底承接 |
| **漲跌停與慣性** | 正常股 `±12%`，`*ST` 股 `±6%` | 收盤後情緒保留 **55%** 慣性： $S_{\text{next}} = 0.55 \cdot S$ |
| **MC-600 ETF** | $P_{\text{ETF}} = \frac{1}{6}\sum_{i=1}^{6} P_i$ | 精確等權追蹤 6 大個股即時均價 |

#### 4.3 五大自主趨勢狀態（`MarketRegime`）機率表

| 趨勢狀態 | 抽中機率 | 基礎漂移 (`μ`) | 波動率乘數 (`σ`) | 行情特徵 |
| :--- | :---: | :---: | :---: | :--- |
| `SIDEWAYS`（橫盤震盪） | **25%** | `0.000` | `1.00×` | 溫和箱型整理 |
| `SLOW_BULL`（慢牛上行） | **25%** | `+0.012` | `1.15×` | 穩健震盪走高 |
| `SLOW_BEAR`（陰跌回檔） | **20%** | `-0.012` | `1.15×` | 緩步下探尋底 |
| `CRAZY_BULL`（狂熱主升） | **15%** | `+0.028` | `1.45×` | 放量急拉主升段 |
| `CRASH_PANIC`（恐慌拋售） | **15%** | `-0.026` | `1.50×` | 高波動急殺倒貨 |

#### 4.4 防洗版機制、自適人數縮放與溫和暴利調節稅

1. **多層防作弊過濾器**：絲綢之觸（Silk Touch）挖礦不觸發；分維度 LRU 快取（每維度 512 格）阻止自放自挖；泥土/鵝卵石/木石低階工具合成不觸發；鐵砧僅偵測真實裝備修復/附魔合併，純改名不觸發。
2. **60 秒滾動邊際遞減**：同一玩家對同一檔股票在任意 **60 秒（`1200 ticks`）** 內累計情緒絕對值：`0~50` 生效 **100%**，`50~100` 衰減至 **30%**，超過 `100` 為 **0%**。
3. **自適應人數單週期上限（`AdaptiveMode`）**：

| 伺服器模式 | 線上人數判定 | 單人單週期情緒上限 | 環境/Boss 事件倍率 (`env`) | AI 宏觀新聞間隔 |
| :--- | :---: | :---: | :---: | :---: |
| `SOLO`（單人） | `≤ 1` 人 | `±65.0` | `2.5×` | 每 `6` 週期 |
| `SMALL`（小服） | `2 ~ 5` 人 | `±45.0` | `1.6×` | 每 `8` 週期 |
| `MULTI`（多人） | `≥ 6` 人 | `±30.0` | `1.1×` | 每 `12` 週期 |

4. **溫和內線暴利調節稅**：單筆獲利 `≤ 400 CR` **100% 免罰**；僅當單筆賣出獲利 `> 400 CR`、買入在近 `6` 週期內、且自身注入情緒 `≥ 25` 並佔全服總情緒 `≥ 80%` 時徵收 **25%** 調節稅（裝備【避險護符】減半）。

---

### 五、哪些遊戲行為會影響股市？（繁中完整明細）

日常生存、商業與暗盤行為皆依稀有度分檔**機率觸發**（夜間休市期間產生的行為情緒會自動記入隔夜情緒池，於次日早盤集合競價集中釋放！），預估漲跌幅估算公式：

$$
\text{estPct} = 11\% \times \tanh\left(\frac{S_{\text{applied}}}{55}\right)
$$

| 觸發檔位 | 觸發機率 | 具體遊戲行為 | 影響標的 | 原始情緒 `ΔS` | 漲跌邏輯 |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **高頻日常** | **28%** | 挖掘煤/銅/青金石礦 · 鐵/金/地獄金礦 · 地獄石英礦 | `DSM` | `-2.5` / `-5.5` / `-4.0` | 礦產供給增加壓低礦價 |
| **高頻日常** | **28%** | 挖掘紅石礦 · 破壞紅石元件方塊 | `RST` | `-6.0` / `-6.0` | 紅石供給增加或拆解電路 |
| **高頻日常** | **28%** | 收割成熟作物 · 食用普通食物 · 骨粉催熟（22%） | `VAG` | `-3.5` / `+6.0` / `+2.5` | 農產供給與食品/肥料需求 |
| **高頻日常** | **28%** | 放置有效建築方塊 · 破壞石磚/磚/玻璃 · 砍伐自然原木（25%） | `BKC` | `+2.5` / `-2.0` / `-3.0` | 基建開工、拆遷與木材供給 |
| **高頻日常** | **28%** | 擊殺普通怪物 · 盾牌格擋攻擊（25%） | `IGS` | `-4.0` / `+3.5` | 治安改善 vs 遇襲防禦需求 |
| **高頻日常** | **30%** | 鋪設鐵軌/動力鐵軌 · 投擲風彈/終界珍珠/鞘翅煙火（35%~50%） | `EEX` | `+4.5` / `+2.0~+5.5` | 陸運基建與低空速運耗材需求 |
| **商貿聯動** | **35%~65%** | 村民交易（35%）· 售貨機買賣（45%）· 手持網購下單/退單（65%/55%） | `VAG`/`BKC`/`EEX`/對應股 | `±3.0 ~ ±11.0` | 商貿消費、快遞旺季爆倉或退單波動（雙向機率） |
| **中頻進階** | **50%** | 挖掘綠寶石礦 · 熔爐冶煉金屬錠 · 鐵砧真實修復/合併 | `DSM` | `-8.0` / `+2.5×量` / `+15.0` | 稀礦供給與金屬加工消耗 |
| **中頻進階** | **50%** | 放置/合成紅石元件、1.21 合成器 (`crafter`)、銅燈 (`copper_bulb`) | `RST` | `+8.0` / `+12.0` | 自動化裝機與科技硬體訂單 |
| **中頻進階** | **50%** | 合成鐵/鑽/獄髓工具護甲或 1.21 重錘 (`mace`) | `DSM` + `IGS` | `+10/+22/+50`（`IGS` 為 `0.45×`） | 金屬原料消耗與裝備採購雙利多 |
| **中頻進階** | **50%** | 釀造完成藥水 / 飲用餐藥水 · 釣魚 · 高級食物 · 宰殺牲畜 | `RST` / `VAG` | `+7.0/+4.0` · `+12/+14/-6.5` | 煉金製藥研發與高階餐飲/肉類供給 |
| **中頻進階** | **50%** | 擊殺終界使者/界伏蚌 · 擊殺 1.21 旋風使者 (`breeze`)/沼骸 (`bogged`) | `EEX` / `IGS` | `-7.5` / `+9.0` | 維度物流耗材供給 vs 試煉密室高危安保 |
| **黑市暗盤** | **55%~70%** | 購買黑市 5 類暗盤商品（財報草稿/豁免函/空投證/狙擊令/塵封證） | 對應板塊 / `EEX` / 全市場 | 雙向 `±8.0 ~ ±22.0` | 午夜地下大單引發暗盤異動與情緒震盪 |
| **稀有高值** | **58%** | 挖鑽石礦 / 遠古遺骸 · 放界伏盒 · 附魔台 · 動物繁殖 · 跨維度傳送 | 對應板塊 | `-20/-40` · `+20` · `+18/+38` · `+16` · `+30` | 頂級礦產供給與高階物流/研發爆發 |
| **稀有高值** | **58%** | 苦力怕爆炸 · TNT 爆破 · 觸發不死圖騰（60%） | `IGS` / `BKC` | `+25/+12` · `+38` · `+18.0` | 災害理賠、災後重建與瀕死險情 |
| **全服大事** | **78%** | 放置烽火台 / 海靈核心 · 睡覺跳夜 · 玩家陣亡 · 擊殺終界龍 / 凋零怪 / 伏守者 | `DSM`/`IGS`/`EEX` | `±28 ~ ±130×env` | 里程碑工程、大盤恐慌與世界級 Boss 戰 |
| **商業合約** | **100%** | **企業實物供貨訂單**（每檔股票每人每日限 2 單） | 對應個股 | **`+45.0`**（必觸發） | 交付實物賺 `80~120 CR` 並強力拉升股價與財報分 |

> **自然世界與外匯聯動**：入夜 `VAG +15×env` · 下雨 `VAG +6.0` · 滿月 `IGS +20×env` · 新月 `IGS -15×env` · 村莊突襲 `IGS +45×env` · 雷雨 `RST -10×env` · 央行存入鑽石每顆對 `DSM` 注入 `-2.0`，存入綠寶石每顆對 `VAG` 注入 `+0.2`。

---

### 六、央行外匯（AMM）、槓桿斷頭、等級、貸款、財報、熔斷與紅石感測公式（繁中）

#### 6.1 央行外匯 AMM 指數定價與階梯滑價

外匯池維護失衡度 `I`（存入令 `I` 上升、匯率走低；取出令 `I` 下降、匯率走高）：

$$
\text{Spot}(I) = \mathrm{clamp}\!\left(R_{\text{base}} \cdot \exp\!\left(-k \cdot \frac{I}{\text{Scale}}\right),\ R_{\min},\ R_{\max}\right)
$$

- **逐顆中點階梯滑價**：每顆依中點 `I ± 0.5` 計價，嚴格無套利；超出每日軟上限後衝擊翻倍（`2k`）並加收 **5%** 超限稅。

| 貨幣對 | 實物錨定 | 基準價 | 區間 `[Min, Max]` | 衝擊係數 `k` | 池深度 `Scale` | 存入/取出費率 | 預設每日軟上限 |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`EMR/CR`** | 綠寶石 | `10 CR` | `[4, 22]` | `0.32` | `256` | `1.2%` / `1.5%` | `128` |
| **`DIA/CR`** | 鑽石 | `100 CR` | `[50, 240]` | `0.28` | `64` | `1.0%` / `1.2%` | `32` |
| **`NET/CR`** | 獄髓錠 | `800 CR` | `[450, 1650]` | `0.25` | `16` | `1.0%` / `1.5%` | `8` |

#### 6.2 稅費、槓桿 85% 強平、等級成長與商業貸款

- **交易稅費**：現貨買入 `0.3%`，賣出 `0.8% × 等級折扣`（FIFO）；外匯槓桿開/平倉費 `0.2%`；裝備【黃金算盤】全部手續費（含一鍵全平與選擇權）**-30%**。
- **保證金與 85% 線上斷頭**： $\text{Margin} = (P_{\text{entry}} \cdot Q) / \text{Leverage}$ ；浮虧達保證金 **85%** 時僅對線上玩家強平（離線嚴格保護），負權益自動轉入強制債務。
- **商業貸款與防藏產清繳**：預設 7 個 MC 日期限，正常日息 `2%` / 逾期日息 `5%`（隨宏觀週期浮動）；逾期將依序執行 **① 追繳待派送網購與槓桿/外匯合約 → ② 扣 CR 餘額 → ③ 強平持股 → ④ 保底回收價清包抵債（可攜式終端與網購終端永久豁免）** 並召喚可互動戰鬥的鐵魔像催收員。

| 等級 | 稱號 | 累計已實現淨獲利 | 銀行信貸額度 | 最大掛單數 | 賣出印花稅 | 最大槓桿 | 專屬解鎖 |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| Lv.0 | 股市新手 | `0 CR` | `1,000 CR` | `3` | `100%` | `2x`（支援做空） | 基礎 K 線、選擇權與全大廳 |
| Lv.1 | 短線游資 | `5,000 CR` | `3,000 CR` | `5` | `90%` | `3x` | 進階槓桿與更高掛單上限 |
| Lv.2 | 華爾街之狼 | `25,000 CR` | `10,000 CR` | `8` | `80%` | `5x` | 解鎖 K 線 **MA5** 均線 |
| Lv.3 | 資本巨鱷 | `100,000 CR` | `30,000 CR` | `12` | `70%` | `5x` | 解鎖 **MA5 + MA10** 雙均線 |
| Lv.4 | 股神巴菲特 | `500,000 CR` | `100,000 CR` | 無上限 | `50%` | `5x` | 全服上線尊享播報 |

#### 6.3 財報季跳空、配息、熔斷、ST 破產與紅石感測器公式

- **每週財報跳空**（每 7 個 MC 日）：

$$
\text{Gap} = \mathrm{clamp}\!\left(0.08 \times \frac{E_{\text{actual}} - E_{\text{expected}}}{\max(50,\ |E_{\text{expected}}| + 50)},\ -0.12,\ +0.12\right)
$$

- **每週現金股利**：個股 **1.5%**，MC-600 ETF **1.7%**；董事會通過特別現金股利時額外派發 **2.5%**。
- **全市場熔斷**：單週期 `≥ 3` 檔個股跌幅 `≤ -10%` 或 ETF 跌幅 `≤ -7.5%` → 暫停交易 `3` 週期。
- **ST 與破產重整**：連續 `10` 週期 `< 10 CR` 戴帽 `*ST`（漲跌停 `±6%`）；`*ST` 下連續 `10` 週期 `< 6 CR` 觸發破產重整——依現價結算**全部多單與獲利做空合約**並清退到期選擇權，隨後以 `100 CR` 重新上市。
- **LED 大螢幕紅石比較器輸出**： $\text{Analog} = \mathrm{clamp}\big(\mathrm{round}(\frac{P - 0.5 P_{\text{base}}}{1.5 P_{\text{base}}} \times 15),\ 0,\ 15\big)$
- **股市紅石感測器 4 模式輸出**：

| 模式 | 紅石強度（`0–15`） | 典型自動化玩法 |
| :--- | :--- | :--- |
| `ABOVE`（高於閾值） | `price >= threshold` 輸出 `15`，否則 `0` | 股價達標自動敲鐘、放煙火、開金庫門 |
| `BELOW`（低於閾值） | `price <= threshold` 輸出 `15`，否則 `0` | 跌破預警線點亮紅石燈拉響警報 |
| `CHANGE_ANALOG`（漲跌類比） | `[-12%, +12%]` 線性映射至 `0..15`（`0% → 8`） | 驅動紅石燈條/音符盒即時展示當日漲跌強弱 |
| `MARKET_STATUS`（市場狀態） | 正常開盤 `0` / 夜間休市 `5` / 寒冬 `10` / 熔斷 `15` | 休市自動鎖交易大廳鐵門、熔斷開啟全基地紅燈 |

---

### 七、多語言支援、指令大全、體驗地圖與安裝建置（繁中）

- **四套原生在地化語言（共 843 條 100% 鍵位對齊）**：`zh_cn`（简体中文）· `zh_tw`（繁體中文-台灣）· `zh_hk`（繁體中文-香港 / 道地粵語）· `en_us`（English），並內建 **22 項原版進度成就**。
- **玩家指令**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock pos` · `/stock board` · `/stock relics` · `/stock daily` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **管理員指令**：`/stock admin open|close` · `/stock admin board <代碼>` · `/stock admin setdirector <玩家> <代碼>` · `/stock admin step <N>` · `/stock admin setprice|sentiment|limit|news|st|breaker|earnings|macro|vendrefresh|deliver|blackmarket|fx|debt|give|rank|reset`
- **官方全功能體驗地圖**：配套提供極簡整齊 7 分區實機存檔 `MC_Stock_Market_TestCampus_v2.0.0.zip`（自然晝夜循環、涵蓋紅石感測器電路、董事會/選擇權、1×2 售貨機、黑市、催收安保圍欄與試運行雕像展示區）。
- **安裝與原始碼建置**：安裝 **Minecraft `1.21.1`** + **NeoForge `21.1+`**（Java 21），從 Releases 下載 `mc_stock_market-2.0.0.jar` 放入 `mods/` 資料夾；執行全部 42 項單元測試與建置：
  ```bash
  ./gradlew clean test build
  ```

---

## 简体中文

**MC Stock Market**（作者：**Leif Wong**）是一款为 **Minecraft `1.21.1`（NeoForge）** 打造的完整动态金融生态 Mod。它在原版生存世界中构建了一整套由 **CR（信用点）** 驱动的真实金融社会：同步 MC 主世界日夜的日 K 线证券交易所（白天开市、夜间休市、睡觉触发早盘跳空）、6 大行业上市企业与 MC-600 指数基金、两级大股东与董事会投票表决、短期二元期权、股市红石传感器、央行外汇 AMM 流动性池、商业银行借贷与催收安保、全生存物品注册表动态售货机与手持网购快递、午夜黑市暗盘、遗迹蜡封股权证、2D `6×4` 墙面 OLED 大屏、独立证券经纪人与 22 项金融成就——玩家日常的挖矿、建造、农牧、酿造、附魔、打怪、网购与黑市交易均会按概率真实牵动行情，而持股特权与宏观周期也会深度反哺原版生存。

### 目录导航（简体中文）
- [一、物品、方块、金融圣物、遗迹宝藏与 NPC](#一物品方块金融圣物遗迹宝藏与-npc)
- [二、六大金融大厅、董事会表决、短期期权与全注册表商城](#二六大金融大厅董事会表决短期期权与全注册表商城)
- [三、六大上市企业、ETF 与两级大股东生存反哺](#三六大上市企业etf-与两级大股东生存反哺)
- [四、现实日 K 线、夜间休市、定价引擎与核心数学公式](#四现实日-k-线夜间休市定价引擎与核心数学公式)
- [五、哪些游戏行为会影响股市？（完整概率与情绪值明细）](#五哪些游戏行为会影响股市完整概率与情绪值明细)
- [六、央行外汇（AMM）、杠杆爆仓、段位、贷款、财报、熔断与红石传感公式](#六央行外汇amm杠杆爆仓段位贷款财报熔断与红石传感公式)
- [七、多语言支持、指令大全、体验地图与安装构建](#七多语言支持指令大全体验地图与安装构建)

---

### 一、物品、方块、金融圣物、遗迹宝藏与 NPC

本 Mod 内置数十张原创 16×16 MC 像素美术贴图，全部界面采用 **100% 清晰零模糊原生 MC 像素面板风格**，核心物品与方块均可在生存模式合成、交易或探索遗迹获取：

| 物品 / 方块 | 获取方式 / 合成配方 | 核心用途与交互方式 |
| :--- | :--- | :--- |
| **便携股市终端** (`stock_phone`) | 铁锭 ×5 + 玻璃板 ×1 + 红石 ×1 + 绿宝石 ×1 | 随身右键随时打开金融大厅；**贷款逾期强制清包抵债时的永久豁免物品**。 |
| **交易所终端机** (`stock_terminal`) | 铁块 ×6 + 玻璃 ×1 + 便携股市终端 ×1 + 红石块 ×1 | 放置于基地右键打开交易大厅；同时作为 **证券经纪人村民的工作站点**。 |
| **墙面大盘 LED 屏** (`stock_led_board`) | 铁锭 ×5 + 萤石粉 ×1 + 红石 ×2 + 比较器 ×1（产出 `2` 块） | 支持横向 × 纵向最大 **`6×4`** 无缝 OLED 拼屏（视距 `96` 格），实时显示 `● 开盘 / 🌙 休市 / 熔断` 状态与交易日；**普通右键**直接打开独立零模糊配置页，自由切换 3 种模式（全市场总览 / 单股大 K 线 / 央行外汇墙）、监控标的与红石告警规则；紧贴放置自动扩屏并继承设置。 |
| **股市红石传感器** (`stock_redstone_sensor`) | 侦测器 ×1 + 比较器 ×1 + 红石 ×4 + 铁锭 ×2 + 绿宝石 ×1 | **v2.0.0 新增**：右键打开零模糊配置面板，支持 4 种红石输出模式（`股价 >= 阈值` 满格 15 / `股价 <= 阈值` 满格 15 / `当日涨跌幅 0–15 模拟量` / `市场状态 0开·5休·10寒冬·15熔断`），每 40 tick 零卡顿驱动红石灯、音符盒与活塞！ |
| **立式 CR 自助售货机** (`cr_vending_machine`) | 铁块 ×2 + 玻璃 ×2 + 绿宝石 ×2 + 箱子 ×1 + 红石 ×2（亦自然生成于村庄/遗迹） | **`1×2` 格高**立式机身；每日从全原版生存注册表自动轮换 **36 格在售 + 20 格回收**，价格随对应股票与宏观周期动态浮动；多人模式下内置**玩家自由交易市场**（完整保留附魔/NBT）。 |
| **手持网购终端** (`online_shop_terminal`) | 铁锭 ×4 + 末影珍珠 ×1 + 玻璃板 ×1 + 绿宝石 ×2 + 纸 ×1 | 随时随地网购售货机商品（运费 `5%`，`3~25 CR`），**同日多单自动合并为 1 个单格快递包裹并返还 50% 多余运费**，右键包裹自带开箱动画；**逾期清包豁免**；网购与退单均会按概率影响 **EEX 末地速运**股价。 |
| **《华尔街财经快报》** (`daily_newspaper`) | 纸 ×3 + 墨囊 ×1 + 绿宝石 ×1（或在终端顶部/背包一键直达） | 清晰零模糊报纸界面，展示当日宏观周期、涨跌幅榜、售货机爆款推荐、首富榜与市场头条。 |
| **实体股权证** (`stock_certificate`) | 空白证可在遗迹宝箱发现，或在交易所【实业与特权】签发 | **空白股权证**：右键打开签发页，潜行+右键自动签发持股最多股票的 1 股。<br>**已签发股权证**（附魔发光）：可展示或面对面交易，死亡掉落，右键即刻兑现回证券账户。 |
| **金融圣物 & 专属圣物栏** | 遗迹宝箱 / 黑市稀有获取，放入终端顶部或 `E` 键背包【金融圣物栏】即自动生效（无需手持！） | **黄金算盘** (`golden_abacus`)：交易/平仓/期权手续费 **-30%**；<br>**内幕怀表** (`insider_pocket_watch`)：经纪人线报准确率 **`70% → 85%`**；<br>**避险护符** (`hedging_talisman`)：暴利税/爆仓惩罚减半。 |
| **尘封股权证 & 陈年垃圾债** | 按难度分层刷出于村庄/沉船（T1）→ 地狱堡垒/猪灵堡垒（T2）→ 末地城/末地船（T3） | 右键触发**精致蜡封开封动画**！随机开出蓝筹股大礼包、高息垃圾债兑付或废纸彩蛋。 |
| **《MC 股市游玩向导》** (`stock_guide_book`) | 首次进服免费赠送（或 书 ×1 + 绿宝石 ×1） | 10 章节交互式多语言手册，完整收录交易规则、涨跌概率、大股东与红石玩法。 |
| **证券经纪人村民**（独立柜台 NPC） | 在无业村民旁放置「交易所终端机」转职（非无敌） | 普通右键直接打开**全新独立证券经纪人柜台**（彻底取代原版村民交易）：一键花 `30 CR` 或 `3 绿宝石` 买内幕线报（`70%` 基础 / 怀表 `85%`，含精准落地倒计时）、CR 金融设备直购、雇佣 **IGS 铁傀儡私人安保**（可主动迎战催收员与怪物）。 |
| **午夜黑市商人**（限时暗盘 NPC） | 夜间随机现身（或 `/stock admin blackmarket`） | 出售 5 种暗盘道具：**泄露财报草稿**（每日冷却）、**公关豁免函**、**快递空投通行证**、**空头狙击密令**（做空免息免手续费 + 更宽强平缓冲）、尘封股权证；**每次黑市消费均按概率引发对应板块暗盘异动！** |
| **试运行展示模块（#6）** | `wall_street_bull_statue` / `profit_curve_frame`（独立封装，可在配置 `enableExperimentalShowcase` 一键开关） | **华尔街公牛雕像**：`Shift+右键` 切换黄金公牛 / 黑曜石巨熊形态，右键播报宏观与领涨领跌简报；<br>**资产收益曲线相框**：墙面实时绘制放置者的净资产走势曲线，右键切换隐私模式隐藏具体数字。 |

---

### 二、六大金融大厅、董事会表决、短期期权与全注册表商城

窗口顶部提供 **6 个原生 MC 创造栏风格页签**一键直达（按 `E` 或 `ESC` 随时关闭），每次操作均在顶部弹出醒目绿/红即时反馈横幅：

1. **证券交易所**（5 个清爽子页签）
   - **【交易】**：实时查看 40 根日 K 线蜡烛图（Lv.2+ 解锁 MA5，Lv.3+ 解锁 MA10）、顶部实时显示 `● 开盘 / 🌙 休市` 倒计时与交易日；极简下单栏 `数量输入框 + MAX`，自由切换 **做多 / 做空** 与 **现货 1x / 2x / 3x / 5x**（全面 **T+0**，Lv.0 新手开局即可做空）。
   - **【挂单】**：挂设 **止盈（TP）** 与 **止损（SL）** 限价卖单，离线照常触发并在下次上线播报成交摘要。
   - **【实业与特权】**：提交每日企业实物供货订单、查看两级大股东与牛市状态、签发实体股权证或快捷雇佣 IGS 安保。
   - **【记录】**：追踪最近 20 笔买卖、做空、期权、外汇、分红、售货与供货流水。
   - **【期权】（v2.0.0 新增）**：买入 **短期二元看涨（CALL）/ 看跌（PUT）期权**，自由选择 **当日收盘 / 3 日收盘** 与 3 档目标幅度（`±3%` 赔率 `2.0×/1.8×` · `±6%` 赔率 `3.3×/2.8×` · `±10%` 赔率 `5.2×/4.2×`），权利金 `20~2000 CR`，**最大亏损仅限权利金，绝不爆仓、绝不负债**（收盘前 50 秒禁买当日单防狙击）。
2. **央行外汇大厅**
   - **【实物兑换（24h 开放）】**：原版 **绿宝石 (`EMR/CR`)、钻石 (`DIA/CR`)、下界合金锭 (`NET/CR`)** 与 CR 双向自由兑换，采用 AMM 指数定价与逐颗阶梯滑点，夜间休市时段照常可用。
   - **【外汇合约（随股市开休市）】**：用 CR 开立汇率 **做多 / 做空** 杠杆合约（最高 `5x`）。
3. **商业银行贷款大厅**
   - 展示段位额度、当前本金与随宏观周期浮动的利率、违约规则与一键借还；逾期将严格按序清缴（先追缴待派送网购与杠杆/外汇合约，再扣现金、强平股票，最后按保底回收价清包抵债；`stock_phone` 与 `online_shop_terminal` 永久豁免）并召唤铁傀儡催收员。
4. **我的持仓大厅 & 股东董事会（v2.0.0 新增）**
   - 分页总览全部 **现货 / 股票合约 / 外汇合约 / 短期期权**，支持按分类筛选、单笔平仓与一键全平。
   - 顶部内置 **【董事会表决】** 按钮（或 `/stock board`）：每 2 个交易日收盘自动召开，二级董事会成员可对 4 大战略二选一议题投票（**2.5% 特别现金分红 vs 激进研发**、**股票回购护盘 vs 增发扩产**、**稳健防御储备 vs 跨界并购豪赌**、**ST 债务重组 vs 杠杆逆转**）；单人投票立刻生效，多人按持股权重计票。
5. **金融圣物栏** · **《华尔街财经快报》**：一键开关圣物装配槽与零模糊每日快报。
6. **全生存注册表动态售货机 & 快递网购**：自动扫描 `BuiltInRegistries.ITEM` 全部安全原版生存物品（严格排除命令方块/基岩/屏障/刷怪蛋等）+ 8 件安全收藏稀有物，每日轮换 **36 格在售 + 20 格回收**；网购到货前随时可申请退单（扣除 `20%` 运费违约金，最低 `1 CR`，防白嫖刷行情）。

---

### 三、六大上市企业、ETF 与两级大股东生存反哺

**两级严苛 `AND` 门槛**（贷款未逾期前提下**必须同时满足股数与市值**，杜绝低价仙股卡门槛；数值可在 `mc_stock_market-server.toml` 自由调整）：
- **一级大股东（Major Shareholder）**：`已解锁持股 ≥ 100 股` **且** `持仓市值 ≥ 15,000 CR` → 解锁常规生存 Buff、周度实物分红与 IGS 安保 25% 折扣。
- **二级董事会席位（Board Director）**：`已解锁持股 ≥ 300 股` **且** `持仓市值 ≥ 50,000 CR` → 解锁 **董事会战略投票权**、特别现金股息，以及超级牛市二阶终极强化 Buff！

| 代码 | 公司名称 | 核心赛道 | 企业供货订单（100% 利好 `+45`，每日限 2 单） | 一级大股东常规特权（≥100股 & ≥15,000 CR） | 超级牛市二阶终极强化（股价 `≥ 140 CR` / ETF `≥ 135 CR`，董事会生效） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩矿业 | 采矿冶金 | 32 铁锭 → `+95 CR` | 急迫 I（`Y < 0` 升急迫 II）+ 挖矿 `30%` 额外 `+4` 经验 | 急迫 II + 挖矿额外掉矿石（大股东 `50%` / 全服 `25%`）+ 冶炼额外经验 |
| **IGS** | 铁傀儡安保 | 防御安保 | 32 箭 → `+100 CR` | 抗性提升 I + 18 格铁傀儡护卫 + 杀怪赏金（上限 `200 CR/日`）+ 残血 `< 30%` 救命护盾（90s 冷却） | 周期性伤害吸收 I + 杀怪赏金提升至 `+5 CR`（受每日上限防刷保护） |
| **BKC** | 方块建工 | 基建建材 | 64 石砖 → `+80 CR` | 原生 1.21.1 交互距离 **`+1.5` 格** + 建造急迫 I + `14%` 安全建材白名单返还 | 交互距离 **`+2.5` 格** + **`25%`** 白名单建材返还 + 全服每放 32 格有效建材补贴 `+8 CR`（上限 `120 CR/日`） |
| **EEX** | 末地速运 | 维度物流 | 8 末影珍珠 → `+120 CR` | 迅捷 I + 珍珠免摔伤 + 珍珠/烟花节省 | 迅捷 II + 跳跃提升 II + **`35%`** 不消耗末影珍珠与鞘翅烟花 |
| **VAG** | 村民农食 | 农业食品 | 32 小麦 → `+85 CR` | 饥饿消耗 `-35%` + 成熟作物**必定双倍掉落** | 自动缓慢回饱食度 + 动物繁殖 **`40%`** 双胞胎幼崽 |
| **RST** | 红石科技 | 电路附魔 | 16 红石块 → `+110 CR` | 附魔台消耗减免 + 经验获取提升 | 附魔等级消耗 **`-40%`** + 经验获取 **`+65%`** |
| **ETF** | MC-600 指数基金 | 大盘指数 | —（等权跟踪 6 股均价） | 村庄英雄 I + 幸运 I | 全服**黄金时代**：全员享村庄英雄 I + 幸运 I，挖矿/钓鱼/杀怪额外 `+1 CR` |

---

### 四、现实日 K 线、夜间休市、定价引擎与核心数学公式

股市由 **双引擎模型**（系统自主演化 + 玩家/世界/黑市事件冲击）驱动，并与 Minecraft 主世界时间深度同步：

| 节拍类型 | 默认机制 | 配置键（`mc_stock_market-server.toml`） | 核心作用 |
| :--- | :---: | :--- | :--- |
| **盘中实时微波动** | **每 2 秒**（`40 ticks`，仅开市时段） | `live_refresh_ticks` | 平滑更新当日实时现价、最高/最低价，动态绘制今日日 K 线 |
| **日 K 线开盘与收盘** | **1 交易日 = 1 个 MC 主世界日**（`06:00` 开 → `19:00` 收） | `enable_night_market_close` | 早盘敲钟释放隔夜情绪跳空（`±6%`）；晚盘敲钟定格日 K 线、结算到期期权与董事会提案、进入夜间休市（睡觉跳过黑夜立即开盘！） |
| **四大宏观经济周期** | 每 **3~5 个交易日** 轮换 | 内置 | `繁荣期 Boom` / `复苏期 Recovery` / `滞胀期 Stagflation` / `寒冬期 Winter`，动态调节全市场漂移、贷款利率与售货机物价 |

#### 4.1 盘中 2 秒实时微波动公式（`stepIntradayTick`）

$$
\Delta r_{\text{micro}} = \mathrm{clamp}\Big(r_{\text{noise}}^{\mu} + r_{\text{regime}}^{\mu} + r_{\text{rot}}^{\mu} + r_{\text{sent}}^{\mu},\ -0.012,\ +0.012\Big)
$$

$$
P_{t+1} = \max\big(5.0,\ P_t \cdot (1 + \Delta r_{\text{micro}})\big), \qquad S_{t+1} = 0.96 \cdot S_t
$$

- **微随机波动**： $r_{\text{noise}}^{\mu} = \mathrm{clamp}(\mathcal{N}(0,1) \cdot 0.0022 \cdot \sigma_{\text{regime}},\ -0.007,\ +0.007)$
- **微趋势漂移**： $r_{\text{regime}}^{\mu} = 0.08 \cdot \mu_{\text{regime}}$
- **微板块轮动**：热门股 `★` 取 `+0.0014`，冷门股取 `-0.0012`，其余取 `0`
- **微情绪释放**： $r_{\text{sent}}^{\mu} = 0.010 \cdot \tanh(S_t / 60)$

#### 4.2 交易日开/收盘结算公式（`openTradingDay` / `closeTradingDay`）

- **早盘隔夜跳空**：夜间累积的隔夜情绪 $S_{\text{night}}$ 在次日 `06:00`（或睡觉天亮）按 $\Delta_{\text{gap}} = \mathrm{clamp}(0.06 \cdot \tanh(S_{\text{night}} / 55),\ -0.06,\ +0.06)$ 一次性形成跳空开盘价，并开启新一根日 K 线。
- **日线收盘结算**：

$$
\Delta R_{\text{raw}} = r_{\text{noise}} + r_{\text{regime}} + r_{\text{rot}} + r_{\text{sent}} + r_{\text{rev}} + r_{\text{inst}} + r_{\text{macro}}
$$

$$
\Delta R = \mathrm{clamp}\big(\Delta R_{\text{raw}},\ -L,\ +L\big), \qquad P_{\text{close}} = \max\big(5.0,\ P_{\text{open}} \cdot (1 + \Delta R)\big)
$$

| 分量 | 精确公式 | 说明与参数 |
| :--- | :--- | :--- |
| **随机波动** (`r_noise`) | $\mathrm{clamp}(\mathcal{N}(0,1)\cdot 0.015 \cdot \sigma_{\text{regime}},\ -0.045,\ +0.045)$ | 董事会【防御储备】生效期间波动率额外 `-35%` |
| **趋势漂移** (`r_regime`) | $0.75 \times \mu_{\text{regime}}$ | 5 大自主市场状态独立演化 |
| **板块轮动** (`r_rot`) | 热门股 `+0.008` / 冷门股 `-0.007` / 其余 `0` | 机构定期轮换领涨与领跌板块 |
| **情绪冲击** (`r_sent`) | $0.085 \times \tanh(S / 55)$ | 董事会【回购护盘】生效期间负面冲击减免 `30%` |
| **均值回归** (`r_rev`) | $0.010 \times \ln\big(P_{\text{base}}^{\text{eff}} / \max(5.0,\ P_{\text{open}})\big)$ | 基准价默认 `100 CR`，受董事会增发扩产永久估值中枢影响 |
| **机构止盈/抄底** (`r_inst`) | `P > 180` 时取 $-\min(0.028, \frac{P-180}{1600})$；`P < 40` 且非 ST 时取 $+\min(0.025, \frac{40-P}{950})$ | 高位获利回吐、低位抄底托盘 |
| **涨跌停与惯性** | 正常股 `±12%`，`*ST` 股 `±6%` | 收盘后情绪保留 **55%** 惯性： $S_{\text{next}} = 0.55 \cdot S$ |
| **MC-600 ETF** | $P_{\text{ETF}} = \frac{1}{6}\sum_{i=1}^{6} P_i$ | 精确等权追踪 6 大个股实时均价 |

#### 4.3 五大自主趋势状态（`MarketRegime`）概率表

| 趋势状态 | 抽中概率 | 基础漂移 (`μ`) | 波动率乘数 (`σ`) | 行情特征 |
| :--- | :---: | :---: | :---: | :--- |
| `SIDEWAYS`（横盘震荡） | **25%** | `0.000` | `1.00×` | 温和箱体整理 |
| `SLOW_BULL`（慢牛上行） | **25%** | `+0.012` | `1.15×` | 稳健震荡走高 |
| `SLOW_BEAR`（阴跌回调） | **20%** | `-0.012` | `1.15×` | 缓步下探寻底 |
| `CRAZY_BULL`（狂热主升） | **15%** | `+0.028` | `1.45×` | 放量急拉主升浪 |
| `CRASH_PANIC`（恐慌抛售） | **15%** | `-0.026` | `1.50×` | 高波动急杀砸盘 |

#### 4.4 防刷屏机制、自适应人数缩放与温和暴利调节税

1. **多层防作弊过滤器**：精准采集（Silk Touch）挖矿不触发；分维度 LRU 缓存（每维度 512 格）阻止自放自挖；泥土/圆石/木石低级工具合成不触发；铁砧仅检测真实装备修复/附魔合并，纯改名不触发。
2. **60 秒滚动边际递减**：同一玩家对同一只股票在任意 **60 秒（`1200 ticks`）** 内累计情绪绝对值：`0~50` 生效 **100%**，`50~100` 衰减至 **30%**，超过 `100` 为 **0%**。
3. **自适应人数单周期上限（`AdaptiveMode`）**：

| 服务器模式 | 在线人数判定 | 单人单周期情绪上限 | 环境/Boss 事件倍率 (`env`) | AI 宏观新闻间隔 |
| :--- | :---: | :---: | :---: | :---: |
| `SOLO`（单人） | `≤ 1` 人 | `±65.0` | `2.5×` | 每 `6` 周期 |
| `SMALL`（小服） | `2 ~ 5` 人 | `±45.0` | `1.6×` | 每 `8` 周期 |
| `MULTI`（多人） | `≥ 6` 人 | `±30.0` | `1.1×` | 每 `12` 周期 |

4. **温和内幕暴利调节税**：单笔盈利 `≤ 400 CR` **100% 免罚**；仅当单笔卖出盈利 `> 400 CR`、买入在近 `6` 周期内、且自身注入情绪 `≥ 25` 并占全服总情绪 `≥ 80%` 时征收 **25%** 调节税（装备【避险护符】减半）。

---

### 五、哪些游戏行为会影响股市？（完整概率与情绪值明细）

日常生存、商业与暗盘行为均按稀有度分档**概率触发**（夜间休市期间产生的行为情绪会自动记入隔夜情绪池，于次日早盘竞价集中释放！），预估涨跌幅估算公式：

$$
\text{estPct} = 11\% \times \tanh\left(\frac{S_{\text{applied}}}{55}\right)
$$

| 触发档位 | 触发概率 | 具体游戏行为 | 影响标的 | 原始情绪 `ΔS` | 涨跌逻辑 |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **高频日常** | **28%** | 挖掘煤/铜/青金石矿 · 铁/金/下界金矿 · 下界石英矿 | `DSM` | `-2.5` / `-5.5` / `-4.0` | 矿产供给增加压低矿价 |
| **高频日常** | **28%** | 挖掘红石矿 · 破坏红石元件方块 | `RST` | `-6.0` / `-6.0` | 红石供给增加或拆解电路 |
| **高频日常** | **28%** | 收割成熟作物 · 食用普通食物 · 骨粉催熟（22%） | `VAG` | `-3.5` / `+6.0` / `+2.5` | 农产供给与食品/化肥需求 |
| **高频日常** | **28%** | 放置有效建筑方块 · 破坏石砖/砖/玻璃 · 砍伐自然原木（25%） | `BKC` | `+2.5` / `-2.0` / `-3.0` | 基建开工、拆迁与木材供给 |
| **高频日常** | **28%** | 击杀普通怪物 · 盾牌格挡攻击（25%） | `IGS` | `-4.0` / `+3.5` | 治安改善 vs 遇袭防御需求 |
| **高频日常** | **30%** | 铺设铁轨/动力铁轨 · 投掷风弹/末影珍珠/鞘翅烟花（35%~50%） | `EEX` | `+4.5` / `+2.0~+5.5` | 陆运基建与低空速运耗材需求 |
| **商贸联动** | **35%~65%** | 村民交易（35%）· 售货机买卖（45%）· 手持网购下单/退单（65%/55%） | `VAG`/`BKC`/`EEX`/对应股 | `±3.0 ~ ±11.0` | 商贸消费、快递旺季爆仓或退单波动（双向概率） |
| **中频进阶** | **50%** | 挖掘绿宝石矿 · 熔炉冶炼金属锭 · 铁砧真实修复/合并 | `DSM` | `-8.0` / `+2.5×量` / `+15.0` | 稀矿供给与金属加工消耗 |
| **中频进阶** | **50%** | 放置/合成红石元件、1.21 合成器 (`crafter`)、铜灯 (`copper_bulb`) | `RST` | `+8.0` / `+12.0` | 自动化装机与科技硬件订单 |
| **中频进阶** | **50%** | 合成铁/钻/合金工具护甲或 1.21 重锤 (`mace`) | `DSM` + `IGS` | `+10/+22/+50`（`IGS` 为 `0.45×`） | 金属原料消耗与装备采购双利好 |
| **中频进阶** | **50%** | 酿造完成药水 / 饮用药水 · 钓鱼 · 高级食物 · 宰杀牲畜 | `RST` / `VAG` | `+7.0/+4.0` · `+12/+14/-6.5` | 炼金制药研发与高端餐饮/肉类供给 |
| **中频进阶** | **50%** | 击杀末影人/潜影贝 · 击杀 1.21 旋风人 (`breeze`)/沼骸 (`bogged`) | `EEX` / `IGS` | `-7.5` / `+9.0` | 维度物流耗材供给 vs 试炼大厅高危安保 |
| **黑市暗盘** | **55%~70%** | 购买黑市 5 类暗盘商品（财报草稿/豁免函/空投证/狙击令/尘封证） | 对应板块 / `EEX` / 全市场 | 双向 `±8.0 ~ ±22.0` | 午夜地下大单引发暗盘异动与情绪震荡 |
| **稀有高值** | **58%** | 挖钻石矿 / 远古残骸 · 放潜影盒 · 附魔台 · 动物繁殖 · 跨维度传送 | 对应板块 | `-20/-40` · `+20` · `+18/+38` · `+16` · `+30` | 顶级矿产供给与高端物流/研发爆发 |
| **稀有高值** | **58%** | 苦力怕爆炸 · TNT 爆破 · 触发不死图腾（60%） | `IGS` / `BKC` | `+25/+12` · `+38` · `+18.0` | 灾害赔付、灾后重建与濒死险情 |
| **全服大事** | **78%** | 放置信标 / 潮涌核心 · 睡觉跳夜 · 玩家阵亡 · 击杀末影龙 / 凋灵 / 监守者 | `DSM`/`IGS`/`EEX` | `±28 ~ ±130×env` | 里程碑工程、大盘恐慌与世界级 Boss 战 |
| **商业合同** | **100%** | **企业实物供货订单**（每只股票每人每日限 2 单） | 对应个股 | **`+45.0`**（必触发） | 交付实物赚 `80~120 CR` 并强力拉升股价与财报分 |

> **自然世界与外汇联动**：入夜 `VAG +15×env` · 下雨 `VAG +6.0` · 满月 `IGS +20×env` · 新月 `IGS -15×env` · 村庄袭击 `IGS +45×env` · 雷暴 `RST -10×env` · 央行存入钻石每颗对 `DSM` 注入 `-2.0`，存入绿宝石每颗对 `VAG` 注入 `+0.2`。

---

### 六、央行外汇（AMM）、杠杆爆仓、段位、贷款、财报、熔断与红石传感公式

#### 6.1 央行外汇 AMM 指数定价与阶梯滑点

外汇池维护失衡度 `I`（存入令 `I` 上升、汇率走低；取出令 `I` 下降、汇率走高）：

$$
\text{Spot}(I) = \mathrm{clamp}\!\left(R_{\text{base}} \cdot \exp\!\left(-k \cdot \frac{I}{\text{Scale}}\right),\ R_{\min},\ R_{\max}\right)
$$

- **逐颗中点阶梯滑点**：每颗按中点 `I ± 0.5` 计价，严格无套利；超出每日软上限后冲击翻倍（`2k`）并加收 **5%** 超限税。

| 货币对 | 实物锚定 | 基准价 | 区间 `[Min, Max]` | 冲击系数 `k` | 池深度 `Scale` | 存入/取出费率 | 默认每日软上限 |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`EMR/CR`** | 绿宝石 | `10 CR` | `[4, 22]` | `0.32` | `256` | `1.2%` / `1.5%` | `128` |
| **`DIA/CR`** | 钻石 | `100 CR` | `[50, 240]` | `0.28` | `64` | `1.0%` / `1.2%` | `32` |
| **`NET/CR`** | 下界合金锭 | `800 CR` | `[450, 1650]` | `0.25` | `16` | `1.0%` / `1.5%` | `8` |

#### 6.2 税费、杠杆 85% 强平、段位成长与商业贷款

- **交易税费**：现货买入 `0.3%`，卖出 `0.8% × 段位折扣`（FIFO）；外汇杠杆开/平仓费 `0.2%`；装备【黄金算盘】全部手续费（含一键全平与期权）**-30%**。
- **保证金与 85% 在线强平**： $\text{Margin} = (P_{\text{entry}} \cdot Q) / \text{Leverage}$ ；浮亏达保证金 **85%** 时仅对在线玩家强平（离线严格保护），负权益自动转入强制债务。
- **商业贷款与防藏产清缴**：默认 7 个 MC 日期限，正常日息 `2%` / 逾期日息 `5%`（随宏观周期浮动）；逾期将按序执行 **① 追缴待派送网购与杠杆/外汇合约 → ② 扣 CR 余额 → ③ 强平持股 → ④ 保底回收价清包抵债（便携终端与网购终端永久豁免）** 并召唤可交互战斗的铁傀儡催收员。

| 段位 | 称号 | 累计已实现净盈利 | 银行信贷额度 | 最大挂单数 | 卖出印花税 | 最大杠杆 | 专属解锁 |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| Lv.0 | 股市新手 | `0 CR` | `1,000 CR` | `3` | `100%` | `2x`（支持做空） | 基础 K 线、期权与全大厅 |
| Lv.1 | 短线游资 | `5,000 CR` | `3,000 CR` | `5` | `90%` | `3x` | 进阶杠杆与更高挂单上限 |
| Lv.2 | 华尔街之狼 | `25,000 CR` | `10,000 CR` | `8` | `80%` | `5x` | 解锁 K 线 **MA5** 均线 |
| Lv.3 | 资本巨鳄 | `100,000 CR` | `30,000 CR` | `12` | `70%` | `5x` | 解锁 **MA5 + MA10** 双均线 |
| Lv.4 | 股神巴菲特 | `500,000 CR` | `100,000 CR` | 无上限 | `50%` | `5x` | 全服上线尊享播报 |

#### 6.3 财报季跳空、分红、熔断、ST 破产与红石传感器公式

- **每周财报跳空**（每 7 个 MC 日）：

$$
\text{Gap} = \mathrm{clamp}\!\left(0.08 \times \frac{E_{\text{actual}} - E_{\text{expected}}}{\max(50,\ |E_{\text{expected}}| + 50)},\ -0.12,\ +0.12\right)
$$

- **每周现金分红**：个股 **1.5%**，MC-600 ETF **1.7%**；董事会通过特别现金分红时额外派发 **2.5%**。
- **全市场熔断**：单周期 `≥ 3` 只个股跌幅 `≤ -10%` 或 ETF 跌幅 `≤ -7.5%` → 暂停交易 `3` 周期。
- **ST 与破产重组**：连续 `10` 周期 `< 10 CR` 戴帽 `*ST`（涨跌停 `±6%`）；`*ST` 下连续 `10` 周期 `< 6 CR` 触发破产重组——按现价结算**全部多单与盈利做空合约**并清退到期期权，随后以 `100 CR` 重新上市。
- **LED 大屏红石比较器输出**： $\text{Analog} = \mathrm{clamp}\big(\mathrm{round}(\frac{P - 0.5 P_{\text{base}}}{1.5 P_{\text{base}}} \times 15),\ 0,\ 15\big)$
- **股市红石传感器 4 模式输出**：

| 模式 | 红石强度（`0–15`） | 典型自动化玩法 |
| :--- | :--- | :--- |
| `ABOVE`（高于阈值） | `price >= threshold` 输出 `15`，否则 `0` | 股价达标自动敲钟、放烟花、开金库门 |
| `BELOW`（低于阈值） | `price <= threshold` 输出 `15`，否则 `0` | 跌破预警线点亮红石灯拉响警报 |
| `CHANGE_ANALOG`（涨跌模拟） | `[-12%, +12%]` 线性映射至 `0..15`（`0% → 8`） | 驱动红石灯条/音符盒实时展示当日涨跌强弱 |
| `MARKET_STATUS`（市场状态） | 正常开市 `0` / 夜间休市 `5` / 寒冬 `10` / 熔断 `15` | 休市自动锁交易大厅铁门、熔断开启全基地红灯 |

---

### 七、多语言支持、指令大全、体验地图与安装构建

- **四套原生本地化语言（共 843 条 100% 键位对齐）**：`zh_cn`（简体中文）· `zh_tw`（繁體中文-台灣）· `zh_hk`（繁體中文-香港 / 地道粵語）· `en_us`（English），并内置 **22 项原版进度成就**。
- **玩家指令**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock pos` · `/stock board` · `/stock relics` · `/stock daily` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **管理员指令**：`/stock admin open|close` · `/stock admin board <代码>` · `/stock admin setdirector <玩家> <代码>` · `/stock admin step <N>` · `/stock admin setprice|sentiment|limit|news|st|breaker|earnings|macro|vendrefresh|deliver|blackmarket|fx|debt|give|rank|reset`
- **官方全功能体验地图**：配套提供极简整齐 7 分区实机存档 `MC_Stock_Market_TestCampus_v2.0.0.zip`（自然昼夜循环、涵盖红石传感器电路、董事会/期权、1×2 售货机、黑市、催收安保围栏与试运行雕像展示区）。
- **安装与源码构建**：安装 **Minecraft `1.21.1`** + **NeoForge `21.1+`**（Java 21），从 Releases 下载 `mc_stock_market-2.0.0.jar` 放入 `mods/` 目录；运行全部 42 项单元测试与构建：
  ```bash
  ./gradlew clean test build
  ```

---

## License

MIT License — Copyright (c) 2026–2027 **Leif Wong**.
