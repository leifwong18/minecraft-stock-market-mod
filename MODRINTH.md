# MC Stock Market

**A dynamic stock market, Central Bank AMM FX pool, commercial banking, 2D multi-block OLED LED walls, and survival-linked financial ecosystem for Minecraft `1.21.1` (NeoForge).**

> **Requires**: Minecraft `1.21.1` · NeoForge `21.1+` · Java `21` · Required on **both Client & Server**.  
> **Built-in Languages (4)**: English (`en_us`) · 简体中文 (`zh_cn`) · 繁體中文-台灣 (`zh_tw`) · 粵語 / 繁體中文-香港 (`zh_hk`)

---

## Core Highlights

### 1. Four Dedicated Financial Halls (Crisp MC-Native UI)
Switch seamlessly at the top of the window (`E` or `ESC` to close instantly) with live green/red status banners:
- **Stock Exchange**: Live 40-bar OHLC candlesticks (unlockable `MA5` & `MA10`), `Custom Input + MAX` order desk, **Long / Short** trading, **1x / 2x / 3x / 5x** leverage, **T+0** instant settlement, Lv.0 rookie shorting, offline **Take-Profit / Stop-Loss** limit orders, **Corporate Physical Supply Orders**, and full trade logs.
- **Central Bank FX Hall**: Two-way AMM stepped-slippage swaps between **Emeralds (`EMR/CR`)**, **Diamonds (`DIA/CR`)**, **Netherite Ingots (`NET/CR`)**, and Credits (`CR`) — plus `CR`-settled FX Long/Short leveraged contracts.
- **Commercial Bank Loans**: Rank-scaled credit limits, 7-day loan terms (`2%` daily / `5%` overdue interest), online overdue asset seizure (`Cash → Stocks → Inventory`, with **Portable Stock Terminal permanently exempt**), and Iron Golem Debt Collectors.
- **My Positions Hall**: Full-width portfolio desk managing all spot shares, leveraged/short stock positions, and FX contracts with live PnL and one-click close.

Every new player joins with **200 CR** starting capital and an auto-granted **10-chapter multilingual Play Guide Book**.

---

### 2. Items, Blocks & Villager Profession
All items feature original 16×16 pixel-art textures and survival recipes:
- **Portable Stock Terminal (`stock_phone`)**: Right-click anywhere to open the halls; permanently exempt from loan seizure.
- **Stock Terminal Block (`stock_terminal`)**: Placeable trading desk & workstation for **Securities Broker** villagers.
- **Wall LED Market Board (`stock_led_board`)**: Seamlessly tiles up to **`6×4`** fullbright OLED dark-glass walls (`96`-block view distance).
  - **Right-Click**: Cycle 3 live modes across the entire wall — **Market Overview** (stock cards + glowing mini sparklines + FX strip + scrolling news), **Single-Stock 3D K-Line Wall** (candlesticks + live price + redstone threshold line), and **Central Bank FX Wall**.
  - **Shift + Right-Click**: Cycle focused ticker (`DSM..ETF / FX / BREAKER`).
  - **Redstone Dust + Right-Click**: Cycle Redstone Alert mode (`OFF / BELOW -10% / ABOVE +10% / LIMIT`) with strength-15 redstone & comparator analog output.
- **Physical Stock Certificates (`stock_certificate`)**: Right-click a blank cert to open `[Supply & Perks]`, or **Shift + Right-Click** to quick-issue 1 share of your largest holding. Glowing issued certificates can be displayed in Item Frames or traded face-to-face and redeem on Right-Click.
- **Securities Broker Villager**: Balanced Tier 1–5 trades, Shift+Empty-Hand FX Hall shortcut, and **75%-accurate Insider Tips** for 3 Emeralds.

---

### 3. Six Listed Companies, MC-600 ETF & Survival Feedback
Hold `≥ 20` unlocked shares OR `≥ 2,000 CR` market value (with no overdue loan) to qualify as a **Major Shareholder**. All shareholder perks and Super-Bull bonuses apply **100% reliably**:

| Ticker | Company | Corporate Supply Order (`100%` `+45` boost, 2/day) | Major Shareholder & Super-Bull (`≥ 140 CR`) Perks |
| :---: | :--- | :--- | :--- |
| **DSM** | Deepslate Mining | 32 Iron Ingots → `+95 CR` | Haste I/II, bonus ore drops (`50%` major / `25%` server), mining & smelting XP |
| **IGS** | Iron Golem Security | 32 Arrows → `+100 CR` | Resistance I, Golem bodyguards, `+2/+5 CR` mob bounties, `<30%` HP emergency shield |
| **BKC** | Block Construction | 64 Stone Bricks → `+80 CR` | Native `+1.5 / +2.5` block interaction reach, `14% / 25%` block rebate, `+8 CR` per 32 blocks |
| **EEX** | End Express | 8 Ender Pearls → `+120 CR` | Speed I/II, Jump II, zero Ender Pearl fall damage, `35%` pearl & Elytra firework savings |
| **VAG** | Villager AgriFood | 32 Wheat → `+85 CR` | `35%` slower hunger, **2× mature crops**, auto-feed, `40%` twin baby animals |
| **RST** | Redstone Tech | 16 Redstone Blocks → `+110 CR` | `-40%` enchanting level cost, `+65%` bonus XP |
| **ETF** | MC-600 Index ETF | Equal-weighted avg of 6 stocks | Hero of the Village I + Luck I; Golden Age (`≥ 135 CR`) grants server-wide perks & `+1 CR` tips |

---

### 4. Dual-Engine Quantitative Pricing & Probabilistic Survival Triggers
- **Calm Real-Time Pacing**: Live quotes tick every **2s** (`40 ticks`), closing a new OHLC candle every **15s** (`300 ticks`), with **24 pre-seeded historical candles** on fresh worlds.
- **Autonomous Market Dynamics**: Independent 5-state regimes (`SIDEWAYS 25%`, `SLOW_BULL 25%`, `SLOW_BEAR 20%`, `CRAZY_BULL 15%`, `CRASH_PANIC 15%`), institutional sector rotation (`★` hot stock every `2.5–4 min`), profit-taking above `180 CR`, dip-buying below `40 CR`, `±12%` limit cap (`±6%` for `*ST`), weekly earnings gaps & cash dividends (`1.5%` stocks / `1.7%` ETF), circuit breakers, and `*ST` / bankruptcy restructuring.
- **Core Settlement Formula**:
  `ΔR = clamp(r_noise + 0.75 * μ_regime + r_rot + 0.085 * tanh(S / 55) + 0.010 * ln(100 / max(5, P)) + r_inst, -L, +L)`
- **Probabilistic Gameplay Binding** (with Silk Touch immunity, 512-block place-break anti-farm cache, and 60s rolling diminishing returns):
  - **28% (High-Freq)**: Mining ores (`DSM` / `RST`), harvesting crops (`VAG`), basic food (`VAG`), placing/breaking blocks (`BKC` / `RST`), regular mobs (`IGS`).
  - **35% (Trade)**: Villager trades (`VAG +4` / `BKC +3`).
  - **50% (Mid-Tier)**: Emerald ore, crafting gear/redstone/bricks, anvil repairs, smelting ingots, fishing, gourmet food, livestock, Endermen/Shulkers.
  - **58% (Rare)**: Diamonds & Ancient Debris, Shulker Boxes, enchanting, breeding, dimension travel, Creeper & TNT explosions.
  - **78% (Milestone)**: Placing Beacons, sleeping through night, player deaths, slaying the Ender Dragon / Wither / Warden.
  - **100% (Contract)**: Corporate Physical Supply Orders (`+45` guaranteed boost + `80–120 CR`).

---

### 5. Commands
- **Player**: `/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **Admin**: `/stock admin step|setprice|sentiment|news|earnings|st|breaker|fx|debt|give|reset`

---

<details>
<summary><b>中文简介（简体中文 / 繁體中文 / 粵語）— 点击展开</b></summary>

**MC Stock Market** 是一款面向 **Minecraft `1.21.1`（NeoForge）** 的动态股市与量化金融生态 Mod，完整内置 **简体中文 (`zh_cn`)、繁體中文-台灣 (`zh_tw`)、粵語/繁體中文-香港 (`zh_hk`)、English (`en_us`)** 四套本地化词库与 11 张原创 16×16 像素贴图。

- **四大独立大厅**：`[证券交易所]` · `[央行外汇]` · `[商业银行贷款]` · `[我的持仓]`，原生 MC 风格无模糊 UI，按 `E` 或 `ESC` 秒关，顶部绿/红即时反馈横幅；开局即赠 **200 CR** 与 **10 章节多语言《游玩向导》**。
- **双引擎实时行情**：每 **2 秒**温和实时跳动，每 **15 秒**收盘定型一根 OHLC K 线（新存档预填 24 根历史走势），支持自主市场趋势、机构板块轮动、高位止盈与低位抄底，全面 **T+0 即买即卖** 且 **Lv.0 新手可直接做空**（最高 `5x` 杠杆，离线防爆仓保护）。
- **概率生存联动 + 大股东反哺**：挖矿、建造、交易、打怪、附魔、跨维度、击杀 Boss 等 36 项生存行为按稀有度概率（`28%~78%`）影响对应公司股价，企业实物供货订单 `100%` 强力拉升基本面；大股东（`≥ 20` 股或市值 `≥ 2,000 CR`）稳定享有急迫、建造手长 `+1.5/+2.5` 格、双倍作物、省珍珠/烟花、附魔减耗、杀怪赏金与救命护盾等真实原版生存特权。
- **2D `6×4` 三模式墙面 LED 巨幕**：全亮 OLED 黑玻无缝拼屏，右键切换「全市场总览（含发光迷你折线）/ 单股 3D K 线大屏（含红石警戒线）/ 央行外汇大屏」，潜行+右键换股票，手持红石粉设 15 级红石告警与比较器模拟输出。
- **央行外汇、商业贷款、实体股权证与经纪人**：支持绿宝石/钻石/下界合金 AMM 阶梯滑点兑换与外汇杠杆合约；7 日商业贷款与逾期清包/催收员；空白股权证右键直达签发页、潜行+右键一键印 1 股；证券经纪人村民提供 1~5 级公平交易与 75% 准确率内幕线报。

完整数学公式与 36 项事件概率明细表请参阅 GitHub 仓库主页 `README.md`。

</details>
