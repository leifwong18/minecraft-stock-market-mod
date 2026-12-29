# MC Stock Market

**A dynamic stock market, Central Bank AMM FX pool, commercial banking, 2D multi-block OLED LED walls, and survival-linked financial ecosystem for Minecraft `1.21.1` (NeoForge).**

> **Requirements**: Minecraft `1.21.1` · NeoForge `21.1+` · Java `21` · Required on **both Client & Server**.  
> **Built-in Languages (4)**: English (`en_us`) · 简体中文 (`zh_cn`) · 繁體中文-台灣 (`zh_tw`) · 粵語 / 繁體中文-香港 (`zh_hk`)  
> **中文完整介绍请拉至底部展开**（简体中文 / 繁體中文-台灣 / 粵語-香港 内容与英文 **100% 完全一致**）

---

## 1. Four Dedicated Financial Halls (Crisp MC-Native UI)

Switch seamlessly via top tabs (`E` or `ESC` to close instantly) with live green/red status banners for every action:

- **Stock Exchange**:
  - **`[Trade]`**: Live 40-bar OHLC candlesticks (`Lv.2+` unlocks `MA5`, `Lv.3+` unlocks `MA10`), pulsing live quotes, and AI macro news ticker; streamlined `Custom Input + MAX` order desk supporting **Long / Short**, **Spot 1x / 2x / 3x / 5x** leverage, **T+0** instant trading, and **Lv.0 rookie shorting**.
  - **`[Orders]`**: **Take-Profit** and **Stop-Loss** limit sell orders that execute automatically even while offline (with an offline summary on next login).
  - **`[Supply & Perks]`**: Daily **Corporate Physical Supply Orders**, Major Shareholder perk status, and Stock Certificate withdrawal.
  - **`[Log]`**: Last 20 trades across spot, shorts, FX, dividends, and supply deliveries.
- **Central Bank FX Hall**: Two-way AMM stepped-slippage swaps between **Emeralds (`EMR/CR`)**, **Diamonds (`DIA/CR`)**, **Netherite Ingots (`NET/CR`)**, and Credits (`CR`), plus `CR`-settled **FX Long / Short** leveraged contracts (up to `5x`).
- **Commercial Bank Loans**: Rank-scaled credit limits, 7-day loan terms (`2%` daily / `5%` overdue interest), custom borrow/repay, online overdue asset seizure (`Cash → Stocks → Inventory`, with **Portable Stock Terminal permanently exempt**), and Iron Golem Debt Collectors.
- **My Positions Hall**: Full-width portfolio desk managing all spot shares, leveraged/short stock positions, and FX contracts with live PnL and one-click close / close-all.

> Every new player starts with **200 CR** and an auto-granted **10-chapter multilingual Play Guide Book**.

---

## 2. Items, Blocks, Crafting Recipes & Villager NPC

Includes 11 original 16×16 Minecraft pixel-art textures, all craftable in vanilla survival:

| Item / Block | Crafting Recipe | Purpose & Interaction |
| :--- | :--- | :--- |
| **Portable Stock Terminal** (`stock_phone`) | 5× Iron Ingot + 1× Glass Pane + 1× Redstone + 1× Emerald | Right-Click anywhere to open the halls; **permanently exempt from overdue loan seizure**. |
| **Stock Terminal Block** (`stock_terminal`) | 6× Iron Block + 1× Glass + 1× Stock Phone + 1× Redstone Block | Place in your base to open the exchange; doubles as the **Securities Broker villager workstation**. |
| **Wall LED Market Board** (`stock_led_board`) | 5× Iron Ingot + 1× Glowstone Dust + 2× Redstone + 1× Comparator (yields `2`) | Seamlessly tiles up to **`6×4`** fullbright OLED dark-glass walls (`96`-block view distance). **Right-Click**: cycles 3 live modes across the wall (Market Overview w/ mini sparklines · Single-Stock 3D K-Line w/ redstone alert line · Central Bank FX Wall); **Shift+Right-Click**: cycles focused ticker; **Redstone Dust**: cycles alert mode (`OFF / BELOW -10% / ABOVE +10% / LIMIT`, power-15 + comparator output); placing another panel expands seamlessly and inherits settings. |
| **Physical Stock Certificate** (`stock_certificate`) | Withdrawn via `[Supply & Perks]` or `/stock cert withdraw` | **Blank Cert**: Right-Click opens `[Supply & Perks]`; **Shift+Right-Click** consumes 1 blank cert to quick-issue 1 share of your largest holding. **Issued Cert** (glowing): display in Item Frames or trade face-to-face; drops on death; Right-Click to redeem. |
| **MC Stock Play Guide** (`stock_guide_book`) | Auto-granted on first join (or 1× Book + 1× Emerald) | 10-chapter interactive multilingual handbook with scroll-wheel & `←/→` navigation. |
| **Securities Broker Villager** (NPC) | Place a `Stock Terminal` beside an unemployed villager | **Right-Click**: balanced Tier 1–5 trades (books, spyglass, XP bottles, golden apples, fireworks). **Shift+Empty-Hand**: opens FX Hall. **Shift+3 Emeralds**: buys a **75%-accurate Insider Tip**! |

---

## 3. Six Listed Companies, MC-600 ETF & Survival Feedback

**Major Shareholder Qualification** (no overdue loan): `Unlocked Shares ≥ 20` OR `Unlocked Shares × Price ≥ 2,000 CR`. All shareholder perks, Super-Bull bonuses, and Corporate Supply Orders apply **100% reliably**:

| Ticker | Company | Sector | Corporate Supply Order (`100%` `+45` boost, 2/day) | Base Major Shareholder Perks | Super-Bull Tier-2 (`≥ 140 CR` / ETF `≥ 135 CR`) |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | Deepslate Mining | Mining | 32 Iron Ingots → `+95 CR` | Haste I (`Y<0` → II) + `30%` chance `+4` mining XP | Haste II + bonus ore drops (`50%` major / `25%` server) + smelting XP (`≤ 65 CR`: `5%` underground fatigue for non-holders) |
| **IGS** | Iron Golem Security | Security | 32 Arrows → `+100 CR` | Resistance I + 18-block Golem guard + `+2 CR` mob bounty + `<30%` HP emergency shield (90s CD) | Periodic Absorption I + mob bounty raised to `+5 CR` |
| **BKC** | Block Construction | Building | 64 Stone Bricks → `+80 CR` | Native 1.21.1 `+1.5` block reach + build Haste I + `14%` block rebate | Reach `+2.5` blocks + `25%` block rebate + `+8 CR` subsidy every 32 blocks |
| **EEX** | End Express | Logistics | 8 Ender Pearls → `+120 CR` | Speed I + zero pearl fall damage + pearl/firework savings | Speed II + Jump II + `35%` pearl & Elytra firework conservation |
| **VAG** | Villager AgriFood | Farming | 32 Wheat → `+85 CR` | `35%` slower hunger + **guaranteed 2× mature crops** | Passive hunger regen + `40%` twin baby animals |
| **RST** | Redstone Tech | Tech | 16 Redstone Blocks → `+110 CR` | Lower enchanting cost + bonus XP | `-40%` enchanting level cost + `+65%` bonus XP |
| **ETF** | MC-600 Index ETF | Index | — (equal-weighted avg of 6 stocks) | Hero of the Village I + Luck I | **Golden Age**: server-wide Hero I + Luck I + `+1 CR` bonus on mining/fishing/mob kills |

> Realizing `≥ 300 CR` profit on a single trade or ranking up launches celebratory fireworks (`+15` XP); margin liquidation triggers thunder and 10s of Weakness I.

---

## 4. Dual-Engine Quantitative Pricing & Formulas

- **Calm Real-Time Clocks**: Live micro-ticks every **2s** (`40 ticks`, `live_refresh_ticks`), closed OHLC candles every **15s** (`300 ticks`, `kline_candle_ticks`), with **24 historical candles** pre-seeded on fresh worlds.
- **2s Micro-Tick**: `Δr_micro = clamp(r_noise + 0.08 * μ_regime + r_rot + 0.010 * tanh(S / 60), -0.012, +0.012)`, `S_next = 0.96 * S` (Hot `★` `+0.0014`, Cold `-0.0012`).
- **15s Candle Settlement**: `ΔR = clamp(r_noise + 0.75 * μ_regime + r_rot + 0.085 * tanh(S / 55) + 0.010 * ln(100 / max(5, P)) + r_inst, -L, +L)`
  - Noise: `clamp(N(0,1) * 0.015 * σ_regime, -0.045, +0.045)` · Sector rotation every `10–16` candles (`+0.008` Hot / `-0.007` Cold) · Institutional rebalance: `-min(0.028, (P-180)/1600)` above `180 CR`, `+min(0.025, (40-P)/950)` below `40 CR` (non-ST) · Limit `L`: `±12%` normal / `±6%` `*ST` · Sentiment retains `55%` inertia · `P_ETF = (DSM + IGS + BKC + EEX + VAG + RST) / 6`.
- **5 Autonomous Market Regimes (re-rolled every `10–18` candles)**: `SIDEWAYS` (`25%`, `μ=0`, `σ=1.00×`) · `SLOW_BULL` (`25%`, `+0.012`, `1.15×`) · `SLOW_BEAR` (`20%`, `-0.012`, `1.15×`) · `CRAZY_BULL` (`15%`, `+0.028`, `1.45×`) · `CRASH_PANIC` (`15%`, `-0.026`, `1.50×`).
- **Anti-Exploit Guards**: Silk Touch mining ignored · `512`-block LRU cache blocks place-break loops · **60s rolling diminishing returns** (`0–50`: `100%`, `50–100`: `30%`, `>100`: `0%`) · Adaptive player caps `SOLO (±65, env 2.5×)` / `SMALL (±45, 1.6×)` / `MULTI (±30, 1.1×)` · Gentle `25%` SEC windfall tax only on single sales with `profit > 400 CR` and `≥ 80%` self-pumped sentiment.

---

## 5. Probabilistic Survival-to-Market Triggers

Survival actions roll by rarity tier; when triggered, the ActionBar shows estimated impact `estPct = 11% * tanh(S_applied / 55)`:

| Tier | Chance | Survival Actions | Target & Raw Sentiment (`ΔS`) |
| :--- | :---: | :--- | :--- |
| **High-Freq** | **28%** | Coal/Copper/Lapis ore · Iron/Gold ore · Redstone ore · Mature crops · Basic food · Building blocks · Breaking bricks/glass · Breaking redstone · Regular hostile mobs | `DSM -2.5/-5.5` · `RST -6.0` · `VAG -3.5/+6.0` · `BKC +2.5/-2.0` · `RST -6.0` · `IGS -4.0` |
| **Trade** | **35%** | Any Villager trade | `VAG +4.0` & `BKC +3.0` |
| **Mid-Tier** | **50%** | Emerald ore · Placing redstone · Crafting tools/armor/shield · Crafting redstone · Crafting stone/glass · Anvil repair · Smelting ingots · Fishing · Gourmet food · Livestock slaughter · Killing Endermen/Shulkers | `DSM -8/+10..50/+15/+2.5×qty` · `RST +8/+12` · `BKC +7` · `VAG +12/+14/-6.5` · `EEX -7.5` |
| **Rare** | **58%** | Diamond ore · Ancient Debris · Shulker Box · Enchanting (`<4`/`≥4` lvls) · Breeding · Dimension travel · Creeper blast · TNT blast | `DSM -20/-40` · `EEX +20/+30` · `RST +18/+38` · `VAG +16` · `IGS +25×env` · `BKC +12/+38×env` |
| **Milestone** | **78%** | Placing Beacon · Sleeping night · Mob kills player · Fall / Nether-End death · Slaying Ender Dragon · Slaying Wither / Warden | `DSM +65/+45×env` · `IGS -28/+45×env/-75×env/-80×env` · `EEX -35/-55/+130×env` |
| **Contract** | **100%** | **Corporate Physical Supply Orders** (max 2/stock/day) | Target Stock **`+45.0`** (guaranteed + `80–120 CR`) |

> **Environment & FX Cross-Impacts**: Nightfall `VAG +15×env` · Full Moon `IGS +20×env` · New Moon `IGS -15×env` · Village Raid `IGS +45×env` · Thunderstorm `RST -10×env` · Low building (`<20`/cycle) `BKC -8.0` · FX Diamond deposits apply `-2.0/gem` to `DSM`; Emerald deposits apply `+0.2/gem` to `VAG`.

---

## 6. FX (AMM), Margin, Ranks, Loans, Earnings, Breakers & Redstone

- **Central Bank FX AMM**: `Spot(I) = clamp(R_base * exp(-k * I / Scale), R_min, R_max)` with per-unit midpoint slippage (`I+0.5` deposit / `I-0.5` withdraw), over-soft-cap `2k` + `5%` tax, and `0.92` cycle decay + safe-haven diamond demand:
  - `EMR/CR` (`10 CR`, `[4, 22]`, `k=0.32`, `Scale=256`, fees `1.2%/1.5%`, cap `192`/`128`)
  - `DIA/CR` (`100 CR`, `[50, 240]`, `k=0.28`, `Scale=64`, fees `1.0%/1.2%`, cap `48`/`32`)
  - `NET/CR` (`800 CR`, `[450, 1650]`, `k=0.25`, `Scale=16`, fees `1.0%/1.5%`, cap `12`/`8`)
- **Taxes, Margin & 85% Online Liquidation**: Spot buy `0.3%`, sell `0.8% × Rank Multiplier` (FIFO); FX contract fee `0.2%`; `Margin = P_entry * Q / Leverage`; online-only liquidation at `PnL ≤ -0.85 * Margin` (strict offline protection), shortfalls roll into 1-day grace debt.
- **5-Tier Trader Ranks**: `Lv.0` (`0 CR`, `1k` loan, 3 orders, `2x`) → `Lv.1` (`5k`, `3k` loan, 5 orders, `90%` tax, `3x`) → `Lv.2` (`25k`, `10k` loan, 8 orders, `80%` tax, `5x`, `MA5`) → `Lv.3` (`100k`, `30k` loan, 12 orders, `70%` tax, `5x`, `MA10`) → `Lv.4` (`500k`, `100k` loan, unlimited, `50%` tax, `5x`, VIP login broadcast).
- **Weekly Earnings, Dividends, Breakers, ST & LED Comparator**:
  - Earnings Gap (every 7 MC days): `Gap = clamp(0.08 * (E_actual - E_expected) / max(50, |E_expected| + 50), -12%, +12%)`; weekly cash dividends `1.5%` stocks / `1.7%` ETF.
  - Circuit Breaker: `≥ 3` stocks `≤ -10%` OR ETF `≤ -7.5%` → `3`-cycle halt.
  - `*ST` & Bankruptcy: 10 cycles `< 10 CR` tags `*ST` (`±6%`, clears `≥ 15 CR`); 10 `*ST` cycles `< 6 CR` restructures (50% payout & reset to `100 CR`).
  - LED Comparator Signal: `Analog = clamp(round((P - 0.5 * P_base) / (1.5 * P_base) * 15), 0, 15)`.

---

## 7. Commands

- **Player**: `/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **Admin**: `/stock admin step|setprice|sentiment|news|earnings|st|breaker|fx|debt|give|reset`

---

<details>
<summary><b>简体中文完整介绍（与英文版 100% 内容一致）— 点击展开</b></summary>

**MC Stock Market** 是一款为 **Minecraft `1.21.1`（NeoForge）** 打造的完整动态股市、央行 AMM 外汇池、商业银行、2D 多方块 OLED LED 巨幕与生存联动金融生态 Mod（客户端与服务端均需安装；内置 `en_us`、`zh_cn`、`zh_tw`、`zh_hk` 四语言）。

### 1. 四大独立金融大厅（原生 MC 风格无模糊 UI）
顶部页签一键切换（按 `E` 或 `ESC` 秒关），每次操作顶部弹出绿/红即时状态横幅：
- **证券交易所**：
  - **【交易】**：实时 40 根 OHLC 蜡烛图（`Lv.2+` 解锁 `MA5`，`Lv.3+` 解锁 `MA10`）、脉冲实时报价与 AI 宏观滚动新闻；精简 `自定义数量 + MAX` 下单区，支持 **做多 / 做空**、**现货 1x / 2x / 3x / 5x** 杠杆、**T+0** 即买即卖与 **Lv.0 新手直接做空**。
  - **【挂单】**：**止盈** 与 **止损** 限价卖单，离线也会自动成交并在下次上线播报摘要。
  - **【实业与特权】**：每日 **企业实物供货订单**、大股东特权状态与实体股权证提取。
  - **【记录】**：最近 20 笔买卖、做空、外汇、分红与供货流水。
- **央行外汇大厅**：**绿宝石 (`EMR/CR`)**、**钻石 (`DIA/CR`)**、**下界合金锭 (`NET/CR`)** 与信用点 (`CR`) 双向 AMM 阶梯滑点实物兑换，以及 `CR` 本位 **外汇做多 / 做空** 杠杆合约（最高 `5x`）。
- **商业银行贷款大厅**：随段位提升的信贷额度、7 日期限（正常日息 `2%` / 逾期 `5%`）、自定义借还款、在线逾期按序清包抵债（`现金 → 股票 → 背包`，**便携股市终端永久豁免**）与铁傀儡催收员。
- **我的持仓大厅**：宽屏总览全部股票现货、股票杠杆/做空仓位与外汇合约，实时盈亏与一键平仓/全平。

> 每位新玩家开局即赠 **200 CR** 启动资金与 **10 章节多语言《游玩向导》**。

### 2. 物品、方块、合成配方与证券经纪人 NPC
内置 11 张原创 16×16 MC 像素贴图，全部支持原版生存合成：

| 物品 / 方块 | 合成配方 | 核心用途与交互方式 |
| :--- | :--- | :--- |
| **便携股市终端** (`stock_phone`) | 铁锭 ×5 + 玻璃板 ×1 + 红石 ×1 + 绿宝石 ×1 | 随时随地右键打开金融大厅；**贷款逾期清包抵债唯一永久豁免物品**。 |
| **交易所终端机** (`stock_terminal`) | 铁块 ×6 + 玻璃 ×1 + 便携股市终端 ×1 + 红石块 ×1 | 放置基地右键打开交易所；同时作为 **证券经纪人村民的工作站点**。 |
| **墙面大盘 LED 屏** (`stock_led_board`) | 铁锭 ×5 + 萤石粉 ×1 + 红石 ×2 + 比较器 ×1（产出 `2` 块） | 支持最大 **`6×4`** 全亮 OLED 黑玻无缝拼屏（视距 `96` 格）。**普通右键**：整墙切换 3 种模式（全市场总览+迷你折线 / 单股 3D K 线+红石警戒线 / 央行外汇大屏）；**潜行+右键**：切换聚焦标的；**持红石粉右键**：切换告警模式（`OFF / BELOW -10% / ABOVE +10% / LIMIT`，15 级红石+比较器输出）；持 LED 屏紧贴放置直接无缝扩屏并继承设置。 |
| **实体股权证** (`stock_certificate`) | 通过【实业与特权】或 `/stock cert withdraw` 提取 | **空白证**：右键打开【实业与特权】；**潜行+右键**消耗 1 张空白证一键印制持股最多股票的 1 股。**已签发证**（附魔发光）：可展示框展示或面对面交易，死亡掉落，右键即刻兑现。 |
| **《MC 股市游玩向导》** (`stock_guide_book`) | 首次进服自动赠送（或 书 ×1 + 绿宝石 ×1） | 10 章节多语言交互式手册，支持滚轮与 `←/→` 翻页。 |
| **证券经纪人村民**（NPC） | 在无业村民旁放置「交易所终端机」转职 | **普通右键**：1~5 级平衡交易（书、望远镜、附魔之瓶、金苹果、烟花）。**潜行+空手**：直达外汇大厅。**潜行+3 颗绿宝石**：购买 **75% 准确率** 独家内幕线报！ |

### 3. 六大上市企业、MC-600 指数基金与生存反哺
**大股东判定**（未逾期）：`已解锁持股 ≥ 20 股` 或 `已解锁持股 × 股价 ≥ 2,000 CR`。所有大股东特权、超级牛市加成与供货订单均为 **100% 稳定生效**：

| 代码 | 公司名称 | 赛道 | 企业实物供货订单（`100%` 利好 `+45`，每日 2 单） | 常规大股东特权 | 超级牛市二阶强化（`≥ 140 CR` / ETF `≥ 135 CR`） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩矿业 | 采矿 | 32 铁锭 → `+95 CR` | 急迫 I（`Y<0` → II）+ 挖矿 `30%` 额外 `+4` 经验 | 急迫 II + 额外掉矿石（大股东 `50%` / 全服 `25%`）+ 冶炼经验（`≤ 65 CR` 地下非股东 `5%` 挖掘疲劳） |
| **IGS** | 铁傀儡安保 | 安保 | 32 箭 → `+100 CR` | 抗性 I + 18 格铁傀儡护卫 + `+2 CR` 杀怪赏金 + `<30%` 血救命护盾（90 秒冷却） | 周期性伤害吸收 I + 杀怪赏金升至 `+5 CR` |
| **BKC** | 方块建工 | 建筑 | 64 石砖 → `+80 CR` | 原生 1.21.1 `+1.5` 格建造手长 + 建造急迫 I + `14%` 省方块 | 手长 `+2.5` 格 + `25%` 省方块 + 每放 32 格发 `+8 CR` 补贴 |
| **EEX** | 末地速运 | 物流 | 8 末影珍珠 → `+120 CR` | 迅捷 I + 末影珍珠免摔伤 + 省珍珠/烟花 | 迅捷 II + 跳跃 II + `35%` 省末影珍珠与鞘翅烟花 |
| **VAG** | 村民农食 | 农业 | 32 小麦 → `+85 CR` | 饥饿消耗减 `35%` + **成熟作物必定双倍** | 自动慢回饱食度 + 动物繁殖 `40%` 生双胞胎 |
| **RST** | 红石科技 | 科技 | 16 红石块 → `+110 CR` | 附魔消耗减免 + 经验提升 | `-40%` 附魔等级消耗 + `+65%` 额外经验 |
| **ETF** | MC-600 指数基金 | 指数 | —（等权跟踪 6 股均价） | 村庄英雄 I + 幸运 I | **黄金时代**：全服享村庄英雄 I + 幸运 I，挖矿/钓鱼/杀怪额外 `+1 CR` |

> 单笔盈利 `≥ 300 CR` 或晋升段位燃放庆典烟花（`+15` 经验）；爆仓触发雷鸣与 10 秒虚弱 I。

### 4. 双引擎量化定价与数学公式
- **舒缓实时节拍**：每 **2 秒**（`40 ticks`，`live_refresh_ticks`）微波动，每 **15 秒**（`300 ticks`，`kline_candle_ticks`）收盘 1 根 OHLC K 线，新存档预填 **24 根** 历史走势。
- **2 秒微波动**：`Δr_micro = clamp(r_noise + 0.08 * μ_regime + r_rot + 0.010 * tanh(S / 60), -0.012, +0.012)`，`S_next = 0.96 * S`（热门 `★` `+0.0014`，冷门 `-0.0012`）。
- **15 秒 K 线收盘**：`ΔR = clamp(r_noise + 0.75 * μ_regime + r_rot + 0.085 * tanh(S / 55) + 0.010 * ln(100 / max(5, P)) + r_inst, -L, +L)`
  - 噪波 `clamp(N(0,1) * 0.015 * σ_regime, -0.045, +0.045)` · 每 `10~16` 根 K 线板块轮动（热 `+0.008` / 冷 `-0.007`）· 机构止盈/抄底：`> 180 CR` 取 `-min(0.028, (P-180)/1600)`，`< 40 CR`（非 ST）取 `+min(0.025, (40-P)/950)` · 涨跌停 `L`：正常 `±12%` / `*ST` `±6%` · 情绪保留 `55%` 惯性 · `P_ETF = (DSM + IGS + BKC + EEX + VAG + RST) / 6`。
- **5 种自主市场趋势（每 `10~18` 根重抽）**：`SIDEWAYS`（`25%`, `μ=0`, `σ=1.00×`）· `SLOW_BULL`（`25%`, `+0.012`, `1.15×`）· `SLOW_BEAR`（`20%`, `-0.012`, `1.15×`）· `CRAZY_BULL`（`15%`, `+0.028`, `1.45×`）· `CRASH_PANIC`（`15%`, `-0.026`, `1.50×`）。
- **防刷屏机制**：精准采集挖矿免疫 · `512` 格放拆防刷缓存 · **60 秒滚动边际递减**（`0~50` 生效 `100%`，`50~100` 为 `30%`，`>100` 为 `0%`）· 自适应人数上限 `SOLO (±65, env 2.5×)` / `SMALL (±45, 1.6×)` / `MULTI (±30, 1.1×)` · 温和 `25%` 暴利调节税仅针对单笔盈利 `> 400 CR` 且自身情绪占比 `≥ 80%` 的极端自拉盘。

### 5. 生存行为概率联动明细
按稀有度概率触发，命中时底部 ActionBar 估算涨跌幅 `estPct = 11% * tanh(S_applied / 55)`：

| 档位 | 概率 | 生存游戏行为 | 影响标的与原始情绪 (`ΔS`) |
| :--- | :---: | :--- | :--- |
| **高频日常** | **28%** | 挖煤/铜/青金石矿 · 挖铁/金矿 · 挖红石矿 · 收成熟作物 · 吃普通食物 · 放建筑方块 · 拆石砖/玻璃 · 拆红石 · 杀普通怪物 | `DSM -2.5/-5.5` · `RST -6.0` · `VAG -3.5/+6.0` · `BKC +2.5/-2.0` · `RST -6.0` · `IGS -4.0` |
| **交易联动** | **35%** | 任意村民交易 | `VAG +4.0` & `BKC +3.0` |
| **中频进阶** | **50%** | 挖绿宝石矿 · 放红石 · 合成工具/护甲/盾 · 合成红石 · 合成石砖/玻璃 · 铁砧修复 · 熔炼矿锭 · 钓鱼 · 吃高级食物 · 宰杀牲畜 · 杀末影人/潜影贝 | `DSM -8/+10..50/+15/+2.5×数` · `RST +8/+12` · `BKC +7` · `VAG +12/+14/-6.5` · `EEX -7.5` |
| **稀有高值** | **58%** | 挖钻石矿 · 挖远古残骸 · 放潜影盒 · 附魔（`<4`/`≥4` 级）· 繁殖 · 跨维度 · 苦力怕爆炸 · TNT 爆破 | `DSM -20/-40` · `EEX +20/+30` · `RST +18/+38` · `VAG +16` · `IGS +25×env` · `BKC +12/+38×env` |
| **全服大事** | **78%** | 放信标 · 睡觉跳夜 · 玩家被怪杀 · 摔死/异界阵亡 · 击杀末影龙 · 击杀凋灵/监守者 | `DSM +65/+45×env` · `IGS -28/+45×env/-75×env/-80×env` · `EEX -35/-55/+130×env` |
| **商业合同** | **100%** | **企业实物供货订单**（每股每日限 2 单） | 对应个股 **`+45.0`**（必触发 + `80~120 CR`） |

> **自然环境与外汇反向联动**：入夜 `VAG +15×env` · 满月 `IGS +20×env` · 新月 `IGS -15×env` · 村庄袭击 `IGS +45×env` · 雷暴 `RST -10×env` · 周期低建（`<20` 格）`BKC -8.0` · 央行存入钻石每颗对 `DSM -2.0`，存入绿宝石每颗对 `VAG +0.2`。

### 6. 央行外汇、杠杆、段位、贷款、财报、熔断与红石公式
- **央行外汇 AMM**：`Spot(I) = clamp(R_base * exp(-k * I / Scale), R_min, R_max)`，逐颗中点滑点（存入 `I+0.5` / 取出 `I-0.5`），超软上限 `2k` + `5%` 税，每周期 `0.92` 衰减 + 钻石避险需求：
  - `EMR/CR`（`10 CR`, `[4, 22]`, `k=0.32`, `Scale=256`, 费率 `1.2%/1.5%`, 软上限 `192`/`128`）
  - `DIA/CR`（`100 CR`, `[50, 240]`, `k=0.28`, `Scale=64`, 费率 `1.0%/1.2%`, 软上限 `48`/`32`）
  - `NET/CR`（`800 CR`, `[450, 1650]`, `k=0.25`, `Scale=16`, 费率 `1.0%/1.5%`, 软上限 `12`/`8`）
- **税费、保证金与 85% 在线强平**：现货买 `0.3%`、卖 `0.8% × 段位折扣`（FIFO）；外汇合约费 `0.2%`；`Margin = P_entry * Q / Leverage`；浮亏 `PnL ≤ -0.85 * Margin` 仅在线强平（离线保护），穿仓转 1 日宽限债务。
- **5 级交易员段位**：`Lv.0`（`0 CR`, 贷 `1k`, 3 单, `2x`）→ `Lv.1`（`5k`, 贷 `3k`, 5 单, `90%` 税, `3x`）→ `Lv.2`（`25k`, 贷 `10k`, 8 单, `80%` 税, `5x`, `MA5`）→ `Lv.3`（`100k`, 贷 `30k`, 12 单, `70%` 税, `5x`, `MA10`）→ `Lv.4`（`500k`, 贷 `100k`, 无限, `50%` 税, `5x`, 上线播报）。
- **财报、分红、熔断、ST 与 LED 比较器**：
  - 每 7 日财报跳空：`Gap = clamp(0.08 * (E_actual - E_expected) / max(50, |E_expected| + 50), -12%, +12%)`；每周分红个股 `1.5%` / ETF `1.7%`。
  - 熔断：单周期 `≥ 3` 股 `≤ -10%` 或 ETF `≤ -7.5%` → 暂停 `3` 周期。
  - `*ST` 与破产：连 10 周期 `< 10 CR` 戴帽 `*ST`（`±6%`，`≥ 15 CR` 摘帽）；`*ST` 下连 10 周期 `< 6 CR` 破产重组（5 折清退并重置 `100 CR`）。
  - LED 比较器输出：`Analog = clamp(round((P - 0.5 * P_base) / (1.5 * P_base) * 15), 0, 15)`。

### 7. 常用指令
- **玩家**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **管理员**：`/stock admin step|setprice|sentiment|news|earnings|st|breaker|fx|debt|give|reset`

</details>

<details>
<summary><b>繁體中文（台灣）完整介紹（與英文版 100% 內容一致）— 點擊展開</b></summary>

**MC Stock Market** 是一款為 **Minecraft `1.21.1`（NeoForge）** 打造的完整動態股市、央行 AMM 外匯池、商業銀行、2D 多方塊 OLED LED 大螢幕與生存連動金融生態模組（用戶端與伺服器端皆須安裝；內建 `en_us`、`zh_cn`、`zh_tw`、`zh_hk` 四語言）。

### 1. 四大獨立金融大廳（原版 MC 風格無模糊介面）
頂部頁籤一鍵切換（按 `E` 或 `ESC` 秒關），每次操作頂部彈出綠/紅即時狀態橫幅：
- **證券交易所**：
  - **【交易】**：即時 40 根 OHLC 蠟燭圖（`Lv.2+` 解鎖 `MA5`，`Lv.3+` 解鎖 `MA10`）、脈衝即時報價與 AI 總體滾動新聞；精簡 `自訂數量 + MAX` 下單區，支援 **做多 / 做空**、**現貨 1x / 2x / 3x / 5x** 槓桿、**T+0** 即買即賣與 **Lv.0 新手直接做空**。
  - **【掛單】**：**停利** 與 **停損** 限價賣單，離線也會自動成交並在下次上線播報摘要。
  - **【實業與特權】**：每日 **企業實物供貨訂單**、大股東特權狀態與實體股權證提取。
  - **【紀錄】**：最近 20 筆買賣、做空、外匯、分紅與供貨明細。
- **央行外匯大廳**：**綠寶石 (`EMR/CR`)**、**鑽石 (`DIA/CR`)**、**獄髓錠 (`NET/CR`)** 與信用點 (`CR`) 雙向 AMM 階梯滑價實物兌換，以及 `CR` 本位 **外匯做多 / 做空** 槓桿合約（最高 `5x`）。
- **商業銀行貸款大廳**：隨段位提升的信貸額度、7 日期限（正常日息 `2%` / 逾期 `5%`）、自訂借還款、線上逾期依序清包抵債（`現金 → 股票 → 背包`，**便攜股市終端永久豁免**）與鐵魔像催收員。
- **我的持倉大廳**：寬螢幕總覽全部股票現貨、股票槓桿/做空部位與外匯合約，即時損益與一鍵平倉/全平。

> 每位新玩家開局即贈 **200 CR** 啟動資金與 **10 章節多語言《遊玩指南》**。

### 2. 物品、方塊、合成配方與證券經紀人 NPC
內建 11 張原創 16×16 MC 像素貼圖，全部支援原版生存合成：

| 物品 / 方塊 | 合成配方 | 核心用途與互動方式 |
| :--- | :--- | :--- |
| **便攜股市終端** (`stock_phone`) | 鐵錠 ×5 + 玻璃片 ×1 + 紅石 ×1 + 綠寶石 ×1 | 隨時隨地右鍵開啟金融大廳；**貸款逾期清包抵債唯一永久豁免物品**。 |
| **交易所終端機** (`stock_terminal`) | 鐵方塊 ×6 + 玻璃 ×1 + 便攜股市終端 ×1 + 紅石方塊 ×1 | 放置基地右鍵開啟交易所；同時作為 **證券經紀人村民的工作站方塊**。 |
| **牆面大盤 LED 螢幕** (`stock_led_board`) | 鐵錠 ×5 + 螢石粉 ×1 + 紅石 ×2 + 紅石比較器 ×1（產出 `2` 塊） | 支援最大 **`6×4`** 全亮 OLED 黑玻無縫拼屏（視距 `96` 格）。**普通右鍵**：整牆切換 3 種模式（全市場總覽+迷你折線 / 單股 3D K 線+紅石警戒線 / 央行外匯大螢幕）；**潛行+右鍵**：切換聚焦標的；**持紅石粉右鍵**：切換告警模式（`OFF / BELOW -10% / ABOVE +10% / LIMIT`，15 級紅石+比較器輸出）；持 LED 螢幕緊貼放置直接無縫擴充並繼承設定。 |
| **實體股權證** (`stock_certificate`) | 透過【實業與特權】或 `/stock cert withdraw` 提取 | **空白證**：右鍵開啟【實業與特權】；**潛行+右鍵**消耗 1 張空白證一鍵印製持股最多股票的 1 股。**已簽發證**（附魔發光）：可物品展示框展示或面對面交易，死亡掉落，右鍵即刻兌現。 |
| **《MC 股市遊玩指南》** (`stock_guide_book`) | 首次進服自動贈送（或 書 ×1 + 綠寶石 ×1） | 10 章節多語言互動手冊，支援滾輪與 `←/→` 翻頁。 |
| **證券經紀人村民**（NPC） | 在無業村民旁放置「交易所終端機」轉職 | **普通右鍵**：1~5 級平衡交易（書、望遠鏡、附魔之瓶、金蘋果、煙火）。**潛行+空手**：直達外匯大廳。**潛行+3 顆綠寶石**：購買 **75% 準確率** 獨家內線消息！ |

### 3. 六大上市企業、MC-600 指數基金與生存反哺
**大股東判定**（未逾期）：`已解鎖持股 ≥ 20 股` 或 `已解鎖持股 × 股價 ≥ 2,000 CR`。所有大股東特權、超級牛市加成與供貨訂單皆為 **100% 穩定生效**：

| 代碼 | 公司名稱 | 產業 | 企業實物供貨訂單（`100%` 利多 `+45`，每日 2 單） | 常規大股東特權 | 超級牛市二階強化（`≥ 140 CR` / ETF `≥ 135 CR`） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩礦業 | 採礦 | 32 鐵錠 → `+95 CR` | 挖掘加速 I（`Y<0` → II）+ 挖礦 `30%` 額外 `+4` 經驗 | 挖掘加速 II + 額外掉礦石（大股東 `50%` / 全服 `25%`）+ 熔煉經驗（`≤ 65 CR` 地下非股東 `5%` 挖掘疲勞） |
| **IGS** | 鐵魔像安保 | 安保 | 32 箭矢 → `+100 CR` | 抗性 I + 18 格鐵魔像護衛 + `+2 CR` 殺怪賞金 + `<30%` 血救命護盾（90 秒冷卻） | 週期性傷害吸收 I + 殺怪賞金升至 `+5 CR` |
| **BKC** | 方塊建工 | 建築 | 64 石磚 → `+80 CR` | 原生 1.21.1 `+1.5` 格建造手長 + 建造急迫 I + `14%` 省方塊 | 手長 `+2.5` 格 + `25%` 省方塊 + 每放 32 格發 `+8 CR` 補貼 |
| **EEX** | 終界速運 | 物流 | 8 終界珍珠 → `+120 CR` | 迅捷 I + 終界珍珠免摔傷 + 省珍珠/煙火 | 迅捷 II + 跳躍 II + `35%` 省終界珍珠與鞘翅煙火 |
| **VAG** | 村民農食 | 農業 | 32 小麥 → `+85 CR` | 飢餓消耗減 `35%` + **成熟農作物必定雙倍** | 自動慢回飽食度 + 動物繁殖 `40%` 生雙胞胎 |
| **RST** | 紅石科技 | 科技 | 16 紅石方塊 → `+110 CR` | 附魔消耗減免 + 經驗提升 | `-40%` 附魔等級消耗 + `+65%` 額外經驗 |
| **ETF** | MC-600 指數基金 | 指數 | —（等權追蹤 6 檔均價） | 村莊英雄 I + 幸運 I | **黃金時代**：全服享村莊英雄 I + 幸運 I，挖礦/釣魚/殺怪額外 `+1 CR` |

> 單筆獲利 `≥ 300 CR` 或晉升段位施放慶典煙火（`+15` 經驗）；爆倉觸發雷鳴與 10 秒虛弱 I。

### 4. 雙引擎量化定價與數學公式
- **舒緩即時節拍**：每 **2 秒**（`40 ticks`，`live_refresh_ticks`）微波動，每 **15 秒**（`300 ticks`，`kline_candle_ticks`）收盤 1 根 OHLC K 線，新存檔預填 **24 根** 歷史走勢。
- **2 秒微波動**：`Δr_micro = clamp(r_noise + 0.08 * μ_regime + r_rot + 0.010 * tanh(S / 60), -0.012, +0.012)`，`S_next = 0.96 * S`（熱門 `★` `+0.0014`，冷門 `-0.0012`）。
- **15 秒 K 線收盤**：`ΔR = clamp(r_noise + 0.75 * μ_regime + r_rot + 0.085 * tanh(S / 55) + 0.010 * ln(100 / max(5, P)) + r_inst, -L, +L)`
  - 噪波 `clamp(N(0,1) * 0.015 * σ_regime, -0.045, +0.045)` · 每 `10~16` 根 K 線板塊輪動（熱 `+0.008` / 冷 `-0.007`）· 機構獲利了結/抄底：`> 180 CR` 取 `-min(0.028, (P-180)/1600)`，`< 40 CR`（非 ST）取 `+min(0.025, (40-P)/950)` · 漲跌停 `L`：正常 `±12%` / `*ST` `±6%` · 情緒保留 `55%` 慣性 · `P_ETF = (DSM + IGS + BKC + EEX + VAG + RST) / 6`。
- **5 種自主市場趨勢（每 `10~18` 根重抽）**：`SIDEWAYS`（`25%`, `μ=0`, `σ=1.00×`）· `SLOW_BULL`（`25%`, `+0.012`, `1.15×`）· `SLOW_BEAR`（`20%`, `-0.012`, `1.15×`）· `CRAZY_BULL`（`15%`, `+0.028`, `1.45×`）· `CRASH_PANIC`（`15%`, `-0.026`, `1.50×`）。
- **防洗版機制**：絲綢之觸挖礦免疫 · `512` 格放拆防刷快取 · **60 秒滾動邊際遞減**（`0~50` 生效 `100%`，`50~100` 為 `30%`，`>100` 為 `0%`）· 自適應人數上限 `SOLO (±65, env 2.5×)` / `SMALL (±45, 1.6×)` / `MULTI (±30, 1.1×)` · 溫和 `25%` 暴利調節稅僅針對單筆獲利 `> 400 CR` 且自身情緒佔比 `≥ 80%` 的極端自拉盤。

### 5. 生存行為機率連動明細
依稀有度機率觸發，命中時底部狀態列估算漲跌幅 `estPct = 11% * tanh(S_applied / 55)`：

| 檔位 | 機率 | 生存遊戲行為 | 影響標的與原始情緒 (`ΔS`) |
| :--- | :---: | :--- | :--- |
| **高頻日常** | **28%** | 挖煤/銅/青金石礦 · 挖鐵/金礦 · 挖紅石礦 · 收成熟農作物 · 吃普通食物 · 放建築方塊 · 拆石磚/玻璃 · 拆紅石 · 殺普通怪物 | `DSM -2.5/-5.5` · `RST -6.0` · `VAG -3.5/+6.0` · `BKC +2.5/-2.0` · `RST -6.0` · `IGS -4.0` |
| **交易連動** | **35%** | 任意村民交易 | `VAG +4.0` & `BKC +3.0` |
| **中頻進階** | **50%** | 挖綠寶石礦 · 放紅石 · 合成工具/護甲/盾 · 合成紅石 · 合成石磚/玻璃 · 鐵砧修復 · 熔煉礦錠 · 釣魚 · 吃高級食物 · 宰殺牲畜 · 殺終界使者/界伏蚌 | `DSM -8/+10..50/+15/+2.5×數` · `RST +8/+12` · `BKC +7` · `VAG +12/+14/-6.5` · `EEX -7.5` |
| **稀有高值** | **58%** | 挖鑽石礦 · 挖遠古遺骸 · 放界伏盒 · 附魔（`<4`/`≥4` 級）· 繁殖 · 跨維度 · 苦力怕爆炸 · TNT 爆破 | `DSM -20/-40` · `EEX +20/+30` · `RST +18/+38` · `VAG +16` · `IGS +25×env` · `BKC +12/+38×env` |
| **全服大事** | **78%** | 放烽火台 · 睡覺跳夜 · 玩家被怪殺 · 摔死/異界陣亡 · 擊殺終界龍 · 擊殺凋零怪/伏守者 | `DSM +65/+45×env` · `IGS -28/+45×env/-75×env/-80×env` · `EEX -35/-55/+130×env` |
| **商業合約** | **100%** | **企業實物供貨訂單**（每檔每日限 2 單） | 對應個股 **`+45.0`**（必觸發 + `80~120 CR`） |

> **自然環境與外匯反向連動**：入夜 `VAG +15×env` · 滿月 `IGS +20×env` · 新月 `IGS -15×env` · 村莊突襲 `IGS +45×env` · 雷雨 `RST -10×env` · 週期低建（`<20` 格）`BKC -8.0` · 央行存入鑽石每顆對 `DSM -2.0`，存入綠寶石每顆對 `VAG +0.2`。

### 6. 央行外匯、槓桿、段位、貸款、財報、熔斷與紅石公式
- **央行外匯 AMM**：`Spot(I) = clamp(R_base * exp(-k * I / Scale), R_min, R_max)`，逐顆中點滑價（存入 `I+0.5` / 取出 `I-0.5`），超軟上限 `2k` + `5%` 稅，每週期 `0.92` 衰減 + 鑽石避險需求：
  - `EMR/CR`（`10 CR`, `[4, 22]`, `k=0.32`, `Scale=256`, 費率 `1.2%/1.5%`, 軟上限 `192`/`128`）
  - `DIA/CR`（`100 CR`, `[50, 240]`, `k=0.28`, `Scale=64`, 費率 `1.0%/1.2%`, 軟上限 `48`/`32`）
  - `NET/CR`（`800 CR`, `[450, 1650]`, `k=0.25`, `Scale=16`, 費率 `1.0%/1.5%`, 軟上限 `12`/`8`）
- **稅費、保證金與 85% 線上強平**：現貨買 `0.3%`、賣 `0.8% × 段位折扣`（FIFO）；外匯合約費 `0.2%`；`Margin = P_entry * Q / Leverage`；浮虧 `PnL ≤ -0.85 * Margin` 僅線上強平（離線保護），穿倉轉 1 日寬限債務。
- **5 級交易員段位**：`Lv.0`（`0 CR`, 貸 `1k`, 3 單, `2x`）→ `Lv.1`（`5k`, 貸 `3k`, 5 單, `90%` 稅, `3x`）→ `Lv.2`（`25k`, 貸 `10k`, 8 單, `80%` 稅, `5x`, `MA5`）→ `Lv.3`（`100k`, 貸 `30k`, 12 單, `70%` 稅, `5x`, `MA10`）→ `Lv.4`（`500k`, 貸 `100k`, 無限, `50%` 稅, `5x`, 上線播報）。
- **財報、分紅、熔斷、ST 與 LED 比較器**：
  - 每 7 日財報跳空：`Gap = clamp(0.08 * (E_actual - E_expected) / max(50, |E_expected| + 50), -12%, +12%)`；每週分紅個股 `1.5%` / ETF `1.7%`。
  - 熔斷：單週期 `≥ 3` 檔 `≤ -10%` 或 ETF `≤ -7.5%` → 暫停 `3` 週期。
  - `*ST` 與破產：連 10 週期 `< 10 CR` 戴帽 `*ST`（`±6%`，`≥ 15 CR` 摘帽）；`*ST` 下連 10 週期 `< 6 CR` 破產重組（5 折清退並重置 `100 CR`）。
  - LED 比較器輸出：`Analog = clamp(round((P - 0.5 * P_base) / (1.5 * P_base) * 15), 0, 15)`。

### 7. 常用指令
- **玩家**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **管理員**：`/stock admin step|setprice|sentiment|news|earnings|st|breaker|fx|debt|give|reset`

</details>

<details>
<summary><b>粵語 / 繁體中文（香港）完整介紹（與英文版 100% 內容一致）— 點擊展開</b></summary>

**MC Stock Market** 係一款專為 **Minecraft `1.21.1`（NeoForge）** 打造嘅完整動態股市、央行 AMM 外匯池、商業銀行、2D 多方塊 OLED LED 巨芒同生存聯動金融生態 Mod（客戶端同伺服器都要裝；內置 `en_us`、`zh_cn`、`zh_tw`、`zh_hk` 四語言，喺遊戲揀「繁體中文 (香港特別行政區)」即刻行地道粵語）。

### 1. 四大獨立金融大廳（原版 MC 風格高清介面）
視窗頂頭一鍵切換（撳 `E` 或者 `ESC` 秒熄），每次操作頂頭彈綠/紅即時狀態橫幅：
- **證券交易所**：
  - **【交易】**：即時 40 支 OHLC 陰陽燭（`Lv.2+` 解鎖 `MA5`，`Lv.3+` 解鎖 `MA10`）、閃動即時報價同 AI 宏觀新聞；精簡 `自訂數量 + MAX` 落盤區，支援 **做好 / 沽空**、**正股 1x / 2x / 3x / 5x** 槓桿、**T+0** 即買即沽同 **Lv.0 新手直接沽空**。
  - **【掛單】**：**止賺** 同 **止蝕** 限價賣盤，離線都會自動成交兼下次上線播報摘要。
  - **【實業與特權】**：每日 **企業實物供貨單**、大股東特權狀態同實體股權證提取。
  - **【紀錄】**：最近 20 筆買賣、沽空、外匯、派息同供貨流水。
- **央行外匯大廳**：**綠寶石 (`EMR/CR`)**、**鑽石 (`DIA/CR`)**、**地獄合金錠 (`NET/CR`)** 同信用點 (`CR`) 雙向 AMM 階梯滑價實物找換，加埋 `CR` 本位 **外匯做好 / 沽空** 孖展合約（最高 `5x`）。
- **商業銀行借貸大廳**：跟段位升級嘅借貸額度、7 日還款期（正常日息 `2%` / 逾期 `5%`）、自訂借還款、在線走數依序清袋抵債（`現金 → 股票 → 背囊`，**手提股市終端永久豁免**）同鐵巨人收數佬。
- **我嘅持倉大廳**：闊芒總覽全部股票現貨、股票孖展/沽空單同外匯合約，即時浮動盈虧同一鍵平倉/全平。

> 每個新玩家開局即送 **200 CR** 本金同 **10 章節多語言《MC 股市攻略天書》**。

### 2. 物品、方塊、合成配方同證券經紀 NPC
內置 11 張原創 16×16 MC 像素貼圖，全部支援原版生存合成：

| 物品 / 方塊 | 合成配方 | 核心用途同互動方法 |
| :--- | :--- | :--- |
| **手提股市終端** (`stock_phone`) | 鐵錠 ×5 + 玻璃片 ×1 + 紅石 ×1 + 綠寶石 ×1 | 隨時隨地右鍵開金融大廳；**走數清袋抵債唯一永久豁免物品**。 |
| **交易所終端機** (`stock_terminal`) | 鐵磚 ×6 + 玻璃 ×1 + 手提股市終端 ×1 + 紅石磚 ×1 | 擺屋企右鍵開交易所；亦係 **證券經紀村民嘅工作站方塊**。 |
| **掛牆大盤 LED 芒** (`stock_led_board`) | 鐵錠 ×5 + 螢石粉 ×1 + 紅石 ×2 + 紅石比較器 ×1（出 `2` 塊） | 支援最大 **`6×4`** 全亮 OLED 黑玻無縫駁芒（視距 `96` 格）。**普通右鍵**：成幅牆切 3 種模式（大市總覽+迷你折線 / 單股 3D 陰陽燭+紅石警戒線 / 央行外匯大芒）；**蹲低+右鍵**：換聚焦隻股；**揸紅石粉右鍵**：校警報模式（`OFF / BELOW -10% / ABOVE +10% / LIMIT`，15 級紅石+比較器輸出）；揸 LED 芒緊貼駁落去直接無縫擴芒兼繼承設定。 |
| **實體股權證** (`stock_certificate`) | 經【實業與特權】或 `/stock cert withdraw` 提取 | **空白證**：右鍵開【實業與特權】；**蹲低+右鍵**扣 1 張空白證一鍵印出揸得最多隻股嘅 1 股。**已簽發證**（附魔發光）：擺展示框或者面對面交收都得，死咗會跌，右鍵即刻兌現。 |
| **《MC 股市攻略天書》** (`stock_guide_book`) | 第一次入服自動派（或 書 ×1 + 綠寶石 ×1） | 10 章節多語言互動攻略書，支援滾輪同 `←/→` 揭頁。 |
| **證券經紀村民**（NPC） | 喺無業村民隔離擺「交易所終端機」轉職 | **普通右鍵**：1~5 級平衡交易（書、望遠鏡、經驗樽、金蘋果、煙花）。**蹲低+空手**：直入外匯大廳。**蹲低+3 粒綠寶石**：買 **75% 準確度** 獨家內幕貼士！ |

### 3. 六大上市企業、MC-600 指數基金同生存反哺
**大股東條件**（冇走數）：`已解鎖持股 ≥ 20 股` 或 `已解鎖持股 × 股價 ≥ 2,000 CR`。全部大股東特權、超級大牛市加成同供貨單都係 **100% 穩定生效**：

| 代號 | 公司名稱 | 賽道 | 企業實物供貨單（`100%` 利好 `+45`，每日 2 單） | 常規大股東特權 | 超級大牛市二階強化（`≥ 140 CR` / ETF `≥ 135 CR`） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩礦業 | 採礦 | 32 鐵錠 → `+95 CR` | 急迫 I（`Y<0` → II）+ 掘礦 `30%` 額外 `+4` 經驗 | 急迫 II + 額外跌礦（大股東 `50%` / 全服 `25%`）+ 燒礦經驗（`≤ 65 CR` 地底非股東 `5%` 掘礦疲勞） |
| **IGS** | 鐵巨人安保 | 安保 | 32 支箭 → `+100 CR` | 抗性 I + 18 格鐵巨人護駕 + `+2 CR` 斬怪賞金 + `<30%` 殘血救命護盾（90 秒冷卻） | 定期傷害吸收 I + 斬怪賞金升到 `+5 CR` |
| **BKC** | 方塊建工 | 建築 | 64 石磚 → `+80 CR` | 原生 1.21.1 `+1.5` 格起樓手長 + 起樓急迫 I + `14%` 慳方塊 | 手長 `+2.5` 格 + `25%` 慳方塊 + 每起 32 格派 `+8 CR` 津貼 |
| **EEX** | 終界速運 | 物流 | 8 終界珍珠 → `+120 CR` | 迅捷 I + 終界珍珠免跌傷 + 慳珍珠/煙花 | 迅捷 II + 跳躍 II + `35%` 慳終界珍珠同鞘翅煙花 |
| **VAG** | 村民農食 | 農業 | 32 小麥 → `+85 CR` | 飢餓消耗減 `35%` + **成熟農作物必定雙倍** | 自動慢回飽食度 + 動物繁殖 `40%` 生孖生幼崽 |
| **RST** | 紅石科技 | 科技 | 16 紅石磚 → `+110 CR` | 附魔慳等級 + 經驗提升 | `-40%` 附魔等級消耗 + `+65%` 額外經驗 |
| **ETF** | MC-600 指數基金 | 指數 | —（等權追蹤 6 股均價） | 村莊英雄 I + 幸運 I | **黃金時代**：全服享村莊英雄 I + 幸運 I，掘礦/釣魚/斬怪額外 `+1 CR` |

> 單筆淨賺 `≥ 300 CR` 或者段位升級放慶祝煙花（`+15` 經驗）；斬倉爆倉行雷加 10 秒虛弱 I。

### 4. 雙引擎量化定價同數學公式
- **舒服即時節奏**：每 **2 秒**（`40 ticks`，`live_refresh_ticks`）微波動，每 **15 秒**（`300 ticks`，`kline_candle_ticks`）收市 1 支 OHLC 陰陽燭，新存檔預填 **24 支** 歷史走勢。
- **2 秒微波動**：`Δr_micro = clamp(r_noise + 0.08 * μ_regime + r_rot + 0.010 * tanh(S / 60), -0.012, +0.012)`，`S_next = 0.96 * S`（熱炒 `★` `+0.0014`，冷門 `-0.0012`）。
- **15 秒 K 線收市**：`ΔR = clamp(r_noise + 0.75 * μ_regime + r_rot + 0.085 * tanh(S / 55) + 0.010 * ln(100 / max(5, P)) + r_inst, -L, +L)`
  - 噪波 `clamp(N(0,1) * 0.015 * σ_regime, -0.045, +0.045)` · 每 `10~16` 支 K 線板塊輪動（熱 `+0.008` / 冷 `-0.007`）· 大戶食胡/撈底：`> 180 CR` 取 `-min(0.028, (P-180)/1600)`，`< 40 CR`（非 ST）取 `+min(0.025, (40-P)/950)` · 升跌停 `L`：正常 `±12%` / `*ST` `±6%` · 情緒保留 `55%` 慣性 · `P_ETF = (DSM + IGS + BKC + EEX + VAG + RST) / 6`。
- **5 種自主市場趨勢（每 `10~18` 支重抽）**：`SIDEWAYS`（`25%`, `μ=0`, `σ=1.00×`）· `SLOW_BULL`（`25%`, `+0.012`, `1.15×`）· `SLOW_BEAR`（`20%`, `-0.012`, `1.15×`）· `CRAZY_BULL`（`15%`, `+0.028`, `1.45×`）· `CRASH_PANIC`（`15%`, `-0.026`, `1.50×`）。
- **防刷屏機制**：絲綢之觸掘礦唔計 · `512` 格放拆防刷快取 · **60 秒滾動邊際遞減**（`0~50` 生效 `100%`，`50~100` 計 `30%`，`>100` 計 `0%`）· 人數自適應上限 `SOLO (±65, env 2.5×)` / `SMALL (±45, 1.6×)` / `MULTI (±30, 1.1×)` · 溫和 `25%` 暴利調節稅淨係針對單筆賺過 `400 CR` 兼自己情緒佔比 `≥ 80%` 嘅極端自泵盤。

### 5. 生存行為機率聯動明細
按稀有度機率觸發，中咗嗰陣底部 ActionBar 估算升跌幅 `estPct = 11% * tanh(S_applied / 55)`：

| 檔位 | 機率 | 生存遊戲行為 | 影響標的同原始情緒 (`ΔS`) |
| :--- | :---: | :--- | :--- |
| **高頻日常** | **28%** | 掘煤/銅/青金石礦 · 掘鐵/金礦 · 掘紅石礦 · 割成熟農作物 · 食普通食物 · 放建築方塊 · 拆石磚/玻璃 · 拆紅石 · 打普通怪物 | `DSM -2.5/-5.5` · `RST -6.0` · `VAG -3.5/+6.0` · `BKC +2.5/-2.0` · `RST -6.0` · `IGS -4.0` |
| **交易聯動** | **35%** | 任何村民交易 | `VAG +4.0` & `BKC +3.0` |
| **中頻進階** | **50%** | 掘綠寶石礦 · 放紅石 · 合成工具/護甲/盾 · 合成紅石 · 合成石磚/玻璃 · 鐵砧修裝 · 燒爐燒礦錠 · 釣魚 · 食靚食物 · 劏牲口 · 打終界使者/界伏蚌 | `DSM -8/+10..50/+15/+2.5×數` · `RST +8/+12` · `BKC +7` · `VAG +12/+14/-6.5` · `EEX -7.5` |
| **稀有高價** | **58%** | 掘鑽石礦 · 掘遠古殘骸 · 放界伏盒 · 附魔（`<4`/`≥4` 級）· 繁殖 · 轉維度 · 苦力怕爆炸 · TNT 爆破 | `DSM -20/-40` · `EEX +20/+30` · `RST +18/+38` · `VAG +16` · `IGS +25×env` · `BKC +12/+38×env` |
| **全服大事** | **78%** | 放烽火台 · 瞓覺跳夜 · 玩家俾怪打死 · 跌死/異界陣亡 · 屠終界龍 · 殺凋零怪/監守者 | `DSM +65/+45×env` · `IGS -28/+45×env/-75×env/-80×env` · `EEX -35/-55/+130×env` |
| **商業合約** | **100%** | **企業實物供貨單**（每股每日限 2 單） | 對應個股 **`+45.0`**（必中 + `80~120 CR`） |

> **自然環境同外匯反向聯動**：入夜 `VAG +15×env` · 滿月 `IGS +20×env` · 新月 `IGS -15×env` · 村莊襲擊 `IGS +45×env` · 行雷閃電 `RST -10×env` · 週期低建（`<20` 格）`BKC -8.0` · 央行存入鑽石每粒對 `DSM -2.0`，存入綠寶石每粒對 `VAG +0.2`。

### 6. 央行外匯、孖展、段位、借貸、財報、熔斷同紅石公式
- **央行外匯 AMM**：`Spot(I) = clamp(R_base * exp(-k * I / Scale), R_min, R_max)`，逐粒中點滑價（存入 `I+0.5` / 攞走 `I-0.5`），過軟上限 `2k` + `5%` 稅，每週期 `0.92` 衰減 + 鑽石避險需求：
  - `EMR/CR`（`10 CR`, `[4, 22]`, `k=0.32`, `Scale=256`, 費率 `1.2%/1.5%`, 軟上限 `192`/`128`）
  - `DIA/CR`（`100 CR`, `[50, 240]`, `k=0.28`, `Scale=64`, 費率 `1.0%/1.2%`, 軟上限 `48`/`32`）
  - `NET/CR`（`800 CR`, `[450, 1650]`, `k=0.25`, `Scale=16`, 費率 `1.0%/1.5%`, 軟上限 `12`/`8`）
- **稅費、按金同 85% 在線斬倉**：正股買 `0.3%`、賣 `0.8% × 段位折扣`（FIFO）；外匯合約費 `0.2%`；`Margin = P_entry * Q / Leverage`；浮虧 `PnL ≤ -0.85 * Margin` 淨係在線斬倉（離線保護），穿倉轉 1 日寬限債項。
- **5 級交易員段位**：`Lv.0`（`0 CR`, 借 `1k`, 3 單, `2x`）→ `Lv.1`（`5k`, 借 `3k`, 5 單, `90%` 稅, `3x`）→ `Lv.2`（`25k`, 借 `10k`, 8 單, `80%` 稅, `5x`, `MA5`）→ `Lv.3`（`100k`, 借 `30k`, 12 單, `70%` 稅, `5x`, `MA10`）→ `Lv.4`（`500k`, 借 `100k`, 無限, `50%` 稅, `5x`, 上線播報）。
- **財報、派息、熔斷、ST 同 LED 比較器**：
  - 每 7 日財報跳空：`Gap = clamp(0.08 * (E_actual - E_expected) / max(50, |E_expected| + 50), -12%, +12%)`；每週派息個股 `1.5%` / ETF `1.7%`。
  - 熔斷：單週期 `≥ 3` 股 `≤ -10%` 或 ETF `≤ -7.5%` → 停市 `3` 週期。
  - `*ST` 同破產：連 10 週期 `< 10 CR` 戴帽 `*ST`（`±6%`，`≥ 15 CR` 摘帽）；`*ST` 下連 10 週期 `< 6 CR` 破產重組（5 折清退重置 `100 CR`）。
  - LED 比較器輸出：`Analog = clamp(round((P - 0.5 * P_base) / (1.5 * P_base) * 15), 0, 15)`。

### 7. 常用指令
- **玩家**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy|sell|short|cover` · `/stock order` · `/stock loan` · `/stock deposit|withdraw` · `/stock cert`
- **管理員**：`/stock admin step|setprice|sentiment|news|earnings|st|breaker|fx|debt|give|reset`

</details>
