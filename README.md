<div align="center">

# MC Stock Market

**《我的世界》动态股市与金融生态 Mod · Dynamic Stock Market & Financial Ecosystem for Minecraft**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-52A535?style=for-the-badge)](https://www.minecraft.net/)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1%2B-F27405?style=for-the-badge)](https://neoforged.net/)
[![Java](https://img.shields.io/badge/Java-21-007396?style=for-the-badge)](https://adoptium.net/)
[![Version](https://img.shields.io/badge/Version-v1.6.1-2563EB?style=for-the-badge)](#)
[![License](https://img.shields.io/badge/License-MIT-7C3AED?style=for-the-badge)](#license)

**Languages / 語言切換**  
[简体中文](#简体中文) · [繁體中文](#繁體中文) · [粵語 (繁體中文-香港)](#粵語-繁體中文-香港) · [English](#english)

</div>

---

## 简体中文

**MC Stock Market** 是一款为 **Minecraft `1.21.1`（NeoForge）** 打造的完整动态金融生态 Mod。它在原版生存世界中引入了由 **CR（信用点）** 驱动的证券交易所、6 大行业上市企业与 MC-600 指数基金、央行外汇 AMM 流动性池、商业银行借贷与催收体系、2D 多方块墙面 LED 红石大屏、实体纸质股权证、证券经纪人村民以及双引擎量化定价系统——玩家日常的挖矿、建造、交易、打怪、附魔与供货都会按概率影响行情，而持股特权与牛熊周期也会真实反哺原版生存能力。

### 目录导航
- [一、物品、方块、合成配方与 NPC](#一物品方块合成配方与-npc)
- [二、四大独立金融大厅与核心玩法](#二四大独立金融大厅与核心玩法)
- [三、六大上市企业、ETF 与大股东生存反哺](#三六大上市企业etf-与大股东生存反哺)
- [四、股价定价引擎与核心数学公式](#四股价定价引擎与核心数学公式)
- [五、哪些游戏行为会影响股市？（完整概率与情绪值明细）](#五哪些游戏行为会影响股市完整概率与情绪值明细)
- [六、央行外汇（AMM）、杠杆爆仓、段位、贷款、财报与熔断公式](#六央行外汇amm杠杆爆仓段位贷款财报与熔断公式)
- [七、多语言支持、指令大全与安装构建](#七多语言支持指令大全与安装构建)

---

### 一、物品、方块、合成配方与 NPC

本 Mod 内置 11 张原创 16×16 MC 像素美术贴图，所有核心物品与方块均可在原版生存模式下合成获取：

| 物品 / 方块 | 合成配方 | 核心用途与交互方式 |
| :--- | :--- | :--- |
| **便携股市终端** (`stock_phone`) | 铁锭 ×5 + 玻璃板 ×1 + 红石 ×1 + 绿宝石 ×1 | 随身右键随时打开金融终端；**贷款逾期强制清包抵债时的唯一永久豁免物品**。 |
| **交易所终端机** (`stock_terminal`) | 铁块 ×6 + 玻璃 ×1 + 便携股市终端 ×1 + 红石块 ×1 | 放置于基地右键打开交易大厅；同时作为 **证券经纪人村民的工作站点**。 |
| **墙面大盘 LED 屏** (`stock_led_board`) | 铁锭 ×5 + 萤石粉 ×1 + 红石 ×2 + 比较器 ×1（产出 `2` 块） | 支持横向 × 纵向最大 **`6×4`** 无缝 OLED 黑玻拼屏（视距 `96` 格）；**普通右键**整墙切换 3 种模式（全市场总览+迷你折线 / 单股 3D K 线+红石警戒线 / 央行外汇大屏）；**潜行+右键**切换监控标的；**持红石粉右键**切换红石告警模式（`OFF / BELOW -10% / ABOVE +10% / LIMIT`，触发输出 15 级红石信号并支持比较器模拟输出）；**持 LED 屏**紧贴放置可直接无缝扩屏并自动继承相邻面板设置。 |
| **实体股权证** (`stock_certificate`) | 通过交易所【实业与特权】提取或 `/stock cert withdraw` 签发 | **空白股权证**：普通右键直达交易所签发页，**潜行+右键**自动消耗 1 张空白证并将持股最多股票的 1 股印成实体证。<br>**已签发股权证**（附魔发光）：可放入展示框展示或面对面交易，死亡会掉落，右键即刻兑现回证券账户。 |
| **《MC 股市游玩向导》** (`stock_guide_book`) | 首次进服自动免费赠送（或 书 ×1 + 绿宝石 ×1 合成） | 10 章节交互式多语言手册，完整收录玩法规则、涨跌概率与操作说明，支持鼠标滚轮滚动与 `←/→` 翻页。 |
| **证券经纪人村民**（职业 NPC） | 在无业村民旁放置「交易所终端机」自动转职 | **普通右键**：1~5 级公平原版交易（书、望远镜、附魔之瓶、金苹果、烟花等）。<br>**潜行+空手右键**：直达央行外汇大厅。<br>**潜行+手持 3 颗绿宝石右键**：购买 **75% 准确率** 的独家内幕线报！ |

---

### 二、四大独立金融大厅与核心玩法

界面采用原生 MC 像素面板风格（清晰无模糊），窗口最顶部可一键切换四大独立大厅，按 `E` 或 `ESC` 随时关闭；每次下单、兑换或借贷的成功/失败原因均会在窗口顶部弹出醒目的绿/红即时状态横幅：

1. **证券交易所**
   - **【交易】**：实时查看 40 根紧凑专业 OHLC 蜡烛图（Lv.2+ 解锁 MA5，Lv.3+ 解锁 MA10）、脉冲绿灯实时报价与 AI 宏观新闻滚动条；下单区精简为 `自定义数量输入框 + MAX`，自由切换 **做多 / 做空** 与 **现货 1x / 2x / 3x / 5x** 杠杆（全面 **T+0 即买即卖**，Lv.0 新手开局即可直接做空）。
   - **【挂单】**：挂设 **止盈（Take-Profit）** 与 **止损（Stop-Loss）** 限价卖单，即使玩家离线也会在触发目标价时自动成交，下次上线播报离线成交摘要。
   - **【实业与特权】**：提交每日 **企业实物供货订单**、查看大股东特权与超级牛市状态、提取实体股权证。
   - **【记录】**：完整追踪最近 20 笔买卖、做空、平仓、外汇、分红与供货流水。
2. **央行外汇大厅**
   - **【实物兑换】**：将原版 **绿宝石 (`EMR/CR`)、钻石 (`DIA/CR`)、下界合金锭 (`NET/CR`)** 与信用点 CR 双向自由兑换，采用 AMM 阶梯滑点防套利定价。
   - **【外汇合约】**：直接用 CR 开立汇率 **做多 / 做空** 杠杆合约（最高 `5x`），捕捉汇率波段收益。
3. **商业银行贷款大厅**
   - 展示信用段位、授信额度、当前本金与日息、到期倒计时与违约规则，支持自定义金额借入与偿还；逾期将按严格顺序强制清包抵债并召唤铁傀儡催收员。
4. **我的持仓大厅**
   - 独立宽屏总览您的全部 **股票现货持仓**、**股票做空/杠杆合约** 与 **外汇杠杆合约**，实时显示持仓成本、现价、保证金与浮动盈亏，支持单笔平仓与一键全平。

> **新手起步保障**：每位新玩家首次进服即获赠 **200 CR** 启动资金与《游玩向导》；支持 `/stock list`、`/stock my`、`/stock rank` 等完整指令操作。

---

### 三、六大上市企业、ETF 与大股东生存反哺

**大股东判定条件**（贷款未逾期前提下满足任一即可）：
$$\text{已解锁持股} \ge 20\text{ 股} \quad \text{或} \quad (\text{已解锁持股} \times \text{当前股价}) \ge 2000\text{ CR}$$

> 所有大股东特权、牛市加成与企业供货订单均为 **100% 稳定生效**，不受概率掷骰影响。

| 代码 | 公司名称 | 核心赛道 | 企业实物供货订单（100% 利好 `+45`，每人每日限 2 单） | 常规大股东特权 | 超级牛市二阶强化（股价 `≥ 140 CR` / ETF `≥ 135 CR`） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩矿业 | 采矿冶金 | 32 铁锭 → `+95 CR` | 急迫 I（`Y < 0` 升急迫 II）+ 挖矿 `30%` 额外 `+4` 经验 | 急迫 II + 挖矿额外掉矿石（大股东 `50%` / 全服 `25%`）+ 冶炼额外经验（`≤ 65 CR` 时地下非股东偶发 `5%` 短暂挖掘疲劳） |
| **IGS** | 铁傀儡安保 | 防御安保 | 32 箭 → `+100 CR` | 抗性提升 I + 18 格铁傀儡护卫 + 杀怪 `+2 CR` + 血量 `< 30%` 触发救命护盾（吸收 III + 抗性 II，90 秒冷却） | 周期性伤害吸收 I + 杀怪赏金升至 `+5 CR` |
| **BKC** | 方块建工 | 基建建材 | 64 石砖 → `+80 CR` | 原生 1.21.1 方块交互距离 **`+1.5` 格** + 建造急迫 I + `14%` 返还普通方块 | 建造距离扩至 **`+2.5` 格** + **`25%`** 返还方块 + 全服每放 32 格发 **`+8 CR`** 基建补贴 |
| **EEX** | 末地速运 | 维度物流 | 8 末影珍珠 → `+120 CR` | 迅捷 I + 末影珍珠传送免摔伤 + 珍珠/鞘翅烟花节省 | 迅捷 II + 跳跃提升 II + **`35%`** 概率不消耗末影珍珠与鞘翅烟花 |
| **VAG** | 村民农食 | 农业食品 | 32 小麦 → `+85 CR` | 饥饿消耗降低 35% + 成熟作物**必定双倍掉落** | 自动缓慢恢复饱食度 + 动物繁殖 **`40%`** 概率生双胞胎幼崽 |
| **RST** | 红石科技 | 电路附魔 | 16 红石块 → `+110 CR` | 附魔台消耗减免 + 经验获取提升 | 附魔等级消耗降低 **`40%`** + 经验获取提升 **`65%`** |
| **ETF** | MC-600 指数基金 | 大盘指数 | —（等权跟踪 6 股均价） | 村庄英雄 I + 幸运 I | 全服进入**黄金时代**：全员享村庄英雄 I + 幸运 I，挖矿/钓鱼/杀怪额外 `+1 CR` 津贴 |

> **情绪正负反馈彩蛋**：单笔卖出/平仓净赚 `≥ 300 CR` 或段位晋升时自动燃放庆典烟花并奖励 `+15` 经验；杠杆爆仓时触发雷鸣音效并附加 10 秒虚弱 I。

---

### 四、股价定价引擎与核心数学公式

股市由 **双引擎模型**（系统自主演化 + 玩家/世界事件冲击）与两套节拍共同驱动：

| 节拍类型 | 默认间隔 | 服务端配置键 | 核心作用 |
| :--- | :---: | :--- | :--- |
| **实时微波动（Micro-Tick）** | **2 秒**（`40 ticks`） | `live_refresh_ticks` | 平滑跳动实时报价、动态更新最右侧正在形成的 K 线 |
| **K 线收盘结算（Cycle）** | **15 秒**（`300 ticks`） | `kline_candle_ticks` | 收盘定型 1 根 OHLC K 线，结算挂单、爆仓、新闻与板块轮动 |
| **初始历史走势** | 新存档预填 **24 根** | 内置 | 开服第一秒即可看到完整饱满的 K 线走势（图表紧凑展示最近 40 根） |

#### 4.1 2 秒实时微波动公式（`stepMicroTick`）

$$\Delta r_{\text{micro}} = \operatorname{clamp}\!\Big(r_{\text{noise}}^{\mu} + r_{\text{regime}}^{\mu} + r_{\text{rot}}^{\mu} + r_{\text{sent}}^{\mu},\ -0.012,\ +0.012\Big)$$

$$P_{t+1} = \max\big(5.0,\ P_t \cdot (1 + \Delta r_{\text{micro}})\big), \qquad S_{t+1} = 0.96 \cdot S_t$$

- $r_{\text{noise}}^{\mu} = \operatorname{clamp}(\mathcal{N}(0,1) \cdot 0.0022 \cdot \sigma_{\text{regime}}, -0.007, +0.007)$
- $r_{\text{regime}}^{\mu} = 0.08 \cdot \mu_{\text{regime}}$
- $r_{\text{rot}}^{\mu} = +0.0014$（热门股 `★`），$-0.0012$（冷门股），其余 $0$
- $r_{\text{sent}}^{\mu} = 0.010 \cdot \tanh(S_t / 60)$

#### 4.2 15 秒 K 线收盘结算公式（`stepCycle`）

$$\Delta R_{\text{raw}} = r_{\text{noise}} + r_{\text{regime}} + r_{\text{rot}} + r_{\text{sent}} + r_{\text{rev}} + r_{\text{inst}}$$

$$\Delta R = \operatorname{clamp}\big(\Delta R_{\text{raw}},\ -L,\ +L\big), \qquad P_{\text{close}} = \max\big(5.0,\ P_{\text{open}} \cdot (1 + \Delta R)\big)$$

| 分量 | 精确公式 | 说明与参数 |
| :--- | :--- | :--- |
| **随机波动** $r_{\text{noise}}$ | $\operatorname{clamp}(\mathcal{N}(0,1)\cdot 0.015 \cdot \sigma_{\text{regime}}, -0.045, +0.045)$ | 随个股当前市场状态波动率 $\sigma_{\text{regime}}$ 缩放 |
| **趋势漂移** $r_{\text{regime}}$ | $0.75 \times \mu_{\text{regime}}$ | 每 `10~18` 根 K 线独立重抽一次趋势状态 |
| **板块轮动** $r_{\text{rot}}$ | 热门股 $+0.008$ / 冷门股 $-0.007$ / 其余 $0$ | 每 `10~16` 根 K 线（`2.5~4` 分钟）机构自动轮换 1 热 1 冷 |
| **情绪冲击** $r_{\text{sent}}$ | $0.085 \times \tanh(S / 55)$ | 玩家与世界事件累积情绪 $S$ 的非线性映射，防止单一事件拉爆 |
| **均值回归** $r_{\text{rev}}$ | $0.010 \times \ln\!\big(P_{\text{base}} / \max(5.0, P_{\text{open}})\big)$ | 基准价 $P_{\text{base}} = 100\text{ CR}$，温和拉回长期均衡 |
| **机构止盈/抄底** $r_{\text{inst}}$ | 若 $P > 180$：$-\min(0.028, \frac{P-180}{1600})$；若 $P < 40$ 且非 ST：$+\min(0.025, \frac{40-P}{950})$ | 高位机构逐步获利回吐，低位抄底资金逐步介入 |
| **涨跌停与惯性** | 正常股 $L = \pm 12\%$，`*ST` 股 $L = \pm 6\%$ | 收盘后情绪保留 **55%** 惯性：$S_{\text{next}} = 0.55 \cdot S$ |
| **MC-600 ETF** | $P_{\text{ETF}} = \frac{1}{6}\sum_{i=1}^{6} P_i$ | 精确等权追踪 6 大个股实时均价 |

#### 4.3 五大自主趋势状态（`MarketRegime`）概率表

| 趋势状态 | 抽中概率 | 基础漂移 $\mu_{\text{regime}}$ | 波动率乘数 $\sigma_{\text{regime}}$ | 行情特征 |
| :--- | :---: | :---: | :---: | :--- |
| `SIDEWAYS`（横盘震荡） | **25%** | `0.000` | `1.00×` | 温和箱体整理 |
| `SLOW_BULL`（慢牛上行） | **25%** | `+0.012` | `1.15×` | 稳健震荡走高 |
| `SLOW_BEAR`（阴跌回调） | **20%** | `-0.012` | `1.15×` | 缓步下探寻底 |
| `CRAZY_BULL`（狂热主升） | **15%** | `+0.028` | `1.45×` | 放量急拉主升浪 |
| `CRASH_PANIC`（恐慌抛售） | **15%** | `-0.026` | `1.50×` | 高波动急杀砸盘 |

#### 4.4 防刷屏机制、自适人数缩放与温和暴利税

1. **防作弊过滤器**：**精准采集（Silk Touch）** 挖矿不触发；服务器维护最近 **512 格** 放置坐标 LRU 缓存，放置后立刻破坏不触发；泥土、圆石、砂土、下界岩与可替换植物不触发建造情绪。
2. **60 秒滚动边际递减**：同一玩家对同一只股票在任意 **60 秒（`1200 ticks`）** 内累计情绪绝对值：`0~50` 生效 **100%**，`50~100` 衰减至 **30%**，超过 `100` 为 **0%**。
3. **自适应人数上限（`AdaptiveMode`）**：
   - `SOLO`（`≤ 1` 人）：单人单周期情绪上限 `±65`，环境倍率 `envMult = 2.5×`，AI 新闻每 `6` 根 K 线。
   - `SMALL`（`2~5` 人）：单人上限 `±45`，`envMult = 1.6×`，AI 新闻每 `8` 根 K 线。
   - `MULTI`（`≥ 6` 人）：单人上限 `±30`，`envMult = 1.1×`，AI 新闻每 `12` 根 K 线。
4. **温和内幕暴利调节税**：单笔盈利 `≤ 400 CR` **100% 免罚**；仅当单笔卖出盈利 `> 400 CR`、买入在近 `6` 周期内、且玩家自身注入情绪 `≥ 25` 并占全服总情绪 `≥ 80%` 时征收 **25%** 调节税（不封禁、不锁仓）。

---

### 五、哪些游戏行为会影响股市？（完整概率与情绪值明细）

日常生存行为按稀有度分档采用 **概率触发**，命中时注入情绪并在屏幕底部 ActionBar 弹出 `【股市联动】` 提示，预估涨跌幅由 $\text{estPct} = 11\% \times \tanh(S_{\text{applied}} / 55)$ 计算：

| 触发档位 | 触发概率 | 具体游戏行为 | 影响标的 | 原始情绪 `ΔS` | 涨跌逻辑 |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **高频日常** | **28%** | 挖掘煤矿 / 铜矿 / 青金石矿（含深板岩变种） | `DSM` | `-2.5` | 矿石供给增加，利空矿价 |
| **高频日常** | **28%** | 挖掘铁矿 / 金矿 / 下界金矿 | `DSM` | `-5.5` | 金属供给增加，利空矿价 |
| **高频日常** | **28%** | 挖掘红石矿（含深板岩红石矿） | `RST` | `-6.0` | 红石原料泛滥，利空红石股 |
| **高频日常** | **28%** | 收割成熟农作物（小麦/胡萝卜/马铃薯/甜菜） | `VAG` | `-3.5` | 农产品丰收压低粮价 |
| **高频日常** | **28%** | 食用普通食物 | `VAG` | `+6.0` | 食品消费拉动农食需求 |
| **高频日常** | **28%** | 放置普通建筑方块（排除泥土/圆石/下界岩） | `BKC` | `+2.5` | 基建开工推高建材需求 |
| **高频日常** | **28%** | 破坏石砖 / 红砖 / 玻璃 | `BKC` | `-2.0` | 拆除建筑回流建材 |
| **高频日常** | **28%** | 破坏红石元件方块 | `RST` | `-6.0` | 拆除电路减少需求 |
| **高频日常** | **28%** | 击杀普通敌对怪物 | `IGS` | `-4.0` | 治安好转降低安保保费需求 |
| **交易联动** | **35%** | 与村民完成任意交易 | `VAG` / `BKC` | `+4.0` / `+3.0` | 村镇商贸繁荣同步利好两板块 |
| **中频进阶** | **50%** | 挖掘绿宝石矿（含深板岩） | `DSM` | `-8.0` | 稀有矿石供给增加 |
| **中频进阶** | **50%** | 放置红石元件（中继器/比较器/活塞/漏斗/侦测器等） | `RST` | `+8.0` | 自动化装机拉动红石需求 |
| **中频进阶** | **50%** | 合成工具 / 护甲 / 盾牌（普通 / 钻石 / 下界合金） | `DSM` + `IGS` | `+10/+22/+50`（`IGS` 为 `0.45×`） | 消耗金属与军备采购双利好 |
| **中频进阶** | **50%** | 合成红石元件（中继器/活塞/合成器/红石块等） | `RST` | `+12.0` | 科技硬件订单增长 |
| **中频进阶** | **50%** | 合成石砖 / 砖块 / 脚手架 / 玻璃 | `BKC` | `+7.0` | 建材产销两旺 |
| **中频进阶** | **50%** | 使用铁砧修复或合并装备 | `DSM` | `+15.0` | 消耗金属原料利好矿业 |
| **中频进阶** | **50%** | 熔炉冶炼铁锭 / 金锭 / 铜锭 / 下界合金碎片 | `DSM` | `+2.5 × 数量`（上限 `+35`） | 冶炼加工活跃推高金属需求 |
| **中频进阶** | **50%** | 钓鱼成功钓起物品 | `VAG` | `+12.0` | 渔业与餐饮消费活跃 |
| **中频进阶** | **50%** | 食用高级食物（金胡萝卜/牛排/猪排/金苹果/南瓜派） | `VAG` | `+14.0` | 高端餐饮消费强劲 |
| **中频进阶** | **50%** | 宰杀牲畜动物 | `VAG` | `-6.5` | 肉类集中供给压低均价 |
| **中频进阶** | **50%** | 击杀末影人 / 潜影贝 | `EEX` | `-7.5` | 珍珠/壳供给增加降低物流溢价 |
| **稀有高值** | **58%** | 挖掘钻石矿（含深板岩钻石矿） | `DSM` | `-20.0` | 珍稀钻石供给冲击 |
| **稀有高值** | **58%** | 挖掘远古残骸 | `DSM` | `-40.0` | 顶级矿产供给冲击 |
| **稀有高值** | **58%** | 放置潜影盒 | `EEX` | `+20.0` | 高端仓储物流需求飙升 |
| **稀有高值** | **58%** | 附魔台附魔（总等级 `< 4` / `≥ 4`） | `RST` | `+18.0` / `+38.0` | 附魔科技研发需求大增 |
| **稀有高值** | **58%** | 玩家繁殖产生幼崽 | `VAG` | `+16.0` | 畜牧业扩张利好农食 |
| **稀有高值** | **58%** | 跨维度传送（主世界 ↔ 下界 ↔ 末地） | `EEX` | `+30.0` | 跨维度客货运量激增 |
| **稀有高值** | **58%** | 苦力怕爆炸 | `IGS` + `BKC` | `+25×env` / `+12×env` | 突发灾害拉动安保与灾后重建 |
| **稀有高值** | **58%** | TNT 爆破 | `BKC` | `+38×env` | 拆迁与基建爆破利好建工 |
| **全服大事** | **78%** | 放置信标 | `DSM` | `+65.0` | 巨量金属底座消耗超级利好 |
| **全服大事** | **78%** | 睡觉跳过黑夜 | `IGS` | `-28.0` | 和平度夜削弱安保恐慌情绪 |
| **全服大事** | **78%** | 玩家被怪物击杀 | `IGS` | `+45×env` | 恐慌情绪推高安保刚需 |
| **全服大事** | **78%** | 玩家高空摔死 / 下界或末地阵亡 | `EEX` | `-35×env` / `-55×env` | 物流与航线事故重挫速运股 |
| **全服大事** | **78%** | 击杀末影龙 | `EEX` + `IGS` | `+130×env` / `-75×env` | 末地航线全面贯通、安保需求骤降 |
| **全服大事** | **78%** | 击杀凋灵 / 监守者 | `IGS` + `DSM` | `-80×env` / `+45×env` | 顶级威胁解除、矿区复工复产 |
| **商业合同** | **100%** | **企业实物供货订单**（每只股票每人每日限 2 单） | 对应个股 | **`+45.0`**（必触发） | 交付实物赚 `80~120 CR` 并强力拉升股价与财报分 |

> **自然世界环境与外汇联动**：入夜 `VAG +15×env` · 满月 `IGS +20×env` · 新月 `IGS -15×env` · 村庄袭击 `IGS +45×env` · 雷暴 `RST -10×env` · 单周期在线但全服放置方块 `<20` 使 `BKC -8.0` · 向央行存入 **钻石** 每颗对 `DSM` 注入 `-2.0` 情绪，存入 **绿宝石** 每颗对 `VAG` 注入 `+0.2` 情绪。

---

### 六、央行外汇（AMM）、杠杆爆仓、段位、贷款、财报与熔断公式

#### 6.1 央行外汇 AMM 指数定价与阶梯滑点

外汇池维护失衡度 $I$（存入宝石令 $I$ 上升、汇率走低；取出宝石令 $I$ 下降、汇率走高）：

$$\text{Spot}(I) = \operatorname{clamp}\!\Big(R_{\text{base}} \cdot \exp\!\Big(-k \cdot \frac{I}{\text{Scale}}\Big),\ R_{\min},\ R_{\max}\Big)$$

- **逐颗中点阶梯滑点**：第 $i$ 颗存入按 $\text{Bid}_i = \text{Spot}(I_i + 0.5)\cdot(1 - f_{\text{dep}} - f_{\text{cap}})$ 计价，取出按 $\text{Ask}_i = \text{Spot}(I_i - 0.5)\cdot(1 + f_{\text{wdr}})$ 计价，确保一存一取严格无套利空间。
- **每日软上限与周期结算**：超出单日软上限后，在 $I \ge 0$ 时冲击系数翻倍（$2k$）并加收 **5%** 额外冲击税；每 15 秒结算 $I_{\text{next}} = 0.92 \cdot I + \Delta_{\text{safeHaven}} + \Delta_{\text{sector}} + \Delta_{\text{noise}}$（大盘暴跌/熔断时钻石触发避险买盘 $\Delta_{\text{safeHaven}} = -6 \sim -14$）。

| 货币对 | 实物锚定 | 基准价 | 区间 `[Min, Max]` | 冲击系数 $k$ | 池深度 `Scale` | 存入/取出费率 | 默认每日软上限 |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`EMR/CR`** | 绿宝石 | `10 CR` | `[4, 22]` | `0.32` | `256` | `1.2%` / `1.5%` | `192`（配置默认 `128`） |
| **`DIA/CR`** | 钻石 | `100 CR` | `[50, 240]` | `0.28` | `64` | `1.0%` / `1.2%` | `48`（配置默认 `32`） |
| **`NET/CR`** | 下界合金锭 | `800 CR` | `[450, 1650]` | `0.25` | `16` | `1.0%` / `1.5%` | `12`（配置默认 `8`） |

#### 6.2 税费、杠杆 85% 强平、段位成长与商业贷款

- **交易税费**：现货买入 `0.3%`，卖出 `0.8% × 段位折扣`（FIFO 先进先出）；外汇杠杆合约开/平仓费为名义价值 `0.2%`。
- **保证金与 85% 在线强平**：$\text{Margin} = P_{\text{entry}} \cdot Q / \text{Leverage}$，浮亏 $\text{PnL} \le -0.85 \cdot \text{Margin}$ 时仅对 **在线玩家** 执行强制平仓（严格离线保护）；穿仓负权益自动转为 1 个 MC 日宽限期的强制债务。
- **商业贷款**：默认 7 个 MC 日期限，正常日息 **2%** / 逾期日息 **5%**；逾期在线按序执行 **① 扣 CR 余额 → ② 强平持股 → ③ 没收背包与装备抵债（`stock_phone` 永久豁免）**；逾期满 1 天后每半天召唤铁傀儡催收员。

| 段位 | 称号 | 累计已实现净盈利 | 银行信贷额度 | 最大挂单数 | 卖出印花税 | 最大杠杆 | 专属解锁 |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| Lv.0 | 股市新手 | `0 CR` | `1,000 CR` | `3` | `100%` | `2x`（支持做空） | 基础 K 线与全大厅 |
| Lv.1 | 短线游资 | `5,000 CR` | `3,000 CR` | `5` | `90%` | `3x` | 进阶杠杆与更高挂单上限 |
| Lv.2 | 华尔街之狼 | `25,000 CR` | `10,000 CR` | `8` | `80%` | `5x` | 解锁 K 线 **MA5** 均线 |
| Lv.3 | 资本巨鳄 | `100,000 CR` | `30,000 CR` | `12` | `70%` | `5x` | 解锁 **MA5 + MA10** 双均线 |
| Lv.4 | 股神巴菲特 | `500,000 CR` | `100,000 CR` | 无上限 | `50%` | `5x` | 全服上线尊享播报 |

#### 6.3 财报季跳空、现金分红、熔断、ST 破产与 LED 比较器公式

- **每周财报跳空**（每 7 个 MC 日结算）：
  $$\text{Gap} = \operatorname{clamp}\!\left(0.08 \times \frac{E_{\text{actual}} - E_{\text{expected}}}{\max(50,\ |E_{\text{expected}}| + 50)},\ -0.12,\ +0.12\right)$$
- **每周现金分红**：按持仓市值自动派发——个股 **1.5%**，MC-600 ETF **1.7%**。
- **全市场熔断**：单周期 `≥ 3` 只个股跌幅 `≤ -10%` 或 ETF 跌幅 `≤ -7.5%` → 暂停交易 `3` 周期。
- **ST 与破产重组**：连续 `10` 周期 `< 10 CR` 戴帽 `*ST`（涨跌停 `±6%`，回升至 `≥ 15 CR` 摘帽）；`*ST` 下连续 `10` 周期 `< 6 CR` 触发破产重组（按现价 `50%` 清退旧股并重置 `100 CR` 重新上市）。
- **LED 大屏红石比较器模拟输出**：
  $$\text{Analog} = \operatorname{clamp}\!\left(\operatorname{round}\!\left(\frac{P - 0.5 \cdot P_{\text{base}}}{1.5 \cdot P_{\text{base}}} \times 15\right),\ 0,\ 15\right)$$

---

### 七、多语言支持、指令大全与安装构建

- **四套原生语言支持**：
  - `zh_cn` — **简体中文**
  - `zh_tw` — **繁體中文（台灣）**
  - `zh_hk` — **繁體中文（香港）/ 地道粵語**（在 Minecraft 语言菜单选择「繁體中文 (香港特別行政區)」即可直接体验完整地道粤语！）
  - `en_us` — **English**
- **玩家指令**：`/stock list` · `/stock my` · `/stock rank` · `/stock fx` · `/stock fxui` · `/stock loanui` · `/stock guide` · `/stock buy <代码> <数量> [杠杆]` · `/stock sell <代码> <数量>` · `/stock short <代码> <数量> [杠杆]` · `/stock cover <代码>` · `/stock order <takeprofit|stoploss> <代码> <目标价> <数量>` · `/stock loan <borrow|repay|status> [金额]` · `/stock deposit|withdraw <emerald|diamond|netherite> <数量>` · `/stock cert <withdraw|deposit>`
- **管理员指令**：`/stock admin step <N>` · `/stock admin setprice <代码> <价格>` · `/stock admin sentiment <代码> <值>` · `/stock admin news <代码> [rumor]` · `/stock admin earnings` · `/stock admin st` · `/stock admin breaker <on|off>` · `/stock admin fx <reset|set>` · `/stock admin debt <玩家> <clear|collect|seize>` · `/stock admin give` · `/stock admin reset`
- **安装与源码构建**：安装 **Minecraft `1.21.1`** + **NeoForge `21.1+`**（Java 21），将 `mc_stock_market-1.6.1.jar` 放入 `mods/` 目录即可；从源码构建并运行全部 21 项单元测试（含 10,000 周期稳定性模拟与四语言严格校验）：
  ```bash
  ./gradlew clean test build
  ```

---

## 繁體中文

**MC Stock Market** 是一款為 **Minecraft `1.21.1`（NeoForge）** 打造的完整動態金融生態模組。它在原版生存世界中引入了由 **CR（信用點）** 驅動的證券交易所、6 大產業上市企業與 MC-600 指數基金、央行外匯 AMM 流動性池、商業銀行借貸與催收體系、2D 多方塊牆面 LED 紅石大螢幕、實體紙本股權證、證券經紀人村民以及雙引擎量化定價系統——玩家日常的挖礦、建造、交易、打怪、附魔與供貨都會依機率影響行情，而持股特權與牛熊週期也會真實反哺原版生存能力。

### 目錄導覽
- [一、物品、方塊、合成配方與 NPC](#一物品方塊合成配方與-npc)
- [二、四大獨立金融大廳與核心玩法](#二四大獨立金融大廳與核心玩法)
- [三、六大上市企業、ETF 與大股東生存反哺](#三六大上市企業etf-與大股東生存反哺)
- [四、股價定價引擎與核心數學公式](#四股價定價引擎與核心數學公式)
- [五、哪些遊戲行為會影響股市？（完整機率與情緒值明細）](#五哪些遊戲行為會影響股市完整機率與情緒值明細)
- [六、央行外匯（AMM）、槓桿爆倉、段位、貸款、財報與熔斷公式](#六央行外匯amm槓桿爆倉段位貸款財報與熔斷公式)
- [七、多語言支援、指令大全與安裝建置](#七多語言支援指令大全與安裝建置)

---

### 一、物品、方塊、合成配方與 NPC

本模組內建 11 張原創 16×16 MC 像素美術貼圖，所有核心物品與方塊皆可在原版生存模式下合成取得：

| 物品 / 方塊 | 合成配方 | 核心用途與互動方式 |
| :--- | :--- | :--- |
| **便攜股市終端** (`stock_phone`) | 鐵錠 ×5 + 玻璃片 ×1 + 紅石 ×1 + 綠寶石 ×1 | 隨身右鍵隨時開啟金融終端；**貸款逾期強制清包抵債時的唯一永久豁免物品**。 |
| **交易所終端機** (`stock_terminal`) | 鐵方塊 ×6 + 玻璃 ×1 + 便攜股市終端 ×1 + 紅石方塊 ×1 | 放置於基地右鍵開啟交易大廳；同時作為 **證券經紀人村民的工作站點**。 |
| **牆面大盤 LED 螢幕** (`stock_led_board`) | 鐵錠 ×5 + 螢石粉 ×1 + 紅石 ×2 + 比較器 ×1（產出 `2` 塊） | 支援橫向 × 縱向最大 **`6×4`** 無縫 OLED 黑玻拼屏（視距 `96` 格）；**普通右鍵**整牆切換 3 種模式（全市場總覽+迷你折線 / 單股 3D K 線+紅石警戒線 / 央行外匯大螢幕）；**潛行+右鍵**切換監控標的；**持紅石粉右鍵**切換紅石告警模式（`OFF / BELOW -10% / ABOVE +10% / LIMIT`，觸發輸出 15 級紅石訊號並支援比較器類比輸出）；**持 LED 螢幕**緊貼放置可直接無縫擴屏並自動繼承相鄰面板設定。 |
| **實體股權證** (`stock_certificate`) | 透過交易所【實業與特權】提取或 `/stock cert withdraw` 簽發 | **空白股權證**：普通右鍵直達交易所簽發頁，**潛行+右鍵**自動消耗 1 張空白證並將持股最多股票的 1 股印成實體證。<br>**已簽發股權證**（附魔發光）：可放入物品展示框展示或面對面交易，死亡會掉落，右鍵即刻兌現回證券帳戶。 |
| **《MC 股市遊玩指南》** (`stock_guide_book`) | 首次進服自動免費贈送（或 書 ×1 + 綠寶石 ×1 合成） | 10 章節互動式多語言手冊，完整收錄玩法規則、漲跌機率與操作說明，支援滑鼠滾輪捲動與 `←/→` 翻頁。 |
| **證券經紀人村民**（職業 NPC） | 在無業村民旁放置「交易所終端機」自動轉職 | **普通右鍵**：1~5 級公平原版交易（書、望遠鏡、附魔之瓶、金蘋果、煙火等）。<br>**潛行+空手右鍵**：直達央行外匯大廳。<br>**潛行+手持 3 顆綠寶石右鍵**：購買 **75% 準確率** 的獨家內線消息！ |

---

### 二、四大獨立金融大廳與核心玩法

介面採用原版 MC 像素面板風格（清晰無模糊），視窗最頂部一鍵切換四大獨立大廳，按 `E` 或 `ESC` 隨時關閉；每次下單、兌換或借貸的成功/失敗原因皆於視窗頂部彈出醒目綠/紅即時狀態橫幅：

1. **證券交易所**：【交易】（40 根緊湊 OHLC 蠟燭圖 + MA5/MA10 + 自訂數量與 `MAX` + 做多/做空 + 最高 `5x` 槓桿 + T+0 即買即賣 + Lv.0 新手可直接做空）、【掛單】（止盈/止損離線自動觸發）、【實業與特權】（企業實物供貨訂單、大股東特權與股權證提取）、【紀錄】（最近 20 筆完整流水）。
2. **央行外匯大廳**：【實物兌換】（綠寶石/鑽石/獄髓錠與 CR 雙向階梯滑點兌換）與【外匯合約】（CR 本位匯率做多/做空與最高 `5x` 槓桿）。
3. **商業銀行貸款大廳**：獨立信用檔案、隨段位提升的信貸額度、自訂借還款、每日計息、逾期依序清包抵債與鐵魔像催收員。
4. **我的持倉大廳**：獨立寬螢幕管理全部股票現貨、股票做空/槓桿合約與外匯合約，即時損益與一鍵全平。

> 新玩家首次進服即贈 **200 CR** 啟動資金與《遊玩指南》。

---

### 三、六大上市企業、ETF 與大股東生存反哺

**大股東條件**（貸款未逾期且滿足任一）：$\text{已解鎖持股} \ge 20\text{ 股}$ 或 $(\text{已解鎖持股} \times \text{當前股價}) \ge 2000\text{ CR}$。大股東特權、牛市加成與企業供貨訂單 **100% 穩定生效**。

| 代碼 | 公司名稱 | 核心賽道 | 企業實物供貨訂單（100% 利多 `+45`，每日限 2 單） | 常規大股東特權 | 超級牛市二階強化（`≥ 140 CR` / ETF `≥ 135 CR`） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩礦業 | 採礦冶金 | 32 鐵錠 → `+95 CR` | 挖掘加速 I（`Y < 0` 升 II）+ 挖礦 `30%` 額外 `+4` 經驗 | 挖掘加速 II + 挖礦額外掉礦石（大股東 `50%` / 全服 `25%`）+ 熔煉額外經驗（`≤ 65 CR` 地下非股東偶發 `5%` 挖掘疲勞） |
| **IGS** | 鐵魔像安保 | 防禦安保 | 32 箭矢 → `+100 CR` | 抗性提升 I + 18 格鐵魔像護衛 + 殺怪 `+2 CR` + 血量 `< 30%` 救命護盾（吸收 III + 抗性 II，90 秒冷卻） | 週期性傷害吸收 I + 殺怪賞金升至 `+5 CR` |
| **BKC** | 方塊建工 | 基建建材 | 64 石磚 → `+80 CR` | 原生 1.21.1 方塊互動距離 **`+1.5` 格** + 建造急迫 I + `14%` 返還普通方塊 | 建造距離擴至 **`+2.5` 格** + **`25%`** 返還方塊 + 全服每放 32 格發 **`+8 CR`** 補貼 |
| **EEX** | 終界速運 | 維度物流 | 8 終界珍珠 → `+120 CR` | 迅捷 I + 終界珍珠免摔傷 + 珍珠/鞘翅煙火節省 | 迅捷 II + 跳躍提升 II + **`35%`** 機率省珍珠與鞘翅煙火 |
| **VAG** | 村民農食 | 農業食品 | 32 小麥 → `+85 CR` | 飢餓消耗降 35% + 成熟作物**必定雙倍掉落** | 自動緩慢回復飽食度 + 動物繁殖 **`40%`** 機率生雙胞胎幼崽 |
| **RST** | 紅石科技 | 電路附魔 | 16 紅石方塊 → `+110 CR` | 附魔台消耗減免 + 經驗獲取提升 | 附魔等級消耗降 **`40%`** + 經驗獲取升 **`65%`** |
| **ETF** | MC-600 指數基金 | 大盤指數 | —（等權追蹤 6 股均價） | 村莊英雄 I + 幸運 I | 全服**黃金時代**：全員村莊英雄 I + 幸運 I，挖礦/釣魚/殺怪額外 `+1 CR` |

---

### 四、股價定價引擎與核心數學公式

- **雙節拍時脈**：每 **2 秒**（`40 ticks`，`live_refresh_ticks`）執行即時微波動；每 **15 秒**（`300 ticks`，`kline_candle_ticks`）結算定型 1 根 OHLC K 線；新存檔開局即預填 **24 根** 歷史走勢。
- **2 秒即時微波動**：
  $$\Delta r_{\text{micro}} = \operatorname{clamp}\!\Big(r_{\text{noise}}^{\mu} + 0.08\mu_{\text{regime}} + r_{\text{rot}}^{\mu} + 0.010\tanh(S_t/60),\ -0.012,\ +0.012\Big), \quad S_{t+1} = 0.96 S_t$$
  其中 $r_{\text{noise}}^{\mu} = \operatorname{clamp}(\mathcal{N}(0,1)\cdot 0.0022\sigma_{\text{regime}}, -0.007, +0.007)$，$r_{\text{rot}}^{\mu} = +0.0014$（熱）$/ -0.0012$（冷）。
- **15 秒 K 線收盤結算**：
  $$\Delta R = \operatorname{clamp}\!\Big(r_{\text{noise}} + 0.75\mu_{\text{regime}} + r_{\text{rot}} + 0.085\tanh(S/55) + 0.010\ln(100/\max(5,P)) + r_{\text{inst}},\ -L,\ +L\Big)$$
  - $r_{\text{noise}} = \operatorname{clamp}(\mathcal{N}(0,1)\cdot 0.015\sigma_{\text{regime}}, -0.045, +0.045)$；板塊輪動每 `10~16` 根 K 線換 1 熱（`+0.008`）1 冷（`-0.007`）；機構止盈/抄底：$P>180$ 時 $-\min(0.028,(P-180)/1600)$，$P<40$（非 ST）時 $+\min(0.025,(40-P)/950)$；漲跌停正常 `±12%` / `*ST` `±6%`；收盤保留 **55%** 情緒慣性；$P_{\text{ETF}} = \frac{1}{6}\sum P_i$。
- **五大自主趨勢狀態（每 `10~18` 根重抽）**：`SIDEWAYS`（25%, $\mu=0, \sigma=1.0$）· `SLOW_BULL`（25%, $+0.012, 1.15$）· `SLOW_BEAR`（20%, $-0.012, 1.15$）· `CRAZY_BULL`（15%, $+0.028, 1.45$）· `CRASH_PANIC`（15%, $-0.026, 1.50$）。
- **防刷屏保護**：絲綢之觸挖礦免疫；最近 **512 格** 放置方塊 LRU 防放拆刷礦；**60 秒滾動邊際遞減**（`0~50` 100%、`50~100` 30%、`>100` 0%）；自適應人數上限 `SOLO(±65, 2.5×)` / `SMALL(±45, 1.6×)` / `MULTI(±30, 1.1×)`；單筆獲利 `≤ 400 CR` 零罰則，僅極端自拉單筆獲利 `> 400 CR` 且自身情緒 `≥ 25` 並佔全服 `≥ 80%` 徵收 **25%** 調節稅。

---

### 五、哪些遊戲行為會影響股市？（完整機率與情緒值明細）

命中機率時於狀態列顯示 `【股市聯動】`，預估漲跌幅 $\text{estPct} = 11\% \times \tanh(S_{\text{applied}} / 55)$：

| 觸發檔位 | 機率 | 具體遊戲行為 | 標的 | 原始情緒 `ΔS` |
| :--- | :---: | :--- | :---: | :---: |
| **高頻日常** | **28%** | 挖煤/銅/青金石礦 · 挖鐵/金/地獄金礦 · 挖紅石礦 · 收成熟作物 · 吃普通食物 · 放普通建築方塊 · 拆石磚/磚/玻璃 · 拆紅石元件 · 殺普通怪物 | `DSM` / `RST` / `VAG` / `BKC` / `IGS` | `-2.5` · `-5.5` · `-6.0` · `-3.5` · `+6.0` · `+2.5` · `-2.0` · `-6.0` · `-4.0` |
| **交易聯動** | **35%** | 與村民完成任意交易 | `VAG` / `BKC` | `+4.0` / `+3.0` |
| **中頻進階** | **50%** | 挖綠寶石礦 (`DSM -8`) · 放紅石元件 (`RST +8`) · 合成裝備/工具/盾（普/鑽/獄髓 `DSM +10/+22/+50` & `IGS 0.45×`） · 合成紅石 (`RST +12`) · 合成建材 (`BKC +7`) · 鐵砧 (`DSM +15`) · 熔煉礦錠 (`DSM +2.5×數`, 上限 `+35`) · 釣魚 (`VAG +12`) · 吃高級食物 (`VAG +14`) · 宰殺牲畜 (`VAG -6.5`) · 殺終界使者/界伏蚌 (`EEX -7.5`) | 對應板塊 | 依左列各項數值 |
| **稀有高值** | **58%** | 挖鑽石礦 (`DSM -20`) · 挖遠古遺骸 (`DSM -40`) · 放界伏盒 (`EEX +20`) · 附魔 (`RST +18/+38`) · 繁殖幼崽 (`VAG +16`) · 跨維度傳送 (`EEX +30`) · 苦力怕爆炸 (`IGS +25×env`, `BKC +12×env`) · TNT 爆破 (`BKC +38×env`) | 對應板塊 | 依左列各項數值 |
| **全服大事** | **78%** | 放烽火台 (`DSM +65`) · 睡覺跳夜 (`IGS -28`) · 玩家被怪殺 (`IGS +45×env`) · 摔死/異界陣亡 (`EEX -35/-55×env`) · 殺終界龍 (`EEX +130×env`, `IGS -75×env`) · 殺凋零怪/伏守者 (`IGS -80×env`, `DSM +45×env`) | 對應板塊 | 依左列各項數值 |
| **商業合約** | **100%** | **企業實物供貨訂單**（每檔每人每日限 2 單） | 對應個股 | **`+45.0`**（必觸發 + `80~120 CR` 報酬） |

> **自然環境與外匯聯動**：入夜 `VAG +15×env` · 滿月 `IGS +20×env` · 新月 `IGS -15×env` · 村莊突襲 `IGS +45×env` · 雷雨 `RST -10×env` · 週期低建（`<20` 格）`BKC -8.0` · 央行存入鑽石每顆對 `DSM -2.0`，存入綠寶石每顆對 `VAG +0.2`。

---

### 六、央行外匯（AMM）、槓桿爆倉、段位、貸款、財報與熔斷公式

- **外匯 AMM**：$\text{Spot}(I) = \operatorname{clamp}(R_{\text{base}} e^{-k I/\text{Scale}}, R_{\min}, R_{\max})$，逐顆中點積分（存入 $I+0.5$、取出 $I-0.5$）；超每日軟上限加收 $2k$ 與 **5%** 衝擊稅；每 15 秒 $I_{\text{next}} = 0.92 I + \Delta_{\text{safeHaven}} + \Delta_{\text{sector}} + \Delta_{\text{noise}}$。
  - `EMR/CR`（綠寶石）：基準 `10`，區間 `[4,22]`，$k=0.32$，`Scale=256`，費率 `1.2%/1.5%`，軟上限 `192`（設定預設 `128`）。
  - `DIA/CR`（鑽石）：基準 `100`，區間 `[50,240]`，$k=0.28$，`Scale=64`，費率 `1.0%/1.2%`，軟上限 `48`（設定預設 `32`）。
  - `NET/CR`（獄髓錠）：基準 `800`，區間 `[450,1650]`，$k=0.25$，`Scale=16`，費率 `1.0%/1.5%`，軟上限 `12`（設定預設 `8`）。
- **稅費與 85% 線上強平**：現貨買 `0.3%` / 賣 `0.8% × 段位折扣`；外匯合約費 `0.2%`；$\text{Margin} = P_{\text{entry}} Q / \text{Leverage}$；浮虧 $\le -0.85 \cdot \text{Margin}$ 僅於**線上**強平（離線保護），穿倉負額轉為 1 日寬限債務。
- **5 級交易員段位**：Lv.0（`0`, 貸 `1k`, 3 單, `2x`）→ Lv.1（`5k`, 貸 `3k`, 5 單, 9 折稅, `3x`）→ Lv.2（`25k`, 貸 `10k`, 8 單, 8 折稅, `5x`, MA5）→ Lv.3（`100k`, 貸 `30k`, 12 單, 7 折稅, `5x`, MA10）→ Lv.4（`500k`, 貸 `100k`, 無限單, 5 折稅, `5x`, 上線播報）。
- **貸款、財報、分紅、熔斷、ST 與 LED 比較器**：貸款 7 日期（正常日息 `2%` / 逾期 `5%`，逾期依序扣現→強平股票→清包抵債，`stock_phone` 永久豁免，滿 1 日召催收員）；每 7 日財報跳空 $\operatorname{clamp}(0.08\frac{E_{\text{actual}}-E_{\text{expected}}}{\max(50,|E_{\text{expected}}|+50)}, -12\%, +12\%)$，現金分紅個股 `1.5%` / ETF `1.7%`；單週期 `≥3` 股跌 `≤-10%` 或 ETF `≤-7.5%` 熔斷 `3` 週期；連 10 週期 `<10 CR` 戴帽 `*ST`（`±6%`，`≥15` 摘帽），`*ST` 下連 10 週期 `<6 CR` 破產 5 折清退並重置 `100 CR`；LED 比較器類比訊號 $\operatorname{clamp}(\operatorname{round}(\frac{P-0.5P_{\text{base}}}{1.5P_{\text{base}}}\times 15),0,15)$。

---

### 七、多語言支援、指令大全與安裝建置

- **四套原生語言**：`zh_cn`（简体中文）· `zh_tw`（繁體中文-台灣）· `zh_hk`（繁體中文-香港 / 地道粵語）· `en_us`（English）。
- **指令**：玩家 `/stock list | my | rank | fx | fxui | loanui | guide | buy/sell/short/cover | order | loan | deposit/withdraw | cert`；管理員 `/stock admin step | setprice | sentiment | news | earnings | st | breaker | fx | debt | give | reset`。
- **安裝與建置**：需 Minecraft `1.21.1` + NeoForge `21.1+`（Java 21），將 `mc_stock_market-1.6.1.jar` 放入 `mods/`；原始碼建置執行 `./gradlew clean test build`。

---

## 粵語 (繁體中文-香港)

> 喺 Minecraft 遊戲語言揀選 **「繁體中文 (香港特別行政區)」(`zh_hk`)** 就會自動載入完整地道粵語版本！

**MC Stock Market** 係一款專為 **Minecraft `1.21.1`（NeoForge）** 打造嘅完整動態金融生態 Mod。佢喺原版生存世界入面引入由 **CR（信用點）** 驅動嘅證券交易所、6 大行業上市企業同 MC-600 指數基金、央行外匯 AMM 流動性池、商業銀行借貸同追數體系、2D 多方塊掛牆 LED 紅石大芒、實體紙質股權證、證券經紀村民同雙引擎量化定價系統——你日常掘礦、起樓、交易、斬怪、附魔同交貨都會按機率推郁行情，而大股東特權同牛熊週期亦會反過嚟強化你嘅原版生存能力。

### 目錄導航
- [一、物品、方塊、合成配方同 NPC](#一物品方塊合成配方同-npc)
- [二、四大獨立金融大廳同核心玩法](#二四大獨立金融大廳同核心玩法)
- [三、六大上市企業、ETF 同大股東生存反哺](#三六大上市企業etf-同大股東生存反哺)
- [四、股價定價引擎同核心數學公式](#四股價定價引擎同核心數學公式)
- [五、邊啲遊戲行為會影響股市？（完整機率同情緒值明細）](#五邊啲遊戲行為會影響股市完整機率同情緒值明細)
- [六、央行外匯（AMM）、孖展斬倉、段位、借貸、財報同熔斷公式](#六央行外匯amm孖展斬倉段位借貸財報同熔斷公式)
- [七、多語言支援、指令大全同安裝編譯](#七多語言支援指令大全同安裝編譯)

---

### 一、物品、方塊、合成配方同 NPC

本 Mod 內置 11 張原創 16×16 MC 像素美術貼圖，全部核心物品同方塊都可以喺原版生存合成出嚟：

| 物品 / 方塊 | 合成配方 | 核心用途同互動方法 |
| :--- | :--- | :--- |
| **手提股市終端** (`stock_phone`) | 鐵錠 ×5 + 玻璃片 ×1 + 紅石 ×1 + 綠寶石 ×1 | 隨身右鍵隨時打開金融終端；**借錢走數逾期強制清袋抵債嗰陣唯一永久豁免嘅物品**。 |
| **交易所終端機** (`stock_terminal`) | 鐵磚 ×6 + 玻璃 ×1 + 手提股市終端 ×1 + 紅石磚 ×1 | 擺喺屋企右鍵打開交易大廳；亦係 **證券經紀村民嘅工作站方塊**。 |
| **掛牆大盤 LED 芒** (`stock_led_board`) | 鐵錠 ×5 + 螢石粉 ×1 + 紅石 ×2 + 比較器 ×1（一次出 `2` 塊） | 支援打橫 × 打直最大 **`6×4`** 無縫 OLED 黑玻駁芒（視距 `96` 格）；**普通右鍵**成幅牆切換 3 種模式（大市總覽+迷你折線 / 單股 3D 陰陽燭+紅石警戒線 / 央行外匯大芒）；**蹲低+右鍵**換監控隻股；**揸紅石粉右鍵**校紅石警報模式（`OFF / BELOW -10% / ABOVE +10% / LIMIT`，中咗即出 15 級紅石訊號兼支援比較器模擬輸出）；**揸住 LED 芒**緊貼駁落去直接無縫擴芒兼自動繼承隔離面板設定。 |
| **實體股權證** (`stock_certificate`) | 經交易所【實業與特權】提取或者 `/stock cert withdraw` 簽發 | **空白股權證**：普通右鍵直飛交易所簽發頁，**蹲低+右鍵**自動用 1 張空白證將你揸得最多嗰隻股印 1 股落紙度。<br>**已簽發股權證**（發光）：擺展示框威吓或者面對面交收都得，死咗會跌，右鍵即刻兌現入返證券戶口。 |
| **《MC 股市攻略天書》** (`stock_guide_book`) | 第一次入服自動免費派（或者 書 ×1 + 綠寶石 ×1 合成） | 10 章節互動多語言攻略書，寫齊玩法規則、升跌機率同操作教學，支援滑鼠滾輪同 `←/→` 揭頁。 |
| **證券經紀村民**（職業 NPC） | 喺無業村民隔離擺部「交易所終端機」就會轉職 | **普通右鍵**：1~5 級公平原版交易（書、望遠鏡、經驗樽、金蘋果、煙花等）。<br>**蹲低+空手右鍵**：直入央行外匯大廳。<br>**蹲低+揸住 3 粒綠寶石右鍵**：買 **75% 準確度** 獨家內幕貼士！ |

---

### 二、四大獨立金融大廳同核心玩法

介面採用原版 MC 像素面板風格（高清唔模糊），視窗頂頭一鍵切換四大獨立大廳，撳 `E` 或者 `ESC` 隨時秒熄；每次買賣、兌換或者借還錢結果都會喺視窗正上方彈出醒目綠/紅即時狀態橫幅：

1. **證券交易所**：【交易】（40 支緊湊 OHLC 陰陽燭 + MA5/MA10 + 自訂數量同 `MAX` + 做好/沽空 + 最高 `5x` 槓桿 + T+0 即買即沽 + Lv.0 新手即刻沽空得）、【掛單】（止賺/止蝕離線自動成交）、【實業與特權】（企業實物供貨單、大股東特權同股權證提取）、【紀錄】（最近 20 筆完整流水）。
2. **央行外匯大廳**：【實物兌換】（綠寶石/鑽石/地獄合金錠同 CR 雙向階梯滑點找換）同【外匯合約】（CR 本位匯率做好/沽空同最高 `5x` 槓桿）。
3. **商業銀行借貸大廳**：獨立信貸檔案、跟段位升級嘅借貸額度、自訂借還款、每日計息、走數依序清袋抵債同鐵巨人收數佬。
4. **我嘅持倉大廳**：獨立闊芒管理全部股票現貨、股票沽空/孖展單同外匯合約，即時睇住浮動盈虧同一鍵全平。

> 新玩家第一次入服即送 **200 CR** 本金同《攻略天書》。

---

### 三、六大上市企業、ETF 同大股東生存反哺

**大股東條件**（冇走數逾期兼符合其一）：$\text{已解鎖持股} \ge 20\text{ 股}$ 或者 $(\text{已解鎖持股} \times \text{現價}) \ge 2000\text{ CR}$。大股東特權、牛市加成同企業供貨單 **100% 穩定生效**。

| 代號 | 公司名稱 | 核心賽道 | 企業實物供貨單（100% 利好 `+45`，每日限 2 單） | 常規大股東特權 | 超級大牛市二階強化（`≥ 140 CR` / ETF `≥ 135 CR`） |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | 深板岩礦業 | 採礦冶金 | 32 鐵錠 → `+95 CR` | 急迫 I（`Y < 0` 升 II）+ 掘礦 `30%` 額外 `+4` 經驗 | 急迫 II + 掘礦額外跌礦（大股東 `50%` / 全服 `25%`）+ 燒礦額外經驗（`≤ 65 CR` 地底非股東偶發 `5%` 掘礦疲勞） |
| **IGS** | 鐵巨人安保 | 防禦安保 | 32 支箭 → `+100 CR` | 抗性提升 I + 18 格鐵巨人護駕 + 斬怪 `+2 CR` + 殘血 `< 30%` 救命護盾（吸收 III + 抗性 II，90 秒冷卻） | 定期傷害吸收 I + 斬怪賞金加到 `+5 CR` |
| **BKC** | 方塊建工 | 基建建材 | 64 石磚 → `+80 CR` | 原生 1.21.1 起樓手長 **`+1.5` 格** + 起樓急迫 I + `14%` 慳返普通方塊 | 起樓手長加到 **`+2.5` 格** + **`25%`** 慳返方塊 + 全服每起 32 格派 **`+8 CR`** 津貼 |
| **EEX** | 終界速運 | 維度物流 | 8 終界珍珠 → `+120 CR` | 迅捷 I + 終界珍珠免跌傷 + 慳珍珠/鞘翅煙花 | 迅捷 II + 跳躍提升 II + **`35%`** 機率慳珍珠同鞘翅煙花 |
| **VAG** | 村民農食 | 農業食品 | 32 小麥 → `+85 CR` | 飢餓消耗減 35% + 成熟作物**必定雙倍掉落** | 自動慢慢回飽食度 + 動物繁殖 **`40%`** 機率生孖生幼崽 |
| **RST** | 紅石科技 | 電路附魔 | 16 紅石磚 → `+110 CR` | 附魔台慳等級 + 經驗獲取提升 | 附魔等級消耗減 **`40%`** + 經驗獲取加 **`65%`** |
| **ETF** | MC-600 指數基金 | 大市指數 | —（等權追蹤 6 股均價） | 村莊英雄 I + 幸運 I | 全服**黃金時代**：全員村莊英雄 I + 幸運 I，掘礦/釣魚/斬怪額外 `+1 CR` |

---

### 四、股價定價引擎同核心數學公式

- **雙節奏時鐘**：每 **2 秒**（`40 ticks`，`live_refresh_ticks`）行一次即時微波動；每 **15 秒**（`300 ticks`，`kline_candle_ticks`）收市定型 1 支 OHLC 陰陽燭；新存檔開局自動預填 **24 支** 歷史走勢。
- **2 秒即時微波動**：
  $$\Delta r_{\text{micro}} = \operatorname{clamp}\!\Big(r_{\text{noise}}^{\mu} + 0.08\mu_{\text{regime}} + r_{\text{rot}}^{\mu} + 0.010\tanh(S_t/60),\ -0.012,\ +0.012\Big), \quad S_{t+1} = 0.96 S_t$$
  其中 $r_{\text{noise}}^{\mu} = \operatorname{clamp}(\mathcal{N}(0,1)\cdot 0.0022\sigma_{\text{regime}}, -0.007, +0.007)$，$r_{\text{rot}}^{\mu} = +0.0014$（熱）$/ -0.0012$（冷）。
- **15 秒 K 線收市結算**：
  $$\Delta R = \operatorname{clamp}\!\Big(r_{\text{noise}} + 0.75\mu_{\text{regime}} + r_{\text{rot}} + 0.085\tanh(S/55) + 0.010\ln(100/\max(5,P)) + r_{\text{inst}},\ -L,\ +L\Big)$$
  - $r_{\text{noise}} = \operatorname{clamp}(\mathcal{N}(0,1)\cdot 0.015\sigma_{\text{regime}}, -0.045, +0.045)$；板塊輪動每 `10~16` 支 K 線換 1 熱（`+0.008`）1 冷（`-0.007`）；大戶食胡/撈底：$P>180$ 減 $\min(0.028,(P-180)/1600)$，$P<40$（非 ST）加 $\min(0.025,(40-P)/950)$；升跌停正常 `±12%` / `*ST` `±6%`；收市保留 **55%** 情緒慣性；$P_{\text{ETF}} = \frac{1}{6}\sum P_i$。
- **五大自主趨勢狀態（每 `10~18` 支重抽）**：`SIDEWAYS`（25%, $\mu=0, \sigma=1.0$）· `SLOW_BULL`（25%, $+0.012, 1.15$）· `SLOW_BEAR`（20%, $-0.012, 1.15$）· `CRAZY_BULL`（15%, $+0.028, 1.45$）· `CRASH_PANIC`（15%, $-0.026, 1.50$）。
- **防刷屏保護**：絲綢之觸掘礦唔計；最近 **512 格** 放方塊 LRU 防放完即拆；**60 秒滾動邊際遞減**（`0~50` 100%、`50~100` 30%、`>100` 0%）；人數自適應上限 `SOLO(±65, 2.5×)` / `SMALL(±45, 1.6×)` / `MULTI(±30, 1.1×)`；單筆賺 `≤ 400 CR` 零罰則，淨係極端自泵單筆賺 `> 400 CR` 兼自己情緒 `≥ 25` 同佔全服 `≥ 80%` 先抽 **25%** 調節稅。

---

### 五、邊啲遊戲行為會影響股市？（完整機率同情緒值明細）

中機率嗰陣底部 ActionBar 會彈出 `【股市聯動】`，預估升跌幅 $\text{estPct} = 11\% \times \tanh(S_{\text{applied}} / 55)$：

| 觸發檔位 | 機率 | 具體遊戲行為 | 標的 | 原始情緒 `ΔS` |
| :--- | :---: | :--- | :---: | :---: |
| **高頻日常** | **28%** | 掘煤/銅/青金石礦 · 掘鐵/金/地獄金礦 · 掘紅石礦 · 割成熟農作物 · 食普通食物 · 放普通建築方塊 · 拆石磚/磚/玻璃 · 拆紅石元件 · 打普通怪物 | `DSM` / `RST` / `VAG` / `BKC` / `IGS` | `-2.5` · `-5.5` · `-6.0` · `-3.5` · `+6.0` · `+2.5` · `-2.0` · `-6.0` · `-4.0` |
| **交易聯動** | **35%** | 同村民完成任何交易 | `VAG` / `BKC` | `+4.0` / `+3.0` |
| **中頻進階** | **50%** | 掘綠寶石礦 (`DSM -8`) · 放紅石元件 (`RST +8`) · 合成裝備/工具/盾（普/鑽/獄髓 `DSM +10/+22/+50` & `IGS 0.45×`） · 合成紅石 (`RST +12`) · 合成建材 (`BKC +7`) · 鐵砧 (`DSM +15`) · 熔爐燒礦錠 (`DSM +2.5×數`, 上限 `+35`) · 釣魚 (`VAG +12`) · 食靚食物 (`VAG +14`) · 劏牲口 (`VAG -6.5`) · 打終界使者/界伏蚌 (`EEX -7.5`) | 對應板塊 | 依左邊數值 |
| **稀有高價** | **58%** | 掘鑽石礦 (`DSM -20`) · 掘遠古殘骸 (`DSM -40`) · 放界伏盒 (`EEX +20`) · 附魔 (`RST +18/+38`) · 繁殖幼崽 (`VAG +16`) · 轉維度傳送 (`EEX +30`) · 苦力怕爆炸 (`IGS +25×env`, `BKC +12×env`) · TNT 爆破 (`BKC +38×env`) | 對應板塊 | 依左邊數值 |
| **全服大事** | **78%** | 放烽火台 (`DSM +65`) · 瞓覺跳夜 (`IGS -28`) · 玩家俾怪打死 (`IGS +45×env`) · 跌死/異界陣亡 (`EEX -35/-55×env`) · 屠龍 (`EEX +130×env`, `IGS -75×env`) · 殺凋零怪/監守者 (`IGS -80×env`, `DSM +45×env`) | 對應板塊 | 依左邊數值 |
| **商業合約** | **100%** | **企業實物供貨單**（每隻股每人每日限 2 單） | 對應個股 | **`+45.0`**（必中 + `80~120 CR` 報酬） |

> **自然環境同外匯聯動**：入夜 `VAG +15×env` · 滿月 `IGS +20×env` · 新月 `IGS -15×env` · 村莊襲擊 `IGS +45×env` · 行雷閃電 `RST -10×env` · 單週期放方塊 `<20` 令 `BKC -8.0` · 央行存入鑽石每粒對 `DSM -2.0`，存入綠寶石每粒對 `VAG +0.2`。

---

### 六、央行外匯（AMM）、孖展斬倉、段位、借貸、財報同熔斷公式

- **外匯 AMM**：$\text{Spot}(I) = \operatorname{clamp}(R_{\text{base}} e^{-k I/\text{Scale}}, R_{\min}, R_{\max})$，逐粒中點積分計價（存入 $I+0.5$、攞走 $I-0.5$）；過每日軟上限收 $2k$ 同 **5%** 衝擊稅；每 15 秒 $I_{\text{next}} = 0.92 I + \Delta_{\text{safeHaven}} + \Delta_{\text{sector}} + \Delta_{\text{noise}}$。
  - `EMR/CR`（綠寶石）：基準 `10`，區間 `[4,22]`，$k=0.32$，`Scale=256`，費率 `1.2%/1.5%`，軟上限 `192`（設定預設 `128`）。
  - `DIA/CR`（鑽石）：基準 `100`，區間 `[50,240]`，$k=0.28$，`Scale=64`，費率 `1.0%/1.2%`，軟上限 `48`（設定預設 `32`）。
  - `NET/CR`（地獄合金錠）：基準 `800`，區間 `[450,1650]`，$k=0.25$，`Scale=16`，費率 `1.0%/1.5%`，軟上限 `12`（設定預設 `8`）。
- **稅費同 85% 在線斬倉**：正股買 `0.3%` / 賣 `0.8% × 段位折扣`；外匯合約費 `0.2%`；$\text{Margin} = P_{\text{entry}} Q / \text{Leverage}$；浮虧 $\le -0.85 \cdot \text{Margin}$ 淨係喺**在線**時斬倉（嚴格離線保護），穿倉負數變做 1 日寬限強制債項。
- **5 級交易員段位**：Lv.0（`0`, 借 `1k`, 3 單, `2x`）→ Lv.1（`5k`, 借 `3k`, 5 單, 9 折稅, `3x`）→ Lv.2（`25k`, 借 `10k`, 8 單, 8 折稅, `5x`, MA5）→ Lv.3（`100k`, 借 `30k`, 12 單, 7 折稅, `5x`, MA10）→ Lv.4（`500k`, 借 `100k`, 無限單, 5 折稅, `5x`, 上線播報）。
- **借貸、財報、派息、熔斷、ST 同 LED 比較器**：借貸 7 日還款期（正常日息 `2%` / 逾期 `5%`，走數依次扣現→強斬股票→清袋抵債，`stock_phone` 永久豁免，滿 1 日召鐵巨人收數佬）；每 7 日財報跳空 $\operatorname{clamp}(0.08\frac{E_{\text{actual}}-E_{\text{expected}}}{\max(50,|E_{\text{expected}}|+50)}, -12\%, +12\%)$，每週現金派息個股 `1.5%` / ETF `1.7%`；單週期 `≥3` 股跌 `≤-10%` 或者 ETF `≤-7.5%` 熔斷 `3` 週期；連 10 週期 `<10 CR` 戴帽 `*ST`（`±6%`，`≥15` 摘帽），`*ST` 下連 10 週期 `<6 CR` 破產 5 折清退重置 `100 CR`；LED 比較器模擬訊號 $\operatorname{clamp}(\operatorname{round}(\frac{P-0.5P_{\text{base}}}{1.5P_{\text{base}}}\times 15),0,15)$。

---

### 七、多語言支援、指令大全同安裝編譯

- **四套原生語言**：`zh_cn`（简体中文）· `zh_tw`（繁體中文-台灣）· `zh_hk`（繁體中文-香港 / 地道粵語）· `en_us`（English）。
- **指令**：玩家 `/stock list | my | rank | fx | fxui | loanui | guide | buy/sell/short/cover | order | loan | deposit/withdraw | cert`；管理員 `/stock admin step | setprice | sentiment | news | earnings | st | breaker | fx | debt | give | reset`。
- **安裝同編譯**：需要 Minecraft `1.21.1` + NeoForge `21.1+`（Java 21），將 `mc_stock_market-1.6.1.jar` 放入 `mods/`；由源碼編譯執行 `./gradlew clean test build`。

---

## English

**MC Stock Market** is a complete dynamic financial ecosystem mod for **Minecraft `1.21.1` (NeoForge)**. It introduces a Credit (`CR`)-based Stock Exchange with 6 industry-sector companies & the MC-600 Index ETF, a Central Bank AMM FX Liquidity Pool, Commercial Bank loans & Iron Golem debt collectors, a 2D multi-block Wall LED redstone display, physical paper Stock Certificates, Securities Broker villagers, and a dual-engine quantitative pricing model—your everyday mining, building, trading, combat, enchanting, and supply deliveries probabilistically move the market, while shareholder perks and bull/bear cycles directly feed back into vanilla survival.

### Table of Contents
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
| **Wall LED Market Board** (`stock_led_board`) | 5× Iron Ingot + 1× Glowstone Dust + 2× Redstone + 1× Comparator (yields `2`) | Seamlessly tiles up to **`6×4`** fullbright OLED dark-glass walls (`96`-block view distance). **Right-Click**: cycles 3 live modes across the entire wall (Market Overview w/ mini sparklines · Single-Stock 3D K-Line w/ redstone alert line · Central Bank FX Wall); **Shift+Right-Click**: cycles ticker; **Redstone Dust**: cycles redstone alert mode (`OFF / BELOW -10% / ABOVE +10% / LIMIT`, power-15 + comparator output); placing another LED panel expands seamlessly and inherits settings. |
| **Physical Stock Certificate** (`stock_certificate`) | Withdrawn via Exchange `[Supply & Perks]` or `/stock cert withdraw` | **Blank Cert**: Right-Click opens `[Supply & Perks]`; **Shift+Right-Click** consumes 1 blank cert to quick-issue 1 share of your largest holding.<br>**Issued Cert** (glowing foil): display in Item Frames or trade face-to-face; drops on death; Right-Click to redeem into your account. |
| **MC Stock Play Guide** (`stock_guide_book`) | Auto-granted on first join (or craft 1× Book + 1× Emerald) | 10-chapter interactive multilingual handbook with scroll-wheel & arrow-key navigation covering all mechanics, probabilities, and commands. |
| **Securities Broker Villager** (Profession) | Place a `Stock Terminal` near an unemployed villager | **Right-Click**: balanced Tier 1–5 trades (books, spyglass, XP bottles, golden apples, fireworks).<br>**Shift+Empty-Hand Right-Click**: opens Central Bank FX Hall.<br>**Shift+3 Emeralds Right-Click**: buys a **75%-accurate Insider Tip**! |

---

### 2. Four Dedicated Financial Halls & Core Gameplay

Crisp, blur-free MC-native UI with top tabs to switch halls instantly, `E`/`ESC` quick close, and top green/red live status banners for every action:

1. **Stock Exchange**: `[Trade]` (40-bar OHLC candlesticks, MA5/MA10 unlockable, `Input + MAX`, Long/Short, 1x–5x leverage, T+0 instant trading, Lv.0 rookie shorting), `[Orders]` (Take-Profit & Stop-Loss orders that trigger even while offline), `[Supply & Perks]` (Corporate Physical Supply Orders, Major Shareholder perks, certificate issuing), `[Log]` (last 20 trades).
2. **Central Bank FX Hall**: `[Physical Swap]` (Emeralds, Diamonds, and Netherite Ingots ↔ CR via AMM stepped slippage) and `[FX Contracts]` (CR-settled FX Long/Short leveraged positions up to `5x`).
3. **Commercial Bank Loans**: Credit profile, rank-scaled credit limit, custom borrow/repay, daily interest, overdue asset/inventory seizure, and Iron Golem Debt Collectors.
4. **My Positions Hall**: Full-width portfolio desk managing all spot holdings, leveraged/short stock positions, and FX contracts with live PnL and one-click close/close-all.

> Every new player starts with **200 CR** and the auto-granted Play Guide Book.

---

### 3. Listed Companies, ETF & Survival Feedback Perks

**Major Shareholder Qualification** (no overdue loan, either condition): $\text{Unlocked Shares} \ge 20$ OR $(\text{Unlocked Shares} \times \text{Price}) \ge 2000\text{ CR}$. All shareholder perks, bull bonuses, and supply orders trigger **100% reliably**.

| Ticker | Company | Sector | Corporate Supply Order (100% `+45`, 2/Day) | Base Major Shareholder Perks | Super-Bull Tier-2 (`≥ 140 CR` / ETF `≥ 135 CR`) |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **DSM** | Deepslate Mining | Mining & Metallurgy | 32 Iron Ingots → `+95 CR` | Haste I (`Y<0` → II) + `30%` chance `+4` mining XP | Haste II + bonus ore drops (`50%` major / `25%` server) + smelting XP (`≤ 65 CR`: `5%` underground fatigue for non-holders) |
| **IGS** | Iron Golem Security | Defense & Security | 32 Arrows → `+100 CR` | Resistance I + 18-block Golem protection + `+2 CR` mob bounty + `<30%` HP emergency shield (Absorption III + Resistance II, 90s CD) | Periodic Absorption I + mob bounty raised to `+5 CR` |
| **BKC** | Block Construction | Infrastructure | 64 Stone Bricks → `+80 CR` | Native 1.21.1 `BLOCK_INTERACTION_RANGE` **`+1.5`** blocks + build Haste I + `14%` block rebate | Reach **`+2.5`** blocks + **`25%`** block rebate + **`+8 CR`** subsidy every 32 blocks placed |
| **EEX** | End Express | Dimensional Freight | 8 Ender Pearls → `+120 CR` | Speed I + zero pearl fall damage + pearl/firework savings | Speed II + Jump II + **`35%`** pearl & Elytra firework conservation |
| **VAG** | Villager AgriFood | Farming & Food | 32 Wheat → `+85 CR` | `35%` slower hunger + **guaranteed 2× mature crops** | Passive hunger regen + **`40%`** twin baby animals |
| **RST** | Redstone Tech | Tech & Enchanting | 16 Redstone Blocks → `+110 CR` | Lower enchant cost + bonus XP | **`-40%`** enchant level cost + **`+65%`** bonus XP |
| **ETF** | MC-600 Index ETF | Broad Index | — (equal-weighted avg of 6 stocks) | Hero of the Village I + Luck I | **Server Golden Age**: Hero of the Village I + Luck I for all, plus `+1 CR` bonus on mining/fishing/mob kills |

---

### 4. Pricing Engine & Core Mathematical Formulas

- **Dual Clocks**: **2s** (`40 ticks`, `live_refresh_ticks`) gentle live micro-ticks; **15s** (`300 ticks`, `kline_candle_ticks`) closed OHLC candles; **24** historical bars pre-seeded on fresh worlds.
- **2s Micro-Tick**:
  $$\Delta r_{\text{micro}} = \operatorname{clamp}\!\Big(r_{\text{noise}}^{\mu} + 0.08\mu_{\text{regime}} + r_{\text{rot}}^{\mu} + 0.010\tanh(S_t/60),\ -0.012,\ +0.012\Big), \quad S_{t+1} = 0.96 S_t$$
  where $r_{\text{noise}}^{\mu} = \operatorname{clamp}(\mathcal{N}(0,1)\cdot 0.0022\sigma_{\text{regime}}, -0.007, +0.007)$ and $r_{\text{rot}}^{\mu} = +0.0014$ (Hot) $/ -0.0012$ (Cold).
- **15s Candle Settlement**:
  $$\Delta R = \operatorname{clamp}\!\Big(r_{\text{noise}} + 0.75\mu_{\text{regime}} + r_{\text{rot}} + 0.085\tanh(S/55) + 0.010\ln(100/\max(5,P)) + r_{\text{inst}},\ -L,\ +L\Big)$$
  - $r_{\text{noise}} = \operatorname{clamp}(\mathcal{N}(0,1)\cdot 0.015\sigma_{\text{regime}}, -0.045, +0.045)$; sector rotation every `10–16` candles (`+0.008` Hot / `-0.007` Cold); institutional rebalance: $-\min(0.028,(P-180)/1600)$ for $P>180$, $+\min(0.025,(40-P)/950)$ for $P<40$ (non-ST); limit $L = \pm 12\%$ (`±6%` for `*ST`); **55%** sentiment carryover; $P_{\text{ETF}} = \frac{1}{6}\sum P_i$.
- **5 Market Regimes (re-rolled every `10–18` candles)**: `SIDEWAYS` (25%, $\mu=0, \sigma=1.0$) · `SLOW_BULL` (25%, $+0.012, 1.15$) · `SLOW_BEAR` (20%, $-0.012, 1.15$) · `CRAZY_BULL` (15%, $+0.028, 1.45$) · `CRASH_PANIC` (15%, $-0.026, 1.50$).
- **Anti-Exploit Guards**: Silk Touch ignored; **512-block LRU cache** blocks place-break farming; **60s rolling diminishing returns** (`0–50`: 100%, `50–100`: 30%, `>100`: 0%); adaptive player caps `SOLO(±65, 2.5×)` / `SMALL(±45, 1.6×)` / `MULTI(±30, 1.1×)`; gentle **25%** SEC windfall tax only on single sales with `realizedPnl > 400 CR`, bought within `6` candles, and self-sentiment `≥ 25` (`≥ 80%` share).

---

### 5. What Gameplay Actions Move the Market? (Exact Probabilities & Sentiment)

When a roll hits, the ActionBar displays `[Market Link]` with estimated swing $\text{estPct} = 11\% \times \tanh(S_{\text{applied}} / 55)$:

| Tier | Chance | Exact Survival Actions | Target | Raw `ΔS` |
| :--- | :---: | :--- | :---: | :---: |
| **High-Freq** | **28%** | Coal/Copper/Lapis ore · Iron/Gold/Nether Gold ore · Redstone ore · Mature crops · Basic food · Building blocks · Breaking bricks/glass · Breaking redstone · Regular hostile mobs | `DSM` / `RST` / `VAG` / `BKC` / `IGS` | `-2.5` · `-5.5` · `-6.0` · `-3.5` · `+6.0` · `+2.5` · `-2.0` · `-6.0` · `-4.0` |
| **Trade** | **35%** | Any Villager trade | `VAG` / `BKC` | `+4.0` / `+3.0` |
| **Mid-Tier** | **50%** | Emerald ore (`DSM -8`) · Placing redstone (`RST +8`) · Crafting gear/armor/shield (`DSM +10/+22/+50` & `IGS 0.45×`) · Crafting redstone (`RST +12`) · Crafting stone/glass (`BKC +7`) · Anvil (`DSM +15`) · Smelting ingots (`DSM +2.5×qty`, cap `+35`) · Fishing (`VAG +12`) · Gourmet food (`VAG +14`) · Livestock slaughter (`VAG -6.5`) · Enderman/Shulker kill (`EEX -7.5`) | Respective Sector | Per action |
| **Rare** | **58%** | Diamond ore (`DSM -20`) · Ancient Debris (`DSM -40`) · Placing Shulker Box (`EEX +20`) · Enchanting (`RST +18/+38`) · Breeding (`VAG +16`) · Dimension travel (`EEX +30`) · Creeper blast (`IGS +25×env`, `BKC +12×env`) · TNT blast (`BKC +38×env`) | Respective Sector | Per action |
| **Milestone** | **78%** | Placing Beacon (`DSM +65`) · Sleeping night (`IGS -28`) · Player killed by mob (`IGS +45×env`) · Fall / Nether-End death (`EEX -35/-55×env`) · Ender Dragon kill (`EEX +130×env`, `IGS -75×env`) · Wither/Warden kill (`IGS -80×env`, `DSM +45×env`) | Respective Sector | Per action |
| **Contract** | **100%** | **Corporate Physical Supply Orders** (max 2/stock/day) | Target Stock | **`+45.0`** (guaranteed + `80–120 CR`) |

> **World Environment & FX Cross-Linkage**: Nightfall `VAG +15×env` · Full Moon `IGS +20×env` · New Moon `IGS -15×env` · Village Raid `IGS +45×env` · Thunderstorm `RST -10×env` · Low building (`<20` blocks/cycle) `BKC -8.0` · FX Diamond deposits apply `-2.0/gem` to `DSM`; Emerald deposits apply `+0.2/gem` to `VAG`.

---

### 6. Central Bank FX (AMM), Margin Liquidation, Ranks, Loans, Earnings & Breakers

- **FX AMM**: $\text{Spot}(I) = \operatorname{clamp}(R_{\text{base}} e^{-k I/\text{Scale}}, R_{\min}, R_{\max})$, midpoint-integrated per unit ($I+0.5$ deposit, $I-0.5$ withdraw); over daily soft cap applies $2k$ impact (when $I\ge 0$) + **5%** surcharge; settles every 15s via $I_{\text{next}} = 0.92 I + \Delta_{\text{safeHaven}} + \Delta_{\text{sector}} + \Delta_{\text{noise}}$.
  - `EMR/CR` (Emerald): base `10`, `[4, 22]`, $k=0.32$, `Scale=256`, fees `1.2%/1.5%`, soft cap `192` (config default `128`).
  - `DIA/CR` (Diamond): base `100`, `[50, 240]`, $k=0.28$, `Scale=64`, fees `1.0%/1.2%`, soft cap `48` (config default `32`).
  - `NET/CR` (Netherite): base `800`, `[450, 1650]`, $k=0.25$, `Scale=16`, fees `1.0%/1.5%`, soft cap `12` (config default `8`).
- **Taxes & 85% Online Liquidation**: Spot buy `0.3%` / sell `0.8% × Rank Multiplier` (FIFO); FX contract fee `0.2%`; $\text{Margin} = P_{\text{entry}} Q / \text{Leverage}$; online-only forced liquidation at $\text{PnL} \le -0.85 \cdot \text{Margin}$ (strict offline protection), rolling shortfalls into 1-day grace debt.
- **5-Tier Trader Ranks**: Lv.0 (`0`, `1k` loan, 3 orders, `2x`) → Lv.1 (`5k`, `3k`, 5 orders, 10% tax off, `3x`) → Lv.2 (`25k`, `10k`, 8 orders, 20% tax off, `5x`, MA5) → Lv.3 (`100k`, `30k`, 12 orders, 30% tax off, `5x`, MA10) → Lv.4 (`500k`, `100k`, unlimited, 50% tax off, `5x`, VIP login broadcast).
- **Loans, Earnings, Dividends, Breakers, ST & LED Comparator**: 7-day loan (`2%` daily / `5%` overdue; online seizure Cash → Stocks → Inventory, `stock_phone` exempt, Debt Collectors after 1 day overdue); weekly earnings gap $\operatorname{clamp}(0.08\frac{E_{\text{actual}}-E_{\text{expected}}}{\max(50,|E_{\text{expected}}|+50)}, -12\%, +12\%)$; weekly dividends `1.5%` stocks / `1.7%` ETF; breaker triggers on `≥3` stocks `≤-10%` or ETF `≤-7.5%` (`3`-cycle pause); `*ST` after 10 cycles `<10 CR` (`±6%`, clears `≥15 CR`), bankruptcy after 10 `*ST` cycles `<6 CR` (50% payout & reset to `100 CR`); LED comparator analog output $\operatorname{clamp}(\operatorname{round}(\frac{P-0.5P_{\text{base}}}{1.5P_{\text{base}}}\times 15),0,15)$.

---

### 7. Languages, Commands, Installation & Building

- **4 Native Languages**: `en_us` (English) · `zh_cn` (Simplified Chinese) · `zh_tw` (Traditional Chinese - Taiwan) · `zh_hk` (Traditional Chinese - Hong Kong / Authentic Cantonese — select **繁體中文 (香港特別行政區)** in Minecraft!).
- **Commands**: Player `/stock list | my | rank | fx | fxui | loanui | guide | buy/sell/short/cover | order | loan | deposit/withdraw | cert`; Admin `/stock admin step | setprice | sentiment | news | earnings | st | breaker | fx | debt | give | reset`.
- **Install & Build**: Requires **Minecraft `1.21.1`** + **NeoForge `21.1+`** (Java 21). Drop `mc_stock_market-1.6.1.jar` into `mods/`, or compile & run all 21 unit tests (including the 10,000-cycle headless simulation and 4-language parser audit) via:
  ```bash
  ./gradlew clean test build
  ```

---

## License

This project is licensed under the **MIT License**.
