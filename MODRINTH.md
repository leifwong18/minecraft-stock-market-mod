# MC Stock Market

**Dynamic Stock Market & Financial Ecosystem Mod for Minecraft `1.21.1` (NeoForge)**

> **Requirements**: Minecraft `1.21.1` · NeoForge `21.1+` · Java `21` · Required on **both Client & Server**  
> **Languages**: [English](#english) · [繁體中文 (台灣)](#繁體中文-台灣) · [粵語 (繁體中文-香港)](#粵語-繁體中文-香港)

---

## English

**MC Stock Market** is a complete dynamic financial ecosystem mod for **Minecraft `1.21.1` (NeoForge)**. It introduces a Credit (`CR`)-driven Stock Exchange with 6 industry-sector companies & the MC-600 Index ETF, a Central Bank AMM FX Liquidity Pool, Commercial Bank loans & Iron Golem debt collectors, a 2D multi-block Wall LED redstone screen, physical paper Stock Certificates, Securities Broker villagers, and a dual-engine quantitative pricing system—your everyday mining, building, trading, combat, enchanting, and supply deliveries probabilistically move the market, while shareholder perks and bull/bear cycles tangibly feed back into vanilla survival.

### Table of Contents (English)
- [1. Items, Blocks, Crafting Recipes & NPC](#1-items-blocks-crafting-recipes--npc)
- [2. Four Dedicated Financial Halls & Core Gameplay](#2-four-dedicated-financial-halls--core-gameplay)
- [3. Listed Companies, ETF & Survival Feedback Perks](#3-listed-companies-etf--survival-feedback-perks)
- [4. Pricing Engine & Core Mathematical Formulas](#4-pricing-engine--core-mathematical-formulas)
- [5. What Gameplay Actions Move the Market? (Exact Probabilities & Sentiment)](#5-what-gameplay-actions-move-the-market-exact-probabilities--sentiment)
- [6. Central Bank FX (AMM), Margin Liquidation, Ranks, Loans, Earnings & Breakers](#6-central-bank-fx-amm-margin-liquidation-ranks-loans-earnings--breakers)
- [7. Languages, Commands, Installation & Building](#7-languages-commands-installation--building)

---

### 1. Items, Blocks, Crafting Recipes & NPC

Includes 11 original 16×16 Minecraft pixel-art textures, with full survival crafting support:

| Item / Block | Crafting Recipe | Purpose & Interaction |
| :--- | :--- | :--- |
| **Portable Stock Terminal** (`stock_phone`) | 5× Iron Ingot + 1× Glass Pane + 1× Redstone + 1× Emerald | Right-Click anywhere to open the trading halls; **permanently exempt from overdue loan inventory seizure**. |
| **Stock Terminal Block** (`stock_terminal`) | 6× Iron Block + 1× Glass + 1× Stock Phone + 1× Redstone Block | Place in your base to open the exchange; doubles as the **workstation for Securities Broker villagers**. |
| **Wall LED Market Board** (`stock_led_board`) | 5× Iron Ingot + 1× Glowstone Dust + 2× Redstone + 1× Redstone Comparator (yields `2`) | Seamlessly tiles up to **`6×4`** fullbright OLED dark-glass walls (`96`-block view distance). **Right-Click**: cycles 3 live modes across the entire wall (Market Overview w/ mini sparklines · Single-Stock 3D K-Line w/ redstone alert line · Central Bank FX Wall); **Shift+Right-Click**: cycles focused ticker; **Redstone Dust**: cycles redstone alert mode (`OFF / BELOW -10% / ABOVE +10% / LIMIT`, power-15 signal + comparator analog output); placing another LED panel expands seamlessly and inherits neighbor settings. |
| **Physical Stock Certificate** (`stock_certificate`) | Withdrawn via Exchange `[Supply & Perks]` or `/stock cert withdraw` | **Blank Cert**: Right-Click opens `[Supply & Perks]`; **Shift+Right-Click** consumes 1 blank cert to quick-issue 1 share of your largest holding.<br>**Issued Cert** (glowing foil): display in Item Frames or trade face-to-face; drops on death; Right-Click to redeem into your account. |
| **MC Stock Play Guide** (`stock_guide_book`) | Auto-granted on first join (or craft 1× Book + 1× Emerald) | 10-chapter interactive multilingual handbook covering all rules, probabilities, and controls with scroll-wheel & `←/→` navigation. |
| **Securities Broker Villager** (Profession NPC) | Place a `Stock Terminal` near an unemployed villager | **Right-Click**: balanced Tier 1–5 trades (books, spyglass, Bottle o' Enchanting, golden apples, fireworks).<br>**Shift+Empty-Hand Right-Click**: opens Central Bank FX Hall.<br>**Shift+3 Emeralds Right-Click**: buys a **75%-accurate Insider Tip**! |

---

### 2. Four Dedicated Financial Halls & Core Gameplay

Crisp, blur-free Minecraft-native UI with top tabs to switch halls instantly, `E`/`ESC` quick close, and top green/red live status banners for every order, swap, or loan action:

1. **Stock Exchange**
   - **`[Trade]`**: 40-bar compact OHLC candlesticks (Lv.2+ unlocks MA5, Lv.3+ unlocks MA10), pulsing live quotes, and AI macro news ticker; streamlined `Custom Quantity + MAX` desk supporting **Long / Short** and **Spot 1x / 2x / 3x / 5x** leverage (**T+0 instant settlement**, Lv.0 rookie shorting enabled).
   - **`[Orders]`**: **Take-Profit** and **Stop-Loss** limit sell orders that execute automatically even while offline, with an offline execution summary on next login.
   - **`[Supply & Perks]`**: Daily **Corporate Physical Supply Orders**, Major Shareholder perk status, and Stock Certificate withdrawal.
   - **`[Log]`**: Last 20 trades across spot, shorts, FX, dividends, and supply deliveries.
2. **Central Bank FX Hall**
   - **`[Physical Swap]`**: Two-way AMM stepped-slippage swaps between **Emeralds (`EMR/CR`), Diamonds (`DIA/CR`), and Netherite Ingots (`NET/CR`)** and `CR`.
   - **`[FX Contracts]`**: Open `CR`-settled **Long / Short** leveraged FX positions (up to `5x`).
3. **Commercial Bank Loans**
   - Credit rank profile, credit limit, principal & daily interest, due countdown, custom borrow/repay, strict overdue liquidation order, and Iron Golem Debt Collectors.
4. **My Positions Hall**
   - Full-width portfolio overview managing all **spot shares**, **leveraged/short stock positions**, and **FX contracts** with live cost basis, margin, unrealized PnL, and one-click close/close-all.

> **Starter Pack**: Every new player starts with **200 CR** and the auto-granted Play Guide Book; full CLI support via `/stock list`, `/stock my`, `/stock rank`, etc.

---

### 3. Listed Companies, ETF & Survival Feedback Perks

**Major Shareholder Qualification** (no overdue loan, either condition met): `Unlocked Shares ≥ 20` OR `Unlocked Shares × Current Price ≥ 2,000 CR`.

> All Major Shareholder perks, Super-Bull bonuses, and Corporate Supply Orders trigger **100% reliably** (never gated by random impact rolls).

| Ticker | Company | Sector | Corporate Supply Order (100% `+45`, max 2/day) | Base Major Shareholder Perks | Super-Bull Tier-2 (`≥ 140 CR` / ETF `≥ 135 CR`) |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | Deepslate Mining | Mining & Metallurgy | 32 Iron Ingots → `+95 CR` | Haste I (`Y < 0` → Haste II) + `30%` chance for `+4` bonus mining XP | Haste II + bonus ore drops (`50%` major / `25%` server-wide) + bonus smelting XP (`≤ 65 CR`: `5%` brief underground Mining Fatigue for non-holders) |
| **IGS** | Iron Golem Security | Defense & Security | 32 Arrows → `+100 CR` | Resistance I + 18-block Iron Golem protection + `+2 CR` mob bounty + `< 30%` HP emergency shield (Absorption III + Resistance II, 90s CD) | Periodic Absorption I + mob bounty raised to `+5 CR` |
| **BKC** | Block Construction | Infrastructure | 64 Stone Bricks → `+80 CR` | Native 1.21.1 `BLOCK_INTERACTION_RANGE` **`+1.5`** blocks + build Haste I + `14%` block rebate | Reach boosted to **`+2.5`** blocks + **`25%`** block rebate + **`+8 CR`** subsidy every 32 blocks placed |
| **EEX** | End Express | Dimensional Freight | 8 Ender Pearls → `+120 CR` | Speed I + zero Ender Pearl fall damage + pearl/firework savings | Speed II + Jump Boost II + **`35%`** chance to conserve Ender Pearls & Elytra fireworks |
| **VAG** | Villager AgriFood | Farming & Food | 32 Wheat → `+85 CR` | `35%` reduced hunger exhaustion + **guaranteed 2× mature crop drops** | Passive hunger regeneration + **`40%`** chance to spawn twin baby animals |
| **RST** | Redstone Tech | Tech & Enchanting | 16 Blocks of Redstone → `+110 CR` | Lower enchanting cost + bonus XP | **`-40%`** enchanting level cost + **`+65%`** bonus XP |
| **ETF** | MC-600 Index ETF | Broad Index | — (equal-weighted avg of 6 stocks) | Hero of the Village I + Luck I | **Server Golden Age**: Hero of the Village I + Luck I for all, plus `+1 CR` bonus on mining/fishing/mob kills |

> **World Feedback Touches**: Realizing `≥ 300 CR` profit on a single trade or ranking up launches celebratory fireworks and awards `+15` XP; margin liquidation triggers thunder and 10s of Weakness I.

---

### 4. Pricing Engine & Core Mathematical Formulas

The market runs on a **Dual-Engine Model** (Autonomous System Dynamics + Probabilistic World/Player Impacts) driven by two clocks:

| Clock | Default Interval | Config Key (`mc_stock_market-server.toml`) | Role |
| :--- | :---: | :--- | :--- |
| **Live Micro-Tick** | **2s** (`40 ticks`) | `live_refresh_ticks` | Smoothly updates live quotes and stretches the rightmost forming candle |
| **K-Line Close (Cycle)** | **15s** (`300 ticks`) | `kline_candle_ticks` | Closes 1 OHLC candle, settles orders, liquidations, news, and sector rotation |
| **Pre-Seeded History** | **24 bars** on day 0 | Built-in | Charts look rich from second one, compactly displaying the latest 40 bars |

#### 4.1 2-Second Live Micro-Tick Formula (`stepMicroTick`)

```text
Δr_micro = clamp(r_noise(μ) + r_regime(μ) + r_rot(μ) + r_sent(μ), -0.012, +0.012)
```

```text
P(t+1) = max(5.0, P(t) × (1 + Δr_micro)),   |   S(t+1) = 0.96 × S(t)
```

- **Micro-noise**: `r_noise(μ) = clamp(N(0, 1) × 0.0022 × σ_regime, -0.007, +0.007)`
- **Micro-drift**: `r_regime(μ) = 0.08 × μ_regime`
- **Micro-rotation**: `+0.0014` (Hot `★`), `-0.0012` (Cold), else `0`
- **Micro-sentiment**: `r_sent(μ) = 0.010 × tanh(S(t) / 60)`

#### 4.2 15-Second K-Line Candle Settlement Formula (`stepCycle`)

```text
ΔR_raw = r_noise + r_regime + r_rot + r_sent + r_rev + r_inst
```

```text
ΔR = clamp(ΔR_raw, -L, +L),   |   P_close = max(5.0, P_open × (1 + ΔR))
```

| Component | Exact Formula | Parameters & Behavior |
| :--- | :--- | :--- |
| **Stochastic Noise** (`r_noise`) | `clamp(N(0, 1)× 0.015 × σ_regime, -0.045, +0.045)` | Scaled by the stock's current regime volatility multiplier |
| **Regime Drift** (`r_regime`) | `0.75 × μ_regime` | Independently re-rolled every `10–18` candles |
| **Sector Rotation** (`r_rot`) | Hot `+0.008` / Cold `-0.007` / Others `0` | Institutional capital rotates 1 Hot (`★`) & 1 Cold stock every `10–16` candles (`2.5–4 min`) |
| **Sentiment Shock** (`r_sent`) | `0.085 × tanh(S / 55)` | Smooth nonlinear response to accumulated player/world sentiment |
| **Mean Reversion** (`r_rev`) | `0.010 × ln(P_base / max(5.0, P_open))` | Gentle long-run anchor toward `100 CR` |
| **Institutional Rebalance** (`r_inst`) | If `P > 180`: `-min(0.028, (P - 180) / 1600)`; if `P < 40` (non-ST): `+min(0.025, (40 - P) / 950)` | Profit-taking above 180 CR; bargain dip-buying below 40 CR |
| **Limit Cap & Inertia** | Normal `±12%`, `*ST` `±6%` | Retains **55%** sentiment inertia: `S_next = 0.55 × S` |
| **MC-600 ETF** | `P_ETF = (P₁ + P₂ + P₃ + P₄ + P₅ + P₆) / 6` | Exact equal-weighted index of all 6 sector leaders |

#### 4.3 Autonomous Market Regimes (`MarketRegime`)

| Regime | Probability | Base Drift (`μ`) | Volatility Multiplier (`σ`) | Behavior |
| :--- | :---: | :---: | :---: | :--- |
| `SIDEWAYS` | **25%** | `0.000` | `1.00×` | Range-bound consolidation |
| `SLOW_BULL` | **25%** | `+0.012` | `1.15×` | Steady upward trend |
| `SLOW_BEAR` | **20%** | `-0.012` | `1.15×` | Gradual downward pullback |
| `CRAZY_BULL` | **15%** | `+0.028` | `1.45×` | High-momentum breakout rally |
| `CRASH_PANIC` | **15%** | `-0.026` | `1.50×` | Volatile panic sell-off |

#### 4.4 Anti-Exploit Decay, Adaptive Scaling & Gentle SEC Windfall Tax

1. **Anti-Exploit Guards**: **Silk Touch** ore mining is ignored; a **512-block LRU cache** blocks place-and-break loops; Dirt, Cobblestone, Coarse Dirt, Netherrack, and replaceable plants do not trigger building sentiment.
2. **60-Second Rolling Diminishing Returns**: Per player, per stock within any **60s (`1200 ticks`)** window: cumulative magnitude `0–50` applies at **100%**, `50–100` decays to **30%**, and `> 100` applies at **0%**.
3. **Adaptive Player-Count Scaling (`AdaptiveMode`)**:

| Mode | Online Players | Per-Player Cycle Cap | World/Boss Multiplier (`env`) | AI Macro News Interval |
| :--- | :---: | :---: | :---: | :---: |
| `SOLO` | `≤ 1` | `±65.0` | `2.5×` | Every `6` candles |
| `SMALL` | `2 ~ 5` | `±45.0` | `1.6×` | Every `8` candles |
| `MULTI` | `≥ 6` | `±30.0` | `1.1×` | Every `12` candles |

4. **Gentle SEC Windfall Tax**: Normal profits (`≤ 400 CR`) are **100% penalty-free**. Only extreme single-player self-pumped sales (`realizedPnl > 400 CR`, bought within `6` candles, self-sentiment `≥ 25` and `≥ 80%` of total stock sentiment) pay a mild **25%** adjustment tax.

---

### 5. What Gameplay Actions Move the Market? (Exact Probabilities & Sentiment)

Survival actions roll by rarity tier. When a roll hits, an ActionBar `[Market Link]` notice displays the estimated swing:

```text
estPct = 11\% × tanh(S_applied / 55)
```

| Tier | Probability | Exact Survival Action | Target Stock | Raw Sentiment `ΔS` | Economic Logic |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **High-Freq** | **28%** | Mining Coal / Copper / Lapis Ore (incl. Deepslate) | `DSM` | `-2.5` | Increased ore supply softens price |
| **High-Freq** | **28%** | Mining Iron / Gold / Nether Gold Ore | `DSM` | `-5.5` | Increased metal supply softens price |
| **High-Freq** | **28%** | Mining Redstone Ore (incl. Deepslate) | `RST` | `-6.0` | Raw redstone oversupply |
| **High-Freq** | **28%** | Harvesting mature crops (Wheat/Carrots/Potatoes/Beetroot) | `VAG` | `-3.5` | Bumper harvest lowers crop price |
| **High-Freq** | **28%** | Eating basic food | `VAG` | `+6.0` | Food consumption boosts demand |
| **High-Freq** | **28%** | Placing building blocks (excl. Dirt/Cobblestone/Netherrack) | `BKC` | `+2.5` | Active construction boosts materials |
| **High-Freq** | **28%** | Breaking Stone Bricks / Bricks / Glass | `BKC` | `-2.0` | Demolition returns material supply |
| **High-Freq** | **28%** | Breaking Redstone component blocks | `RST` | `-6.0` | Circuit teardown lowers demand |
| **High-Freq** | **28%** | Killing regular hostile mobs | `IGS` | `-4.0` | Safer world lowers security demand |
| **Trade** | **35%** | Completing any Villager trade | `VAG` / `BKC` | `+4.0` / `+3.0` | Active village commerce lifts both |
| **Mid-Tier** | **50%** | Mining Emerald Ore (incl. Deepslate) | `DSM` | `-8.0` | Rare ore supply increase |
| **Mid-Tier** | **50%** | Placing Redstone blocks (Repeater/Comparator/Piston/Hopper/Observer/etc.) | `RST` | `+8.0` | Automation buildout boosts tech |
| **Mid-Tier** | **50%** | Crafting Tools / Armor / Shield (Standard / Diamond / Netherite) | `DSM` + `IGS` | `+10/+22/+50` (`IGS`: `0.45×`) | Metal consumption + defense demand |
| **Mid-Tier** | **50%** | Crafting Redstone components (Repeater/Piston/Crafter/Redstone Block/etc.) | `RST` | `+12.0` | Hardware manufacturing orders |
| **Mid-Tier** | **50%** | Crafting Stone Bricks / Bricks / Scaffolding / Glass | `BKC` | `+7.0` | Strong construction material sales |
| **Mid-Tier** | **50%** | Repairing or combining gear on an Anvil | `DSM` | `+15.0` | Metal upkeep boosts mining demand |
| **Mid-Tier** | **50%** | Smelting Iron / Gold / Copper Ingots or Netherite Scrap | `DSM` | `+2.5 × count` (cap `+35`) | Refining activity lifts metal demand |
| **Mid-Tier** | **50%** | Catching an item while fishing | `VAG` | `+12.0` | Active fishery & food economy |
| **Mid-Tier** | **50%** | Eating gourmet food (Golden Carrot/Steak/Porkchop/Golden Apple/Pumpkin Pie) | `VAG` | `+14.0` | Premium food demand |
| **Mid-Tier** | **50%** | Slaughtering livestock animals | `VAG` | `-6.5` | Meat supply surge |
| **Mid-Tier** | **50%** | Killing Endermen / Shulkers | `EEX` | `-7.5` | Pearl/shell supply eases logistics premiums |
| **Rare** | **58%** | Mining Diamond Ore (incl. Deepslate) | `DSM` | `-20.0` | High-value gem supply shock |
| **Rare** | **58%** | Mining Ancient Debris | `DSM` | `-40.0` | Top-tier ore supply shock |
| **Rare** | **58%** | Placing a Shulker Box | `EEX` | `+20.0` | Premium logistics & storage demand |
| **Rare** | **58%** | Enchanting at an Enchanting Table (total level `< 4` / `≥ 4`) | `RST` | `+18.0` / `+38.0` | Arcane R&D surge |
| **Rare** | **58%** | Breeding baby animals | `VAG` | `+16.0` | Ranch expansion boosts AgriFood |
| **Rare** | **58%** | Changing dimensions (Overworld ↔ Nether ↔ End) | `EEX` | `+30.0` | Cross-dimensional freight traffic |
| **Rare** | **58%** | Creeper explosion | `IGS` + `BKC` | `+25×env` / `+12×env` | Security panic + reconstruction boom |
| **Rare** | **58%** | Primed TNT explosion | `BKC` | `+38×env` | Demolition & civil engineering boom |
| **Milestone** | **78%** | Placing a Beacon | `DSM` | `+65.0` | Massive metal pyramid demand |
| **Milestone** | **78%** | Sleeping through the night | `IGS` | `-28.0` | Peaceful nights reduce security fear |
| **Milestone** | **78%** | Player killed by a hostile mob | `IGS` | `+45×env` | Panic drives security spending |
| **Milestone** | **78%** | Player fall death / Nether or End death | `EEX` | `-35×env` / `-55×env` | Transit accidents hit End Express |
| **Milestone** | **78%** | Slaying the Ender Dragon | `EEX` + `IGS` | `+130×env` / `-75×env` | End trade routes open; threat collapses |
| **Milestone** | **78%** | Slaying the Wither or Warden | `IGS` + `DSM` | `-80×env` / `+45×env` | Major threat cleared; deep mines reopen |
| **Contract** | **100%** | **Corporate Physical Supply Orders** (max 2/stock/day) | Target Stock | **`+45.0`** (guaranteed) | Deliver real survival items for `80–120 CR` + strong price & earnings pump |

> **World Environment & FX Cross-Linkage**: Nightfall `VAG +15×env` · Full Moon `IGS +20×env` · New Moon `IGS -15×env` · Village Raid `IGS +45×env` · Thunderstorm `RST -10×env` · Low building (`< 20` blocks/cycle while online) `BKC -8.0` · Depositing **Diamonds** into FX applies `-2.0/gem` to `DSM`; depositing **Emeralds** applies `+0.2/gem` to `VAG`.

---

### 6. Central Bank FX (AMM), Margin Liquidation, Ranks, Loans, Earnings & Breakers

#### 6.1 Central Bank FX AMM Exponential Curve & Stepped Slippage

Each pool tracks imbalance `I` (depositing gems raises `I` and lowers the rate; withdrawing gems lowers `I` and raises the rate):

```text
Spot(I) = clamp(R_base × exp(-k × I / Scale), R_min, R_max)
```

- **Per-Unit Midpoint Slippage**: Each deposited unit integrates at `I + 0.5` (minus deposit fee & over-cap tax) and each withdrawn unit at `I - 0.5` (plus withdraw fee), guaranteeing immediate round-trips are strictly loss-making.
- **Daily Soft Cap & Cycle Settlement**: Exceeding the daily soft cap doubles impact (`2k` when `I ≥ 0`) and adds a **5%** surcharge. Every 15s, `I_next = 0.92 × I + Δ_safeHaven + Δ_sector + Δ_noise` (market crashes/breakers trigger safe-haven diamond demand `-6 to -14`; `EMR/CR` links with `VAG`, `DIA/CR` with `DSM`, and `NET/CR` with `RST`).

| Pair | Physical Gem | Base Rate | Range `[Min, Max]` | Impact `k` | Depth `Scale` | Deposit / Withdraw Fee | Default Daily Soft Cap |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`EMR/CR`** | Emerald | `10 CR` | `[4, 22]` | `0.32` | `256` | `1.2%` / `1.5%` | `192` (config default `128`) |
| **`DIA/CR`** | Diamond | `100 CR` | `[50, 240]` | `0.28` | `64` | `1.0%` / `1.2%` | `48` (config default `32`) |
| **`NET/CR`** | Netherite Ingot | `800 CR` | `[450, 1650]` | `0.25` | `16` | `1.0%` / `1.5%` | `12` (config default `8`) |

#### 6.2 Taxes, 85% Online Liquidation, Trader Ranks & Commercial Loans

- **Fees**: Spot buy `0.3%`, sell `0.8% × Rank Multiplier` (FIFO cost basis); FX contract open/close fee `0.2%` of notional.
- **Margin & 85% Liquidation**: `Margin = (P_entry × Q) / Leverage`; online-only forced liquidation triggers when `PnL ≤ -0.85 × Margin` (strict offline protection), rolling negative equity into 1-day grace forced debt.
- **Commercial Loans**: 7 MC-day term, **2%** daily interest (**5%** overdue); online overdue enforcement seizes **① CR Balance → ② Stocks → ③ Inventory & Equipment (`stock_phone` permanently exempt)**, spawning Iron Golem Debt Collectors every half-day once overdue `≥ 1` day.

| Rank | Title | Cumulative Realized Profit | Credit Limit | Max Active Orders | Sell Stamp Tax | Max Leverage | Unlocks |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| Lv.0 | Rookie Trader | `0 CR` | `1,000 CR` | `3` | `100%` | `2x` (Shorting enabled) | Base K-Line & All Halls |
| Lv.1 | Day Trader | `5,000 CR` | `3,000 CR` | `5` | `90%` | `3x` | Higher leverage & order slots |
| Lv.2 | Wall St. Wolf | `25,000 CR` | `10,000 CR` | `8` | `80%` | `5x` | Unlocks **MA5** moving average |
| Lv.3 | Capital Whale | `100,000 CR` | `30,000 CR` | `12` | `70%` | `5x` | Unlocks **MA5 + MA10** |
| Lv.4 | Oracle of MC | `500,000 CR` | `100,000 CR` | Unlimited | `50%` | `5x` | VIP server-wide login broadcast |

#### 6.3 Weekly Earnings Gap, Dividends, Breakers, ST Restructuring & LED Comparator

- **Weekly Earnings Gap** (every 7 MC days):

```text
Gap = clamp(0.08 × (E_actual - E_expected) / max(50, |E_expected| + 50), -0.12, +0.12)
```

- **Weekly Cash Dividends**: Automatically paid by market value—**1.5%** for individual stocks and **1.7%** for MC-600 ETF.
- **Circuit Breaker**: `≥ 3` stocks drop `≤ -10%` OR ETF drops `≤ -7.5%` in a single cycle → trading halts for `3` cycles.
- **ST & Bankruptcy Restructuring**: `10` consecutive cycles `< 10 CR` tags `*ST` (`±6%` limit; clears at `≥ 15 CR`); `10` consecutive `*ST` cycles `< 6 CR` triggers bankruptcy restructuring (50% liquidation payout & relist at `100 CR`).
- **LED Board Comparator Analog Output**:

```text
Analog = clamp(round((P - 0.5 × P_base) / (1.5 × P_base) × 15), 0, 15)
```

---

### 7. Languages, Commands, Installation & Building

- **4 Native Languages**:
  - `en_us` — **English**
  - `zh_cn` — **Simplified Chinese**
  - `zh_tw` — **Traditional Chinese (Taiwan)**
  - `zh_hk` — **Traditional Chinese (Hong Kong) / Authentic Cantonese** (select **繁體中文 (香港特別行政區)** in Minecraft!)
- **Player Commands**: `/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy <code> <qty> [leverage]` · `/stock sell <code> <qty>` · `/stock short <code> <qty> [leverage]` · `/stock cover <code>` · `/stock order <takeprofit|stoploss> <code> <target> <qty>` · `/stock loan <borrow|repay|status> [amount]` · `/stock deposit|withdraw <emerald|diamond|netherite> <qty>` · `/stock cert <withdraw|deposit>`
- **Admin Commands**: `/stock admin step <N>` · `/stock admin setprice <code> <price>` · `/stock admin sentiment <code> <delta>` · `/stock admin news <code> [rumor]` · `/stock admin earnings` · `/stock admin st` · `/stock admin breaker <on|off>` · `/stock admin fx <reset|set>` · `/stock admin debt <player> <clear|collect|seize>` · `/stock admin give` · `/stock admin reset`
- **Install & Build**: Requires **Minecraft `1.21.1`** + **NeoForge `21.1+`** (Java 21). Download `mc_stock_market-1.6.1.jar` from Releases and drop it into `mods/`, or build & run all 21 unit tests (including the 10,000-cycle headless simulation and 4-language strict format audit) from source:
  ```bash
  ./gradlew clean test build
  ```

---

## 繁體中文 (台灣)

**MC Stock Market** 是一款為 **Minecraft `1.21.1`（NeoForge）** 打造的完整動態金融生態模組。它在原版生存世界中引入了由 **CR（信用點）** 驅動的證券交易所、6 大產業上市企業與 MC-600 指數基金、央行外匯 AMM 流動性池、商業銀行借貸與催收體系、2D 多方塊牆面 LED 紅石大螢幕、實體紙本股權證、證券經紀人村民以及雙引擎量化定價系統——玩家日常的挖礦、建造、交易、打怪、附魔與供貨都會依機率影響行情，而持股特權與牛熊週期也會真實反哺原版生存能力。

### 目錄導覽（繁體中文）
- [一、物品、方塊、合成配方與 NPC（繁中）](#一物品方塊合成配方與-npc繁中)
- [二、四大獨立金融大廳與核心玩法（繁中）](#二四大獨立金融大廳與核心玩法繁中)
- [三、六大上市企業、ETF 與大股東生存反哺（繁中）](#三六大上市企業etf-與大股東生存反哺繁中)
- [四、股價定價引擎與核心數學公式（繁中）](#四股價定價引擎與核心數學公式繁中)
- [五、哪些遊戲行為會影響股市？（繁中完整明細）](#五哪些遊戲行為會影響股市繁中完整明細)
- [六、央行外匯（AMM）、槓桿斷頭、等級、貸款、財報與熔斷公式（繁中）](#六央行外匯amm槓桿斷頭等級貸款財報與熔斷公式繁中)
- [七、多語言支援、指令大全與安裝建置（繁中）](#七多語言支援指令大全與安裝建置繁中)

---

### 一、物品、方塊、合成配方與 NPC（繁中）

本模組內建 11 張原創 16×16 Minecraft 像素美術貼圖，所有核心物品與方塊皆可在原版生存模式下合成取得：

| 物品 / 方塊 | 合成配方 | 核心用途與互動方式 |
| :--- | :--- | :--- |
| **隨身股市終端機** (`stock_phone`) | 鐵錠 ×5 + 玻璃片 ×1 + 紅石 ×1 + 綠寶石 ×1 | 隨身右鍵隨時開啟金融終端；**貸款逾期強制清包抵債時的唯一永久豁免物品**。 |
| **交易所終端機** (`stock_terminal`) | 鐵方塊 ×6 + 玻璃 ×1 + 隨身股市終端機 ×1 + 紅石方塊 ×1 | 放置於基地右鍵開啟交易大廳；同時作為 **證券經紀人村民的工作站方塊**。 |
| **牆面大盤 LED 螢幕** (`stock_led_board`) | 鐵錠 ×5 + 螢石粉 ×1 + 紅石 ×2 + 紅石比較器 ×1（產出 `2` 塊） | 支援橫向 × 縱向最大 **`6×4`** 無縫 OLED 黑玻拼屏（視距 `96` 格）；**普通右鍵**整牆切換 3 種模式（全市場總覽+迷你走勢折線 / 單股 3D K 線+紅石警戒線 / 央行外匯大螢幕）；**潛行+右鍵**切換監控標的；**持紅石粉右鍵**切換紅石告警模式（`OFF / BELOW -10% / ABOVE +10% / LIMIT`，觸發輸出 15 級紅石訊號並支援比較器類比輸出）；**持 LED 螢幕**緊貼放置可直接無縫擴充並自動繼承相鄰面板設定。 |
| **實體股權證** (`stock_certificate`) | 透過交易所【實業與特權】提取或 `/stock cert withdraw` 簽發 | **空白股權證**：普通右鍵直達交易所簽發頁，**潛行+右鍵**自動消耗 1 張空白證並將持股最多股票的 1 股印成實體證。<br>**已簽發股權證**（附魔發光）：可放入物品展示框展示或面對面交易，死亡會掉落，右鍵即刻兌現回證券帳戶。 |
| **《MC 股市遊玩指南》** (`stock_guide_book`) | 首次進入伺服器自動免費贈送（或 書 ×1 + 綠寶石 ×1 合成） | 10 章節互動式多語言手冊，完整收錄玩法規則、漲跌機率與操作說明，支援滑鼠滾輪捲動與 `←/→` 翻頁。 |
| **證券經紀人村民**（職業 NPC） | 在無業村民旁放置「交易所終端機」自動轉職 | **普通右鍵**：1~5 級公平原版交易（書、望遠鏡、附魔之瓶、金蘋果、煙火等）。<br>**潛行+空手右鍵**：直達央行外匯大廳。<br>**潛行+手持 3 顆綠寶石右鍵**：購買 **75% 準確率** 的獨家內線消息！ |

---

### 二、四大獨立金融大廳與核心玩法（繁中）

介面採用原版 Minecraft 像素面板風格（清晰無模糊），視窗最頂部可一鍵切換四大獨立大廳，按 `E` 或 `ESC` 隨時關閉；每次下單、兌換或借貸的成功/失敗原因皆會在視窗頂部彈出醒目的綠/紅即時狀態橫幅：

1. **證券交易所**
   - **【交易】**：即時檢視 40 根緊湊專業 OHLC 蠟燭圖（Lv.2+ 解鎖 MA5，Lv.3+ 解鎖 MA10）、脈衝綠燈即時報價與 AI 總體新聞跑馬燈；下單區精簡為 `自訂數量輸入框 + MAX`，自由切換 **做多 / 放空** 與 **現貨 1x / 2x / 3x / 5x** 槓桿（全面 **T+0 即買即賣**，Lv.0 新手開局即可直接放空）。
   - **【掛單】**：掛設 **停利（Take-Profit）** 與 **停損（Stop-Loss）** 限價賣單，即使玩家離線也會在觸發目標價時自動成交，下次上線播報離線成交摘要。
   - **【實業與特權】**：提交每日 **企業實物供貨訂單**、檢視大股東特權與超級牛市狀態、提取實體股權證。
   - **【紀錄】**：完整追蹤最近 20 筆買賣、放空、平倉、外匯、分紅與供貨明細。
2. **央行外匯大廳**
   - **【實物兌換】**：將原版 **綠寶石 (`EMR/CR`)、鑽石 (`DIA/CR`)、獄髓錠 (`NET/CR`)** 與信用點 CR 雙向自由兌換，採用 AMM 階梯滑價防套利定價。
   - **【外匯合約】**：直接用 CR 開立匯率 **做多 / 放空** 槓桿合約（最高 `5x`），捕捉匯率波段收益。
3. **商業銀行貸款大廳**
   - 顯示信用等級、授信額度、目前本金與日息、到期倒數與違約條款，支援自訂金額借入與償還；逾期將依嚴格順序強制清包抵債並召喚鐵魔像催收員。
4. **我的持倉大廳**
   - 獨立寬螢幕總覽您的全部 **股票現貨持倉**、**股票做空/槓桿合約** 與 **外匯槓桿合約**，即時顯示持倉成本、現價、保證金與浮動損益，支援單筆平倉與一鍵全平。

> **新手起步保障**：每位新玩家首次進入伺服器即獲贈 **200 CR** 啟動資金與《遊玩指南》；支援 `/stock list`、`/stock my`、`/stock rank` 等完整指令操作。

---

### 三、六大上市企業、ETF 與大股東生存反哺（繁中）

**大股東判定條件**（貸款未逾期前提下滿足任一即可）：`已解鎖持股 ≥ 20 股` 或 `已解鎖持股 × 目前股價 ≥ 2,000 CR`。

> 所有大股東特權、牛市加成與企業供貨訂單皆為 **100% 穩定生效**，不受機率擲骰影響。

| 代碼 | 公司名稱 | 核心產業 | 企業實物供貨訂單（100% 利多 `+45`，每人每日限 2 單） | 常規大股東特權 | 超級牛市二階強化（股價 `≥ 140 CR` / ETF `≥ 135 CR`） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩礦業 | 採礦冶金 | 32 鐵錠 → `+95 CR` | 挖掘加速 I（`Y < 0` 升 II）+ 挖礦 `30%` 額外 `+4` 經驗 | 挖掘加速 II + 挖礦額外掉礦石（大股東 `50%` / 全伺服器 `25%`）+ 燒煉額外經驗（`≤ 65 CR` 時地下非股東偶發 `5%` 短暫挖掘疲勞） |
| **IGS** | 鐵魔像安保 | 防禦安保 | 32 箭矢 → `+100 CR` | 抗性提升 I + 18 格鐵魔像護衛 + 殺怪 `+2 CR` + 血量 `< 30%` 觸發救命護盾（傷害吸收 III + 抗性 II，90 秒冷卻） | 週期性傷害吸收 I + 殺怪賞金升至 `+5 CR` |
| **BKC** | 方塊建工 | 基建建材 | 64 石磚 → `+80 CR` | 原生 1.21.1 方塊互動距離 **`+1.5` 格** + 建造挖掘加速 I + `14%` 返還普通方塊 | 建造距離擴至 **`+2.5` 格** + **`25%`** 返還方塊 + 全伺服器每放 32 格發 **`+8 CR`** 基建補貼 |
| **EEX** | 終界速運 | 維度物流 | 8 終界珍珠 → `+120 CR` | 迅捷 I + 終界珍珠傳送免摔傷 + 珍珠/鞘翅煙火節省 | 迅捷 II + 跳躍提升 II + **`35%`** 機率不消耗終界珍珠與鞘翅煙火 |
| **VAG** | 村民農食 | 農業食品 | 32 小麥 → `+85 CR` | 飢餓消耗降低 `35%` + 成熟農作物**必定雙倍掉落** | 自動緩慢回復飽食度 + 動物繁殖 **`40%`** 機率生雙胞胎幼崽 |
| **RST** | 紅石科技 | 電路附魔 | 16 紅石方塊 → `+110 CR` | 附魔台消耗減免 + 經驗獲取提升 | 附魔等級消耗降低 **`40%`** + 經驗獲取提升 **`65%`** |
| **ETF** | MC-600 指數基金 | 大盤指數 | —（等權追蹤 6 檔均價） | 村莊英雄 I + 幸運 I | 全伺服器進入**黃金時代**：全員享村莊英雄 I + 幸運 I，挖礦/釣魚/殺怪額外 `+1 CR` 津貼 |

> **情緒正負回饋彩蛋**：單筆賣出/平倉淨賺 `≥ 300 CR` 或等級晉升時自動施放慶典煙火並獎勵 `+15` 經驗；槓桿斷頭時觸發雷鳴音效並附加 10 秒虛弱 I。

---

### 四、股價定價引擎與核心數學公式（繁中）

股市由 **雙引擎模型**（系統自主演化 + 玩家/世界事件衝擊）與兩套節拍共同驅動：

| 節拍類型 | 預設間隔 | 伺服器設定鍵（`mc_stock_market-server.toml`） | 核心作用 |
| :--- | :---: | :--- | :--- |
| **即時微波動（Micro-Tick）** | **2 秒**（`40 ticks`） | `live_refresh_ticks` | 平滑跳動即時報價、動態更新最右側形成中的 K 線 |
| **K 線收盤結算（Cycle）** | **15 秒**（`300 ticks`） | `kline_candle_ticks` | 收盤定型 1 根 OHLC K 線，結算掛單、斷頭、新聞與板塊輪動 |
| **初始歷史走勢** | 新存檔預填 **24 根** | 內建 | 開服第一秒即可看到完整飽滿的 K 線走勢（圖表緊湊顯示最近 40 根） |

#### 4.1 2 秒即時微波動公式（`stepMicroTick`）

```text
Δr_micro = clamp(r_noise(μ) + r_regime(μ) + r_rot(μ) + r_sent(μ), -0.012, +0.012)
```

```text
P(t+1) = max(5.0, P(t) × (1 + Δr_micro)),   |   S(t+1) = 0.96 × S(t)
```

- **微隨機波動**： `r_noise(μ) = clamp(N(0, 1) × 0.0022 × σ_regime, -0.007, +0.007)`
- **微趨勢漂移**： `r_regime(μ) = 0.08 × μ_regime`
- **微板塊輪動**：熱門股 `★` 取 `+0.0014`，冷門股取 `-0.0012`，其餘取 `0`
- **微情緒釋放**： `r_sent(μ) = 0.010 × tanh(S(t) / 60)`

#### 4.2 15 秒 K 線收盤結算公式（`stepCycle`）

```text
ΔR_raw = r_noise + r_regime + r_rot + r_sent + r_rev + r_inst
```

```text
ΔR = clamp(ΔR_raw, -L, +L),   |   P_close = max(5.0, P_open × (1 + ΔR))
```

| 分量 | 精確公式 | 說明與參數 |
| :--- | :--- | :--- |
| **隨機波動** (`r_noise`) | `clamp(N(0, 1)× 0.015 × σ_regime, -0.045, +0.045)` | 隨個股目前市場狀態波動率乘數縮放 |
| **趨勢漂移** (`r_regime`) | `0.75 × μ_regime` | 每 `10~18` 根 K 線獨立重抽一次趨勢狀態 |
| **板塊輪動** (`r_rot`) | 熱門股 `+0.008` / 冷門股 `-0.007` / 其餘 `0` | 每 `10~16` 根 K 線（`2.5~4` 分鐘）機構自動輪換 1 熱 1 冷 |
| **情緒衝擊** (`r_sent`) | `0.085 × tanh(S / 55)` | 玩家與世界事件累積情緒的非線性映射，防止單一事件拉爆 |
| **均值回歸** (`r_rev`) | `0.010 × ln(P_base / max(5.0, P_open))` | 基準價 `100 CR`，溫和拉回長期均衡 |
| **機構獲利了結/逢低承接** (`r_inst`) | `P > 180` 時取 `-min(0.028, (P - 180) / 1600)`；`P < 40` 且非 ST 時取 `+min(0.025, (40 - P) / 950)` | 高檔機構逐步獲利回吐，低檔抄底資金逐步介入 |
| **漲跌停與慣性** | 正常股 `±12%`，`*ST` 股 `±6%` | 收盤後情緒保留 **55%** 慣性： `S_next = 0.55 × S` |
| **MC-600 ETF** | `P_ETF = (P₁ + P₂ + P₃ + P₄ + P₅ + P₆) / 6` | 精確等權追蹤 6 大個股即時均價 |

#### 4.3 五大自主趨勢狀態（`MarketRegime`）機率表

| 趨勢狀態 | 抽中機率 | 基礎漂移 (`μ`) | 波動率乘數 (`σ`) | 行情特徵 |
| :--- | :---: | :---: | :---: | :--- |
| `SIDEWAYS`（橫盤震盪） | **25%** | `0.000` | `1.00×` | 溫和箱型整理 |
| `SLOW_BULL`（慢牛上行） | **25%** | `+0.012` | `1.15×` | 穩健震盪走高 |
| `SLOW_BEAR`（陰跌回檔） | **20%** | `-0.012` | `1.15×` | 緩步下探尋底 |
| `CRAZY_BULL`（狂熱主升） | **15%** | `+0.028` | `1.45×` | 放量急拉主升段 |
| `CRASH_PANIC`（恐慌拋售） | **15%** | `-0.026` | `1.50×` | 高波動急殺砸盤 |

#### 4.4 防洗版機制、自適人數縮放與溫和暴利調節稅

1. **防作弊過濾器**：持有 **絲綢之觸（Silk Touch）** 挖礦不觸發；伺服器維護最近 **512 格** 放置座標 LRU 快取，放置後立刻破壞不觸發；泥土、鵝卵石、粗泥、地獄石與可替換植物不觸發建造情緒。
2. **60 秒滾動邊際遞減**：同一玩家對同一檔股票在任意 **60 秒（`1200 ticks`）** 內累積情緒絕對值：`0~50` 生效 **100%**，`50~100` 衰減至 **30%**，超過 `100` 為 **0%**。
3. **自適應人數單週期上限（`AdaptiveMode`）**：

| 伺服器模式 | 線上人數判定 | 單人單週期情緒上限 | 環境/Boss 事件倍率 (`env`) | AI 總體新聞間隔 |
| :--- | :---: | :---: | :---: | :---: |
| `SOLO`（單人） | `≤ 1` 人 | `±65.0` | `2.5×` | 每 `6` 根 K 線 |
| `SMALL`（小服） | `2 ~ 5` 人 | `±45.0` | `1.6×` | 每 `8` 根 K 線 |
| `MULTI`（多人） | `≥ 6` 人 | `±30.0` | `1.1×` | 每 `12` 根 K 線 |

4. **溫和內線暴利調節稅**：單筆獲利 `≤ 400 CR` **100% 免罰**；僅當單筆賣出獲利 `> 400 CR`、買進在近 `6` 週期內、且玩家自身注入情緒 `≥ 25` 並佔全伺服器總情緒 `≥ 80%` 時徵收 **25%** 調節稅（不封禁、不鎖倉）。

---

### 五、哪些遊戲行為會影響股市？（繁中完整明細）

日常生存行為依稀有度分檔採 **機率觸發**，命中時注入情緒並在螢幕底部狀態列彈出 `【股市連動】` 提示，預估漲跌幅由下式即時估算：

```text
estPct = 11\% × tanh(S_applied / 55)
```

| 觸發檔位 | 觸發機率 | 具體遊戲行為 | 影響標的 | 原始情緒 `ΔS` | 漲跌邏輯 |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **高頻日常** | **28%** | 挖掘煤礦 / 銅礦 / 青金石礦（含深板岩變種） | `DSM` | `-2.5` | 礦石供給增加，利空礦價 |
| **高頻日常** | **28%** | 挖掘鐵礦 / 金礦 / 地獄金礦 | `DSM` | `-5.5` | 金屬供給增加，利空礦價 |
| **高頻日常** | **28%** | 挖掘紅石礦（含深板岩紅石礦） | `RST` | `-6.0` | 紅石原料氾濫，利空紅石股 |
| **高頻日常** | **28%** | 收成成熟農作物（小麥/胡蘿蔔/馬鈴薯/甜菜根） | `VAG` | `-3.5` | 農產豐收壓低糧價 |
| **高頻日常** | **28%** | 食用普通食物 | `VAG` | `+6.0` | 食品消費拉動農食需求 |
| **高頻日常** | **28%** | 放置普通建築方塊（排除泥土/鵝卵石/地獄石） | `BKC` | `+2.5` | 基建開工推高建材需求 |
| **高頻日常** | **28%** | 破壞石磚 / 紅磚 / 玻璃 | `BKC` | `-2.0` | 拆除建築回流建材 |
| **高頻日常** | **28%** | 破壞紅石元件方塊 | `RST` | `-6.0` | 拆除電路減少需求 |
| **高頻日常** | **28%** | 擊殺普通敵對怪物 | `IGS` | `-4.0` | 治安好轉降低安保需求 |
| **交易連動** | **35%** | 與村民完成任意交易 | `VAG` / `BKC` | `+4.0` / `+3.0` | 村鎮商貿繁榮同步利多兩板塊 |
| **中頻進階** | **50%** | 挖掘綠寶石礦（含深板岩） | `DSM` | `-8.0` | 稀有礦石供給增加 |
| **中頻進階** | **50%** | 放置紅石元件（中繼器/比較器/活塞/漏斗/偵測器等） | `RST` | `+8.0` | 自動化裝機拉動紅石需求 |
| **中頻進階** | **50%** | 合成工具 / 護甲 / 盾牌（普通 / 鑽石 / 獄髓） | `DSM` + `IGS` | `+10/+22/+50`（`IGS` 為 `0.45×`） | 消耗金屬與軍備採購雙利多 |
| **中頻進階** | **50%** | 合成紅石元件（中繼器/活塞/合成器/紅石方塊等） | `RST` | `+12.0` | 科技硬體訂單成長 |
| **中頻進階** | **50%** | 合成石磚 / 紅磚 / 鷹架 / 玻璃 | `BKC` | `+7.0` | 建材產銷兩旺 |
| **中頻進階** | **50%** | 使用鐵砧修復或合併裝備 | `DSM` | `+15.0` | 消耗金屬原料利多礦業 |
| **中頻進階** | **50%** | 熔爐冶煉鐵錠 / 金錠 / 銅錠 / 獄髓碎片 | `DSM` | `+2.5 × 數量`（上限 `+35`） | 冶煉加工活躍推高金屬需求 |
| **中頻進階** | **50%** | 釣魚成功釣起物品 | `VAG` | `+12.0` | 漁業與餐飲消費活躍 |
| **中頻進階** | **50%** | 食用高級食物（金胡蘿蔔/牛排/豬排/金蘋果/南瓜派） | `VAG` | `+14.0` | 高端餐飲消費強勁 |
| **中頻進階** | **50%** | 宰殺牲畜動物 | `VAG` | `-6.5` | 肉類集中供給壓低均價 |
| **中頻進階** | **50%** | 擊殺終界使者 / 界伏蚌 | `EEX` | `-7.5` | 珍珠/殼供給增加降低物流溢價 |
| **稀有高值** | **58%** | 挖掘鑽石礦（含深板岩鑽石礦） | `DSM` | `-20.0` | 珍稀鑽石供給衝擊 |
| **稀有高值** | **58%** | 挖掘遠古遺骸 | `DSM` | `-40.0` | 頂級礦產供給衝擊 |
| **稀有高值** | **58%** | 放置界伏盒 | `EEX` | `+20.0` | 高端倉儲物流需求飆升 |
| **稀有高值** | **58%** | 附魔台附魔（總等級 `< 4` / `≥ 4`） | `RST` | `+18.0` / `+38.0` | 附魔科技研發需求大增 |
| **稀有高值** | **58%** | 玩家繁殖產生幼崽 | `VAG` | `+16.0` | 畜牧業擴張利多農食 |
| **稀有高值** | **58%** | 跨維度傳送（主世界 ↔ 地獄 ↔ 終界） | `EEX` | `+30.0` | 跨維度客貨運量激增 |
| **稀有高值** | **58%** | 苦力怕爆炸 | `IGS` + `BKC` | `+25×env` / `+12×env` | 突發災害拉動安保與災後重建 |
| **稀有高值** | **58%** | TNT 爆破 | `BKC` | `+38×env` | 拆遷與基建爆破利多建工 |
| **全伺服器大事** | **78%** | 放置烽火台 | `DSM` | `+65.0` | 巨量金屬底座消耗超級利多 |
| **全伺服器大事** | **78%** | 睡覺跳過黑夜 | `IGS` | `-28.0` | 和平度夜削弱安保恐慌情緒 |
| **全伺服器大事** | **78%** | 玩家被怪物擊殺 | `IGS` | `+45×env` | 恐慌情緒推高安保剛需 |
| **全伺服器大事** | **78%** | 玩家高空摔死 / 地獄或終界陣亡 | `EEX` | `-35×env` / `-55×env` | 物流與航線事故重挫速運股 |
| **全伺服器大事** | **78%** | 擊殺終界龍 | `EEX` + `IGS` | `+130×env` / `-75×env` | 終界航線全面貫通、安保需求驟降 |
| **全伺服器大事** | **78%** | 擊殺凋零怪 / 伏守者 | `IGS` + `DSM` | `-80×env` / `+45×env` | 頂級威脅解除、礦區復工復產 |
| **商業合約** | **100%** | **企業實物供貨訂單**（每檔每人每日限 2 單） | 對應個股 | **`+45.0`**（必觸發） | 交付實物賺 `80~120 CR` 並強力推升股價與財報分 |

> **自然世界環境與外匯連動**：入夜 `VAG +15×env` · 滿月 `IGS +20×env` · 新月 `IGS -15×env` · 村莊突襲 `IGS +45×env` · 雷雨 `RST -10×env` · 單週期線上但全伺服器放置方塊 `< 20` 使 `BKC -8.0` · 向央行存入 **鑽石** 每顆對 `DSM` 注入 `-2.0` 情緒，存入 **綠寶石** 每顆對 `VAG` 注入 `+0.2` 情緒。

---

### 六、央行外匯（AMM）、槓桿斷頭、等級、貸款、財報與熔斷公式（繁中）

#### 6.1 央行外匯 AMM 指數定價與階梯滑價

外匯池維護失衡度 `I`（存入寶石令 `I` 上升、匯率走低；取出寶石令 `I` 下降、匯率走高）：

```text
Spot(I) = clamp(R_base × exp(-k × I / Scale), R_min, R_max)
```

- **逐顆中點階梯滑價**：第 `i` 顆存入依中點 `I + 0.5` 扣除存入費率與超限稅計價，取出依中點 `I - 0.5` 加收取出費率計價，確保一存一取嚴格無套利空間。
- **每日軟上限與週期結算**：超出單日軟上限後，在 `I ≥ 0` 時衝擊係數翻倍（`2k`）並加收 **5%** 額外衝擊稅；每 15 秒結算 `I_next = 0.92 × I + Δ_safeHaven + Δ_sector + Δ_noise`（大盤暴跌或熔斷時鑽石觸發避險買盤 `-6 ~ -14`，推高鑽石匯率；且 `EMR/CR` 連動 `VAG`、`DIA/CR` 連動 `DSM`、`NET/CR` 連動 `RST`）。

| 貨幣對 | 實物錨定 | 基準價 | 區間 `[Min, Max]` | 衝擊係數 `k` | 池深度 `Scale` | 存入/取出費率 | 預設每日軟上限 |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`EMR/CR`** | 綠寶石 | `10 CR` | `[4, 22]` | `0.32` | `256` | `1.2%` / `1.5%` | `192`（設定預設 `128`） |
| **`DIA/CR`** | 鑽石 | `100 CR` | `[50, 240]` | `0.28` | `64` | `1.0%` / `1.2%` | `48`（設定預設 `32`） |
| **`NET/CR`** | 獄髓錠 | `800 CR` | `[450, 1650]` | `0.25` | `16` | `1.0%` / `1.5%` | `12`（設定預設 `8`） |

#### 6.2 稅費、槓桿 85% 強平、等級成長與商業貸款

- **交易稅費**：現貨買進 `0.3%`，賣出 `0.8% × 等級折扣`（FIFO 先進先出）；外匯槓桿合約開/平倉費為名義價值 `0.2%`。
- **保證金與 85% 線上強平**：保證金 `Margin = (P_entry × Q) / Leverage`；當浮虧達保證金的 **85%**（ `PnL ≤ -0.85 × Margin` ）時僅對 **線上玩家** 執行強制平倉（嚴格離線保護）；穿倉負權益自動轉為 1 個 MC 日寬限期的強制債務。
- **商業貸款**：預設 7 個 MC 日期限，正常日息 **2%** / 逾期日息 **5%**；逾期線上依序執行 **① 扣 CR 餘額 → ② 強平持股 → ③ 沒收背包與裝備抵債（`stock_phone` 永久豁免）**；逾期滿 1 天後每半天召喚鐵魔像催收員。

| 等級 | 稱號 | 累計已實現淨獲利 | 銀行信貸額度 | 最大掛單數 | 賣出印花稅 | 最大槓桿 | 專屬解鎖 |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| Lv.0 | 股市新手 | `0 CR` | `1,000 CR` | `3` | `100%` | `2x`（支援做空） | 基礎 K 線與全大廳 |
| Lv.1 | 短線游資 | `5,000 CR` | `3,000 CR` | `5` | `90%` | `3x` | 進階槓桿與更高掛單上限 |
| Lv.2 | 華爾街之狼 | `25,000 CR` | `10,000 CR` | `8` | `80%` | `5x` | 解鎖 K 線 **MA5** 均線 |
| Lv.3 | 資本巨鱷 | `100,000 CR` | `30,000 CR` | `12` | `70%` | `5x` | 解鎖 **MA5 + MA10** 雙均線 |
| Lv.4 | 股神巴菲特 | `500,000 CR` | `100,000 CR` | 無上限 | `50%` | `5x` | 全伺服器上線尊享播報 |

#### 6.3 財報季跳空、現金分紅、熔斷、ST 破產與 LED 比較器公式

- **每週財報跳空**（每 7 個 MC 日結算）：

```text
Gap = clamp(0.08 × (E_actual - E_expected) / max(50, |E_expected| + 50), -0.12, +0.12)
```

- **每週現金分紅**：依持倉市值自動派發——個股 **1.5%**，MC-600 ETF **1.7%**。
- **全市場熔斷**：單週期 `≥ 3` 檔個股跌幅 `≤ -10%` 或 ETF 跌幅 `≤ -7.5%` → 暫停交易 `3` 週期。
- **ST 與破產重組**：連續 `10` 週期 `< 10 CR` 戴帽 `*ST`（漲跌停 `±6%`，回升至 `≥ 15 CR` 摘帽）；`*ST` 下連續 `10` 週期 `< 6 CR` 觸發破產重組（按現價 `50%` 清退舊股並重置 `100 CR` 重新上市）。
- **LED 大螢幕紅石比較器類比輸出**：

```text
Analog = clamp(round((P - 0.5 × P_base) / (1.5 × P_base) × 15), 0, 15)
```

---

### 七、多語言支援、指令大全與安裝建置（繁中）

- **四套原生語言支援**：
  - `zh_cn` — **简体中文**
  - `zh_tw` — **繁體中文（台灣）**
  - `zh_hk` — **繁體中文（香港）/ 地道粵語**（在 Minecraft 語言選單選取「繁體中文 (香港特別行政區)」即可直接體驗完整地道粵語！）
  - `en_us` — **English**
- **玩家指令**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy <代碼> <數量> [槓桿]` · `/stock sell <代碼> <數量>` · `/stock short <代碼> <數量> [槓桿]` · `/stock cover <代碼>` · `/stock order <takeprofit|stoploss> <代碼> <目標價> <數量>` · `/stock loan <borrow|repay|status> [金額]` · `/stock deposit|withdraw <emerald|diamond|netherite> <數量>` · `/stock cert <withdraw|deposit>`
- **管理員指令**：`/stock admin step <N>` · `/stock admin setprice <代碼> <價格>` · `/stock admin sentiment <代碼> <值>` · `/stock admin news <代碼> [rumor]` · `/stock admin earnings` · `/stock admin st` · `/stock admin breaker <on|off>` · `/stock admin fx <reset|set>` · `/stock admin debt <玩家> <clear|collect|seize>` · `/stock admin give` · `/stock admin reset`
- **安裝與原始碼建置**：安裝 **Minecraft `1.21.1`** + **NeoForge `21.1+`**（Java 21），從 Releases 下載 `mc_stock_market-1.6.1.jar` 放入 `mods/` 資料夾即可；從原始碼建置並執行全部 21 項單元測試（含 10,000 週期穩定性模擬與四語言嚴格校驗）：
  ```bash
  ./gradlew clean test build
  ```

---

## 粵語 (繁體中文-香港)

> 喺 Minecraft 遊戲語言揀選 **「繁體中文 (香港特別行政區)」(`zh_hk`)** 就會自動載入完整地道粵語版本！

**MC Stock Market** 係一款專為 **Minecraft `1.21.1`（NeoForge）** 打造嘅完整動態金融生態 Mod。佢喺原版生存世界入面引入由 **CR（信用點）** 驅動嘅證券交易所、6 大行業上市企業同 MC-600 指數基金、央行外匯 AMM 流動性池、商業銀行借貸同追數體系、2D 多方塊掛牆 LED 紅石大芒、實體紙質股權證、證券經紀村民同雙引擎量化定價系統——你日常掘礦、起樓、交易、斬怪、附魔同交貨都會按機率推郁行情，而大股東特權同牛熊週期亦會反過嚟強化你嘅原版生存能力。

### 目錄導航（粵語）
- [一、物品、方塊、合成配方同 NPC（粵語）](#一物品方塊合成配方同-npc粵語)
- [二、四大獨立金融大廳同核心玩法（粵語）](#二四大獨立金融大廳同核心玩法粵語)
- [三、六大上市企業、ETF 同大股東生存反哺（粵語）](#三六大上市企業etf-同大股東生存反哺粵語)
- [四、股價定價引擎同核心數學公式（粵語）](#四股價定價引擎同核心數學公式粵語)
- [五、邊啲遊戲行為會影響股市？（粵語完整明細）](#五邊啲遊戲行為會影響股市粵語完整明細)
- [六、央行外匯（AMM）、孖展斬倉、段位、借貸、財報同熔斷公式（粵語）](#六央行外匯amm孖展斬倉段位借貸財報同熔斷公式粵語)
- [七、多語言支援、指令大全同安裝編譯（粵語）](#七多語言支援指令大全同安裝編譯粵語)

---

### 一、物品、方塊、合成配方同 NPC（粵語）

本 Mod 內置 11 張原創 16×16 Minecraft 像素美術貼圖，全部核心物品同方塊都可以喺原版生存合成出嚟：

| 物品 / 方塊 | 合成配方 | 核心用途同互動方法 |
| :--- | :--- | :--- |
| **手提股市終端** (`stock_phone`) | 鐵錠 ×5 + 玻璃片 ×1 + 紅石 ×1 + 綠寶石 ×1 | 隨身右鍵隨時打開金融終端；**借錢走數逾期強制清袋抵債嗰陣唯一永久豁免嘅物品**。 |
| **交易所終端機** (`stock_terminal`) | 鐵磚 ×6 + 玻璃 ×1 + 手提股市終端 ×1 + 紅石磚 ×1 | 擺喺屋企右鍵打開交易大廳；亦係 **證券經紀村民嘅工作站方塊**。 |
| **掛牆大盤 LED 芒** (`stock_led_board`) | 鐵錠 ×5 + 螢光石粉 ×1 + 紅石 ×2 + 紅石比較器 ×1（一次出 `2` 塊） | 支援打橫 × 打直最大 **`6×4`** 無縫 OLED 黑玻駁芒（視距 `96` 格）；**普通右鍵**成幅牆切換 3 種模式（大市總覽+迷你走勢折線 / 單股 3D 陰陽燭+紅石警戒線 / 央行外匯大芒）；**蹲低+右鍵**換監控隻股；**揸紅石粉右鍵**校紅石警報模式（`OFF / BELOW -10% / ABOVE +10% / LIMIT`，中咗即出 15 級紅石訊號兼支援比較器模擬輸出）；**揸住 LED 芒**緊貼駁落去直接無縫擴芒兼自動繼承隔離面板設定。 |
| **實體股權證** (`stock_certificate`) | 經交易所【實業與特權】提取或者 `/stock cert withdraw` 簽發 | **空白股權證**：普通右鍵直飛交易所簽發頁，**蹲低+右鍵**自動用 1 張空白證將你揸得最多嗰隻股印 1 股落紙度。<br>**已簽發股權證**（附魔發光）：擺展示框威吓或者面對面交收都得，死咗會跌，右鍵即刻兌現入返證券戶口。 |
| **《MC 股市攻略天書》** (`stock_guide_book`) | 第一次入服自動免費派（或者 書 ×1 + 綠寶石 ×1 合成） | 10 章節互動多語言攻略書，寫齊玩法規則、升跌機率同操作教學，支援滑鼠滾輪捲動同 `←/→` 揭頁。 |
| **證券經紀村民**（職業 NPC） | 喺無業村民隔離擺部「交易所終端機」就會轉職 | **普通右鍵**：1~5 級公平原版交易（書、望遠鏡、經驗樽、金蘋果、煙花等）。<br>**蹲低+空手右鍵**：直入央行外匯大廳。<br>**蹲低+揸住 3 粒綠寶石右鍵**：買 **75% 準確度** 獨家內幕貼士！ |

---

### 二、四大獨立金融大廳同核心玩法（粵語）

介面採用原版 Minecraft 像素面板風格（高清唔模糊），視窗頂頭一鍵切換四大獨立大廳，撳 `E` 或者 `ESC` 隨時秒熄；每次落盤、兌換或者借還錢嘅成功/失敗原因都會喺視窗正上方彈出醒目綠/紅即時狀態橫幅：

1. **證券交易所**
   - **【交易】**：即時睇到 40 支緊湊專業 OHLC 陰陽燭（Lv.2+ 解鎖 MA5，Lv.3+ 解鎖 MA10）、閃動綠燈即時報價同 AI 宏觀新聞跑馬燈；落盤區精簡成 `自訂數量輸入框 + MAX`，隨便切換 **做好 / 沽空** 同 **正股 1x / 2x / 3x / 5x** 槓桿（全面 **T+0 即買即沽**，Lv.0 新手一入嚟已經可以直接沽空）。
   - **【掛單】**：掛 **止賺（Take-Profit）** 同 **止蝕（Stop-Loss）** 限價賣盤，就算玩家離線都會喺到價嗰陣自動成交，下次上線播報離線成交摘要。
   - **【實業與特權】**：交每日 **企業實物供貨單**、睇大股東特權同超級大牛市狀態、提取實體股權證。
   - **【紀錄】**：完整追蹤最近 20 筆買賣、沽空、平倉、外匯、派息同供貨流水。
2. **央行外匯大廳**
   - **【實物兌換】**：將原版 **綠寶石 (`EMR/CR`)、鑽石 (`DIA/CR`)、地獄合金錠 (`NET/CR`)** 同信用點 CR 雙向自由找換，採用 AMM 階梯滑價防套利定價。
   - **【外匯合約】**：直接用 CR 開匯率 **做好 / 沽空** 孖展合約（最高 `5x`），捕捉匯率波段利潤。
3. **商業銀行借貸大廳**
   - 顯示信貸段位、借貸額度、目前本金同日息、到期倒數同走數條款，支援自訂金額借錢同還錢；逾期走數會依嚴格順序強制清袋抵債兼派鐵巨人收數佬上門。
4. **我嘅持倉大廳**
   - 獨立闊芒總覽你全部 **股票現貨持倉**、**股票沽空/孖展單** 同 **外匯合約**，即時睇住持倉成本、現價、按金同浮動盈虧，支援逐張平倉同一鍵全平。

> **新手起步保障**：每個新玩家第一次入服即送 **200 CR** 本金同《攻略天書》；支援 `/stock list`、`/stock my`、`/stock rank` 等全套指令操作。

---

### 三、六大上市企業、ETF 同大股東生存反哺（粵語）

**大股東條件**（冇走數逾期兼符合其一）：`已解鎖持股 ≥ 20 股` 或者 `已解鎖持股 × 現價 ≥ 2,000 CR`。

> 全部大股東特權、牛市加成同企業供貨單都係 **100% 穩定生效**，唔受機率擲骰影響。

| 代號 | 公司名稱 | 核心賽道 | 企業實物供貨單（100% 利好 `+45`，每人每日限 2 單） | 常規大股東特權 | 超級大牛市二階強化（股價 `≥ 140 CR` / ETF `≥ 135 CR`） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩礦業 | 採礦冶金 | 32 鐵錠 → `+95 CR` | 挖掘加速 I（`Y < 0` 升挖掘加速 II）+ 掘礦 `30%` 額外 `+4` 經驗 | 挖掘加速 II + 掘礦額外跌礦（大股東 `50%` / 全服 `25%`）+ 燒礦額外經驗（`≤ 65 CR` 時地底非股東偶發 `5%` 短暫掘礦疲勞） |
| **IGS** | 鐵巨人安保 | 防禦安保 | 32 支箭 → `+100 CR` | 抗性提升 I + 18 格鐵巨人護駕 + 斬怪 `+2 CR` + 殘血 `< 30%` 觸發救命護盾（傷害吸收 III + 抗性 II，90 秒冷卻） | 定期傷害吸收 I + 斬怪賞金加到 `+5 CR` |
| **BKC** | 方塊建工 | 基建建材 | 64 石磚 → `+80 CR` | 原生 1.21.1 起樓手長 **`+1.5` 格** + 起樓挖掘加速 I + `14%` 慳返普通方塊 | 起樓手長加到 **`+2.5` 格** + **`25%`** 慳返方塊 + 全服每起 32 格派 **`+8 CR`** 起樓津貼 |
| **EEX** | 終界速運 | 維度物流 | 8 終界珍珠 → `+120 CR` | 迅捷 I + 終界珍珠傳送免跌傷 + 慳珍珠/鞘翅煙花 | 迅捷 II + 跳躍提升 II + **`35%`** 機率唔扣終界珍珠同鞘翅煙花 |
| **VAG** | 村民農食 | 農業食品 | 32 小麥 → `+85 CR` | 飢餓消耗減 `35%` + 成熟農作物**必定雙倍掉落** | 自動慢慢回飽食度 + 動物繁殖 **`40%`** 機率生孖生幼崽 |
| **RST** | 紅石科技 | 電路附魔 | 16 紅石磚 → `+110 CR` | 附魔台慳等級 + 經驗獲取提升 | 附魔等級消耗減 **`40%`** + 經驗獲取加 **`65%`** |
| **ETF** | MC-600 指數基金 | 大市指數 | —（等權追蹤 6 股均價） | 村莊英雄 I + 幸運 I | 全服進入**黃金時代**：全員享村莊英雄 I + 幸運 I，掘礦/釣魚/斬怪額外 `+1 CR` 津貼 |

> **情緒正負回饋彩蛋**：單筆賣出/平倉淨賺 `≥ 300 CR` 或者段位升級會自動放慶祝煙花加 `+15` 經驗；孖展斬倉爆倉會行雷兼中 10 秒虛弱 I。

---

### 四、股價定價引擎同核心數學公式（粵語）

股市由 **雙引擎模型**（系統自主運作 + 玩家/世界事件衝擊）同兩組節奏一齊推動：

| 節奏類型 | 預設間隔 | 伺服器設定鍵（`mc_stock_market-server.toml`） | 核心作用 |
| :--- | :---: | :--- | :--- |
| **即時微波動（Micro-Tick）** | **2 秒**（`40 ticks`） | `live_refresh_ticks` | 斯文跳動即時報價、動態拉郁最右邊畫緊嗰支陰陽燭 |
| **K 線收市結算（Cycle）** | **15 秒**（`300 ticks`） | `kline_candle_ticks` | 正式收市定型 1 支 OHLC K 線，結算掛單、斬倉、新聞同板塊輪動 |
| **初始歷史走勢** | 新存檔預填 **24 支** | 內置 | 開服第一秒已經睇到完整飽滿嘅 K 線走勢（圖表緊湊顯示最近 40 支） |

#### 4.1 2 秒即時微波動公式（`stepMicroTick`）

```text
Δr_micro = clamp(r_noise(μ) + r_regime(μ) + r_rot(μ) + r_sent(μ), -0.012, +0.012)
```

```text
P(t+1) = max(5.0, P(t) × (1 + Δr_micro)),   |   S(t+1) = 0.96 × S(t)
```

- **微隨機波動**： `r_noise(μ) = clamp(N(0, 1) × 0.0022 × σ_regime, -0.007, +0.007)`
- **微趨勢漂移**： `r_regime(μ) = 0.08 × μ_regime`
- **微板塊輪動**：熱炒股 `★` 取 `+0.0014`，冷門股取 `-0.0012`，其餘取 `0`
- **微情緒釋放**： `r_sent(μ) = 0.010 × tanh(S(t) / 60)`

#### 4.2 15 秒 K 線收市結算公式（`stepCycle`）

```text
ΔR_raw = r_noise + r_regime + r_rot + r_sent + r_rev + r_inst
```

```text
ΔR = clamp(ΔR_raw, -L, +L),   |   P_close = max(5.0, P_open × (1 + ΔR))
```

| 分量 | 精確公式 | 說明同參數 |
| :--- | :--- | :--- |
| **隨機波動** (`r_noise`) | `clamp(N(0, 1)× 0.015 × σ_regime, -0.045, +0.045)` | 跟個股目前市場趨勢波動率乘數縮放 |
| **趨勢漂移** (`r_regime`) | `0.75 × μ_regime` | 每 `10~18` 支 K 線各自隨機換一次趨勢狀態 |
| **板塊輪動** (`r_rot`) | 熱炒股 `+0.008` / 冷門股 `-0.007` / 其餘 `0` | 每 `10~16` 支 K 線（`2.5~4` 分鐘）大戶自動輪換 1 熱 1 冷 |
| **情緒衝擊** (`r_sent`) | `0.085 × tanh(S / 55)` | 玩家同世界事件累積情緒嘅非線性映射，防止單一事件拉爆 |
| **均值回歸** (`r_rev`) | `0.010 × ln(P_base / max(5.0, P_open))` | 基準價 `100 CR`，慢慢拉返長期均衡 |
| **大戶食胡/撈底** (`r_inst`) | `P > 180` 取 `-min(0.028, (P - 180) / 1600)`；`P < 40` 且非 ST 取 `+min(0.025, (40 - P) / 950)` | 高位大戶自動食胡回吐，低位撈底資金自動入市 |
| **升跌停同慣性** | 正常股 `±12%`，`*ST` 股 `±6%` | 收市後情緒保留 **55%** 慣性： `S_next = 0.55 × S` |
| **MC-600 ETF** | `P_ETF = (P₁ + P₂ + P₃ + P₄ + P₅ + P₆) / 6` | 精確等權追蹤 6 大個股即時均價 |

#### 4.3 五大自主趨勢狀態（`MarketRegime`）機率表

| 趨勢狀態 | 抽中機率 | 基礎漂移 (`μ`) | 波動率乘數 (`σ`) | 行情特徵 |
| :--- | :---: | :---: | :---: | :--- |
| `SIDEWAYS`（橫行上落） | **25%** | `0.000` | `1.00×` | 斯文區間整固 |
| `SLOW_BULL`（慢牛掃上） | **25%** | `+0.012` | `1.15×` | 穩陣震盪行高 |
| `SLOW_BEAR`（陰跌回吐） | **20%** | `-0.012` | `1.15×` | 慢慢試底回落 |
| `CRAZY_BULL`（狂牛急升） | **15%** | `+0.028` | `1.45×` | 放量急拉主升浪 |
| `CRASH_PANIC`（恐慌洗倉） | **15%** | `-0.026` | `1.50×` | 高波幅急插砸盤 |

#### 4.4 防洗版機制、人數自適應同溫和暴利調節稅

1. **防作弊過濾**：揸 **絲綢之觸（Silk Touch）** 掘礦唔計；伺服器記住最近 **512 格** 放過嘅方塊座標 LRU 快取，放完即拆唔計；泥土、碎石/鵝卵石、粗泥、地獄石同可替換植物唔計起樓情緒。
2. **60 秒滾動邊際遞減**：同一個玩家對同一隻股喺任意 **60 秒（`1200 ticks`）** 內累積情緒絕對值：`0~50` 生效 **100%**，`50~100` 減到 **30%**，超過 `100` 計 **0%**。
3. **人數自適應單週期上限（`AdaptiveMode`）**：

| 伺服器模式 | 在線人數判定 | 每人單週期情緒上限 | 環境/Boss 事件倍率 (`env`) | AI 宏觀新聞間隔 |
| :--- | :---: | :---: | :---: | :---: |
| `SOLO`（單人） | `≤ 1` 人 | `±65.0` | `2.5×` | 每 `6` 支 K 線 |
| `SMALL`（小服） | `2 ~ 5` 人 | `±45.0` | `1.6×` | 每 `8` 支 K 線 |
| `MULTI`（多人） | `≥ 6` 人 | `±30.0` | `1.1×` | 每 `12` 支 K 線 |

4. **溫和內幕暴利調節稅**：單筆賺 `≤ 400 CR` **100% 免罰**；淨係單筆賣出賺過 `400 CR`、近 `6` 週期內買入、兼自己推嘅情緒 `≥ 25` 同佔全服總情緒 `≥ 80%` 先會抽 **25%** 調節稅（唔封號、唔鎖倉）。

---

### 五、邊啲遊戲行為會影響股市？（粵語完整明細）

日常生存操作按稀有度採用 **機率觸發**，中咗嗰陣注入情緒兼喺底部 ActionBar 彈出 `【股市聯動】` 提示，預估升跌幅由下式即時估算：

```text
estPct = 11\% × tanh(S_applied / 55)
```

| 觸發檔位 | 觸發機率 | 具體遊戲行為 | 影響標的 | 原始情緒 `ΔS` | 升跌邏輯 |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **高頻日常** | **28%** | 掘煤礦 / 銅礦 / 青金石礦（連深板岩變種） | `DSM` | `-2.5` | 礦石供應多咗，利淡礦價 |
| **高頻日常** | **28%** | 掘鐵礦 / 金礦 / 地獄金礦 | `DSM` | `-5.5` | 金屬供應增加，利淡礦價 |
| **高頻日常** | **28%** | 掘紅石礦（連深板岩紅石礦） | `RST` | `-6.0` | 紅石原料多咗，利淡紅石股 |
| **高頻日常** | **28%** | 割成熟農作物（小麥/紅蘿蔔/薯仔/紅菜頭） | `VAG` | `-3.5` | 農作物豐收壓低糧價 |
| **高頻日常** | **28%** | 食普通食物 | `VAG` | `+6.0` | 食品消費拉動農食需求 |
| **高頻日常** | **28%** | 放普通建築方塊（唔計泥土/鵝卵石/地獄石） | `BKC` | `+2.5` | 起樓開工推高建材需求 |
| **高頻日常** | **28%** | 拆石磚 / 紅磚 / 玻璃 | `BKC` | `-2.0` | 拆屋令建材回流 |
| **高頻日常** | **28%** | 拆紅石元件方塊 | `RST` | `-6.0` | 拆電路減少需求 |
| **高頻日常** | **28%** | 打死普通敵對怪物 | `IGS` | `-4.0` | 治安好轉減少安保保費需求 |
| **交易聯動** | **35%** | 同村民完成任何交易 | `VAG` / `BKC` | `+4.0` / `+3.0` | 村鎮商貿旺同步利好兩板塊 |
| **中頻進階** | **50%** | 掘綠寶石礦（連深板岩） | `DSM` | `-8.0` | 稀有礦石供應增加 |
| **中頻進階** | **50%** | 放紅石元件（中繼器/比較器/活塞/漏斗/偵測器等） | `RST` | `+8.0` | 自動化裝機拉動紅石需求 |
| **中頻進階** | **50%** | 合成工具 / 護甲 / 盾牌（普通 / 鑽石 / 地獄合金） | `DSM` + `IGS` | `+10/+22/+50`（`IGS` 計 `0.45×`） | 消耗金屬加軍備採購雙利好 |
| **中頻進階** | **50%** | 合成紅石元件（中繼器/活塞/合成器/紅石磚等） | `RST` | `+12.0` | 科技硬件訂單增長 |
| **中頻進階** | **50%** | 合成石磚 / 紅磚 / 棚架 / 玻璃 | `BKC` | `+7.0` | 建材產銷兩旺 |
| **中頻進階** | **50%** | 用鐵砧修裝或者合裝 | `DSM` | `+15.0` | 消耗金屬原料利好礦業 |
| **中頻進階** | **50%** | 熔爐燒鐵錠 / 金錠 / 銅錠 / 地獄合金碎片 | `DSM` | `+2.5 × 數量`（封頂 `+35`） | 燒礦加工活躍推高金屬需求 |
| **中頻進階** | **50%** | 釣魚成功釣到嘢 | `VAG` | `+12.0` | 漁業同餐飲消費活躍 |
| **中頻進階** | **50%** | 食靚食物（金蘿蔔/牛扒/豬扒/金蘋果/南瓜批） | `VAG` | `+14.0` | 高檔餐飲消費強勁 |
| **中頻進階** | **50%** | 劏牲口動物 | `VAG` | `-6.5` | 肉類集中供應壓低均價 |
| **中頻進階** | **50%** | 打死終界使者 / 界伏蚌 | `EEX` | `-7.5` | 珍珠/殼供應多咗減低物流溢價 |
| **稀有高價** | **58%** | 掘鑽石礦（連深板岩鑽石礦） | `DSM` | `-20.0` | 珍稀鑽石供應衝擊 |
| **稀有高價** | **58%** | 掘遠古殘骸 | `DSM` | `-40.0` | 頂級礦產供應衝擊 |
| **稀有高價** | **58%** | 放界伏盒 | `EEX` | `+20.0` | 高端倉儲物流需求急升 |
| **稀有高價** | **58%** | 附魔台附魔（總等級 `< 4` / `≥ 4`） | `RST` | `+18.0` / `+38.0` | 附魔科技研發需求大增 |
| **稀有高價** | **58%** | 玩家繁殖生細路動物 | `VAG` | `+16.0` | 畜牧業擴張利好農食 |
| **稀有高價** | **58%** | 轉維度傳送（主世界 ↔ 地獄 ↔ 終界） | `EEX` | `+30.0` | 跨維度客貨運量急升 |
| **稀有高價** | **58%** | 苦力怕爆炸 | `IGS` + `BKC` | `+25×env` / `+12×env` | 突發災害拉動安保同災後重建 |
| **稀有高價** | **58%** | TNT 爆破 | `BKC` | `+38×env` | 拆遷同基建爆破利好建工 |
| **全服大事** | **78%** | 放烽火台 | `DSM` | `+65.0` | 巨量金屬底座消耗超級利好 |
| **全服大事** | **78%** | 瞓覺跳過夜晚 | `IGS` | `-28.0` | 和平過夜削弱安保恐慌情緒 |
| **全服大事** | **78%** | 玩家俾怪物打死 | `IGS` | `+45×env` | 恐慌情緒推高安保剛需 |
| **全服大事** | **78%** | 玩家高空跌死 / 地獄或終界陣亡 | `EEX` | `-35×env` / `-55×env` | 物流同航線意外重挫速運股 |
| **全服大事** | **78%** | 打贏終界龍 | `EEX` + `IGS` | `+130×env` / `-75×env` | 終界航線全面開通、安保需求大跌 |
| **全服大事** | **78%** | 打贏凋零怪 / 監守者 | `IGS` + `DSM` | `-80×env` / `+45×env` | 頂級威脅解除、礦區全面復工 |
| **商業合約** | **100%** | **企業實物供貨單**（每隻股每人每日限 2 單） | 對應個股 | **`+45.0`**（必中） | 交實物賺 `80~120 CR` 兼勁力推高股價同財報分 |

> **自然世界環境同外匯聯動**：入夜 `VAG +15×env` · 滿月 `IGS +20×env` · 新月 `IGS -15×env` · 村莊襲擊 `IGS +45×env` · 行雷閃電 `RST -10×env` · 單週期在線但全服放方塊 `< 20` 令 `BKC -8.0` · 央行存入 **鑽石** 每粒對 `DSM` 注入 `-2.0` 情緒，存入 **綠寶石** 每粒對 `VAG` 注入 `+0.2` 情緒。

---

### 六、央行外匯（AMM）、孖展斬倉、段位、借貸、財報同熔斷公式（粵語）

#### 6.1 央行外匯 AMM 指數定價同階梯滑價

外匯池維護失衡度 `I`（存入寶石令 `I` 上升、匯率走低；攞走寶石令 `I` 下降、匯率走高）：

```text
Spot(I) = clamp(R_base × exp(-k × I / Scale), R_min, R_max)
```

- **逐粒中點階梯滑價**：第 `i` 粒存入按中點 `I + 0.5` 扣存入費率同超限稅計價，攞走按中點 `I - 0.5` 加取出費率計價，保證一存一攞嚴格冇套利漏洞。
- **每日軟上限同週期結算**：過咗每日軟上限之後，喺 `I ≥ 0` 時衝擊係數翻倍（`2k`）兼加收 **5%** 額外衝擊稅；每 15 秒結算 `I_next = 0.92 × I + Δ_safeHaven + Δ_sector + Δ_noise`（大市暴跌或者熔斷嗰陣鑽石觸發避險買盤 `-6 ~ -14`，推高鑽石匯率；同時 `EMR/CR` 聯動 `VAG`、`DIA/CR` 聯動 `DSM`、`NET/CR` 聯動 `RST`）。

| 貨幣對 | 實物錨定 | 基準價 | 區間 `[Min, Max]` | 衝擊係數 `k` | 池深度 `Scale` | 存入/取出費率 | 預設每日軟上限 |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`EMR/CR`** | 綠寶石 | `10 CR` | `[4, 22]` | `0.32` | `256` | `1.2%` / `1.5%` | `192`（設定預設 `128`） |
| **`DIA/CR`** | 鑽石 | `100 CR` | `[50, 240]` | `0.28` | `64` | `1.0%` / `1.2%` | `48`（設定預設 `32`） |
| **`NET/CR`** | 地獄合金錠 | `800 CR` | `[450, 1650]` | `0.25` | `16` | `1.0%` / `1.5%` | `12`（設定預設 `8`） |

#### 6.2 稅費、孖展 85% 強制斬倉、段位成長同商業借貸

- **交易稅費**：正股買入 `0.3%`，賣出 `0.8% × 段位折扣`（FIFO 先進先出）；外匯孖展合約開/平倉費為名義價值 `0.2%`。
- **按金同 85% 在線斬倉**：按金 `Margin = (P_entry × Q) / Leverage`；當浮虧去到按金嘅 **85%**（ `PnL ≤ -0.85 × Margin` ）時淨係對 **在線玩家** 強制斬倉（嚴格離線保護）；穿倉負數自動變做 1 個 MC 日寬限期強制債項。
- **商業借貸**：預設 7 個 MC 日還款期，正常日息 **2%** / 逾期日息 **5%**；走數逾期在線依次執行 **① 扣晒 CR 餘額 → ② 強斬持股 → ③ 沒收背囊同裝備抵債（`stock_phone` 永久豁免）**；逾期滿 1 日之後每半日派鐵巨人收數佬上門。

| 段位 | 稱號 | 累計已實現淨盈利 | 銀行信貸額度 | 最大掛單數 | 賣出印花稅 | 最大槓桿 | 專屬解鎖 |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| Lv.0 | 股市新手 | `0 CR` | `1,000 CR` | `3` | `100%` | `2x`（支援沽空） | 基礎陰陽燭同全大廳 |
| Lv.1 | 短線游資 | `5,000 CR` | `3,000 CR` | `5` | `90%` | `3x` | 進階槓桿同更高掛單上限 |
| Lv.2 | 華爾街之狼 | `25,000 CR` | `10,000 CR` | `8` | `80%` | `5x` | 解鎖 K 線 **MA5** 均線 |
| Lv.3 | 資本巨鱷 | `100,000 CR` | `30,000 CR` | `12` | `70%` | `5x` | 解鎖 **MA5 + MA10** 雙均線 |
| Lv.4 | 股神巴菲特 | `500,000 CR` | `100,000 CR` | 無上限 | `50%` | `5x` | 全服上線尊享播報 |

#### 6.3 財報季跳空、現金派息、熔斷、ST 破產同 LED 比較器公式

- **每週財報跳空**（每 7 個 MC 日結算）：

```text
Gap = clamp(0.08 × (E_actual - E_expected) / max(50, |E_expected| + 50), -0.12, +0.12)
```

- **每週現金派息**：按持倉市值自動派息——個股 **1.5%**，MC-600 ETF **1.7%**。
- **全市場熔斷**：單週期 `≥ 3` 隻個股跌 `≤ -10%` 或者 ETF 跌 `≤ -7.5%` → 停市 `3` 個週期。
- **ST 同破產重組**：連續 `10` 週期 `< 10 CR` 戴帽 `*ST`（升跌停 `±6%`，升返 `≥ 15 CR` 摘帽）；`*ST` 期間連續 `10` 週期 `< 6 CR` 觸發破產重組（按現價 `50%` 清退舊股再重置 `100 CR` 重新上市）。
- **LED 大芒紅石比較器模擬輸出**：

```text
Analog = clamp(round((P - 0.5 × P_base) / (1.5 × P_base) × 15), 0, 15)
```

---

### 七、多語言支援、指令大全同安裝編譯（粵語）

- **四套原生語言支援**：
  - `zh_cn` — **简体中文**
  - `zh_tw` — **繁體中文（台灣）**
  - `zh_hk` — **繁體中文（香港）/ 地道粵語**（喺 Minecraft 語言選單揀「繁體中文 (香港特別行政區)」就會直接行完整地道粵語！）
  - `en_us` — **English**
- **玩家指令**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy <代號> <數量> [槓桿]` · `/stock sell <代號> <數量>` · `/stock short <代號> <數量> [槓桿]` · `/stock cover <代號>` · `/stock order <takeprofit|stoploss> <代號> <目標價> <數量>` · `/stock loan <borrow|repay|status> [金額]` · `/stock deposit|withdraw <emerald|diamond|netherite> <數量>` · `/stock cert <withdraw|deposit>`
- **管理員指令**：`/stock admin step <N>` · `/stock admin setprice <代號> <價格>` · `/stock admin sentiment <代號> <值>` · `/stock admin news <代號> [rumor]` · `/stock admin earnings` · `/stock admin st` · `/stock admin breaker <on|off>` · `/stock admin fx <reset|set>` · `/stock admin debt <玩家> <clear|collect|seize>` · `/stock admin give` · `/stock admin reset`
- **安裝同源碼編譯**：安裝 **Minecraft `1.21.1`** + **NeoForge `21.1+`**（Java 21），喺 Releases 下載 `mc_stock_market-1.6.1.jar` 放落 `mods/` 資料夾就得；由源碼編譯兼跑晒全部 21 項單元測試（包埋 10,000 週期穩定性模擬同四語言嚴格校驗）：
  ```bash
  ./gradlew clean test build
  ```

---

## License

This project is licensed under the **MIT License**.
