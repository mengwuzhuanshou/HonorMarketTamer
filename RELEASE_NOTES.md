# HonorMarketTamer Release notes

## v1.4.14
versionCode 45

⚠ AI-generated module / 本模块由 AI 生成，代码未经人工长期审计，请自行评估风险。

### 更新内容 / What's new

- 市场 16.1.13.301 适配：对 v1.4.13 全部锚点按新版 APK 逐项复核，18 处漂移重新挂载，
  旧锚点保留兼容老版本市场。
  Adapted to market 16.1.13.301: every v1.4.13 anchor re-checked against the new APK;
  18 drifted anchors re-attached, legacy anchors kept for older market versions.
- 主要漂移（旧锚点 → 新锚点）：
  * 「我的」页适配器：`mine.adapter.MarketManageTopAdapter` → 混淆单字母类
    `mine.adapter.a`（jadx `compiled from: MarketManageTopAdapter.kt`；viewType 与
    资源 id 均未变）。
  * 底栏交付回调：`MainFrameFragmentTemp$a` → `$d`（老 `$a` 本版已是 0 方法空壳）；
    候选改为按「声明了 6 参 d()」语义挑选，避免撞上空壳类而静默挂空。
  * FrameInfoBO：`dy4` → `a66`（读 `e()`、写 `m(List<PageInfoBto>)`）。
  * 我的推荐流：请求核心 `MarketManageViewModel#I(4)` → `#K(4)`；响应汇聚
    `MarketManageFragment#q2(4)` → 新增真名 `setRecommendResponseData(4)` /
    `setRecommendResponseDataInternal(4)`。16.1.13 新增 AB 门控预加载
    `MineRecommendPreloadManager` 会绕过 `K` 直接灌 LiveData，sink 钩子成为必挂。
  * 搜索发现页：请求源头 `SearchActivationViewModel#p(6)` → `#q(6)`；列表落点
    `SearchActivationFragment#A1(4)` → `setActiveData(4)`（方法体首条 `if-eqz` 判空，
    null 安全）；`AssSearchActivationAdapter#I1(2)` → `#N1(2)`。
  * 搜索结果广告：`AssSearchResultAdapter` 的 `G1/O0/w1/G0` 全消失 → 首屏 `L1(2)`、
    加载更多 `T0(2)`；父类 `CommAssAdapter` 的 `I0` 消失、`N0(1)` 未变、新增 `S0(1)`
    （合并路径，`T0` 内部走它；已核实子类未覆写 N0/S0，挂父类有效）。
  * 更新页「发现更多」卡：内嵌 `DiscoverMoreAdapter` → 顶层默认包类 `fo4`
    （`.source "DiscoverMoreAdapter.kt"`）。
  * 运营弹窗：`OperationDialog` 整体反混淆，`q0/k0/j0/i0` 全消失 → 真名 `show(3)`。
  * 桌面卡片弹窗：`BaseUikitDialogFragment` 反混淆，`e0` 消失、`l0` →
    `showByCommitNowAllowingStateLoss(2)`；`show` 拆成三个重载（1/2/2 参）逐级委托，
    2 参过滤仍能全覆盖。
  * 个性化广告弹窗：`MainFrameFragmentTemp#V2(3)` → `tryShowPersonalizedAdsDialog(3)`，
    仍返回 `kotlin.Pair`，调用点不变。
  * 更新提醒：`g4b#i(2)` → `rbd#i(2)`（`.source "UpdateNotifyHandler.kt"`；本版 `g4b`
    已是无关接口 `RequestMetricsListener`）。
  * 消息中心红点：`MsgGroupViewModel` 整类混淆成 `msgcenterview.c`，`k(I)` → `l(I)`；
    本版同名 `k(String)` 语义不同（老版是 `j(String)`），不挂。
- 取证口径修正 + 消息中心未读抑制启用：`v56` 从来就不是 NormalMsgRepository（老版是
  ImmersionProxy、本版是 FragmentTrackNodeProperty），真身是 `defpackage.lp9`
  （`.source "NormalMsgRepository.kt"`，`e(ArrayList)`/`g(int)` 静态）。该两条钩子历史上
  从未生效，属错锚而非本版漂移。2026-12-13 用户表态启用：`lp9#e(1)`/`lp9#g(1)` 挂上
  带日志回调（命中打 `msg-center unread suppressed (lp9#<方法>)`），便于真机取证。
  Evidence correction + msg-center unread suppression enabled: `v56` was never
  NormalMsgRepository (ImmersionProxy in the old build, FragmentTrackNodeProperty in this
  one); the real one is `defpackage.lp9`. Those hooks never fired in any version — a wrong
  anchor, not drift. On 2026-12-13 the user chose to enable them: `lp9#e(1)`/`lp9#g(1)` now
  carry a logging callback so device verification can see a hit literal.
- 注意 `block_msg_center` 一键双效：除 lp9 未读抑制外，还按 `TamerConfig.BLOCKED_ACTIVITIES`
  页面级拦截 `MsgCenterActivityV2`/`MsgInteractionActivity`/`EuMsgListActivity` 三个消息
  Activity（既有语义，非本版新增）。设置页当前没有该键的开关，只能直接改模块 SP 启用。
  Note the `block_msg_center` switch is two-edged: besides the lp9 unread suppression it also
  page-blocks the three message-center activities via `TamerConfig.BLOCKED_ACTIVITIES`
  (pre-existing semantics, not new in this version). The settings UI has no switch for this
  key yet; enabling it means editing the module SharedPreferences directly.
- 与 v1.4.13 同签名密钥，可直接覆盖安装。
  Same signing key as v1.4.13; installs over it directly.

### 本版取证范围 / What this version is verified for

- 真机（LDY-AN00，市场 16.1.13.301，2026-12-13 16:08–16:33）：
  * 冷启命中：`tab anchor = MainFrameFragmentTemp$d` + `menu dropped` ×3 +
    `tab dropped via R` ×9，底栏仅「首页」「我的」（截图确认）；
    `block personalized-ads popup (tryShowPersonalizedAdsDialog decision)`。
  * 「我的」页：`mine-feed req-core killed #1`（新锚 `K`）、
    `mine-feed resp-sink resp->empty #1/#2`（新锚 `setRecommendResponseData`，
    覆盖预加载旁路）、`mine-hide clean_up_view/safety_check_view/...` ×9
    （新适配器类 `mine.adapter.a`）、`mine-sweep done hidden=2`；截图仅余「应用更新」卡。
  * 搜索：`search-req killed at source #1`（新锚 `q`）、
    `feed-block search list->null #1`（新锚 `setActiveData`）、
    `search-ad booth removed x1`（新锚 `L1`/父类 `N0/S0`）、`search list scan size=16/17`；
    截图结果页首位为普通应用行「微信」，无广告大卡、无装机必备。
  * 挂载核对：`SearchAdBlocker armed: adapter L1=1 T0=1 G1=0 O0=0 w1=0 G0=0 |
    comm N0=1 S0=1 I0=0 A0=0`；`widget/pers-ad dialog armed on BaseUikitDialogFragment
    show=3 e0=0 l0=0 commitNow=1`；`hooked mine.adapter.a bind hooks #2`；
    `armed on fo4 getItemCount #1`；`hookedAll(i, argc=2) on rbd`。
  * 消息中心未读抑制（本版启用并坐实，2026-12-13 16:36 增量日志）：
    `hookedAll(e, argc=1) on lp9` + `hookedAll(g, argc=1) on lp9`（两条均挂上）、
    `msg-center unread suppressed (lp9#e)`（命中字面量，抑制生效）；`lp9#g` 本窗口无
    对应事件（标记已读/清空路径）未触发，属正常；同窗口 `block activity:
    com.hihonor.appmarket.msgcenterview.MsgCenterActivityV2` 即该键的页面级拦截语义。
    设备 SP 启用方式：直写 apexdata 模块 SP（加 `block_msg_center=true` 并递增
    `conf_gen`），回滚副本在交接目录 `tmp/tamer_config.dev.xml`。
  * 未触发项与 v1.4.13 同因：运营弹窗/桌面卡片/顶部横幅/更新提醒需服务端下发；
    通知总闸键在设备 SP 中未启用（默认关），故无日志、非钩子失效。
  Verified on a real device (LDY-AN00, market 16.1.13.301): tab stripping, personalized-ads
  suppression, mine feed + mine cards + sweep, search feed + search ad booth, and (newly
  enabled) msg-center unread suppression all hit with log literals and match screenshots; the
  remaining armed-but-unfired hooks are blocked on server-side delivery exactly as in v1.4.13.

## v1.4.13
versionCode 44

⚠ AI-generated module / 本模块由 AI 生成，代码未经人工长期审计，请自行评估风险。

### 更新内容 / What's new

- 「发现」页签（16.1.12.303 由「抢鲜」更名）纳入既有「屏蔽发现 Tab」开关：
  按 pageType=16 或名称「发现」匹配，底栏可只剩「首页」「我的」。
  The "Discover" tab (renamed from Early-Access in 16.1.12.303) now matches the
  existing hide-tab switch by pageType=16 or name, leaving Home + Mine only.
- 「我的」页适配 16.1.12.303 的 AppManage V2 合体卡（viewType 2009/2010）：
  清理加速、安全检测按资源 id 隐藏；新增「安装」「卸载」两个独立开关。
  Mine-page support for the V2 app-manage card (2009/2010): cleaner & security scan
  hide by resource id; new independent switches for the Install and Uninstall cards.
- 「卸载」卡隐藏后第二行锚点塌缩，自动补 120dp 行距，布局不重叠。
  When the Uninstall card is hidden, the second row gets a 120dp top-margin
  compensation so it does not overlap the first row.
- 与 v1.4.12 同签名密钥，可直接覆盖安装。
  Same signing key as v1.4.12; installs over it directly.

### 本版取证范围 / What this version is verified for

- 真机（LDY-AN00，市场 16.1.12.303，2026-12-03 00:49–00:54）：
  * 底栏仅「首页」「我的」；日志 `menu dropped` + `tab dropped via R: name=发现,type=16`。
  * 四卡隐藏：`mine-hide clean_up_view/safety_check_view/install/uninstall`，
    更新卡保留并撑满整行；开关全关后四卡恢复（两行布局正常）；仅隐藏卸载卡时
    第二行 42px 行距无重叠。
  * 四开关双向驱动（设置页拨开关→SP 代次前进→冷启）均按预期生效。
  Verified on a real device (LDY-AN00, market 16.1.12.303): Discover tab dropped with
  hit logs; all four mine cards hide via their switches and come back when off;
  partial-hide layout (Uninstall only) keeps proper spacing; both directions driven
  through the settings UI.

## v1.4.12
versionCode 43

⚠ AI-generated module / 本模块由 AI 生成，代码未经人工长期审计，请自行评估风险。

### 更新内容 / What's new

- 市场 16.1.12.303 适配：对上一版全部锚点按新版 APK 逐项复核，漂移的重新挂载，
  旧锚点保留兼容老版本市场。
  Adapted to market 16.1.12.303: every anchor re-checked against the new APK; drifted
  ones re-attached, legacy anchors kept for older versions.
- 主要漂移（类/方法 → 新锚点）：
  * 「我的」推荐流：请求核心 `MarketManageViewModel#n` → `#I`（4 参）；响应汇聚
    `MarketManageFragment#Z1` → `#q2`（4 参真 sink）。
  * 搜索发现页推荐流：请求源头 `SearchActivationViewModel#o` → `#p`（6 参）；
    列表入口 `AssSearchActivationAdapter#y1` → `#I1`。
  * 首页搜索框滚动热词：数据入口 → 静态合成 `CommonMainTitleView#y`（5 参），
    轮换出口回到 `#D()`（0 参）。
  * 运营弹窗：show 入口再漂移 → `OperationDialog#q0`（3 参）。
  * 桌面卡片弹窗：`BaseUikitDialogFragment` 的提交路径新增 `l0`（2 参）。
  * 个性化广告弹窗：旧的 `PersonalizedAdsDialogFragment` 整类删除，改为钩
    `MainFrameFragmentTemp#V2` 决策并返回 `(false,false)`，UMP 同意弹窗不再弹。
  * 推送：更新提醒 `UpdateNotifyHandler` 被内联为 `g4b#i`（2 参）；顶部横幅新增
    `TopNotifyManager#N` 入口。
  * 详情页推荐：桥接协程迁到 `RecommendDataController$requestMiddle$1$1`。
  * 快游戏详情页 Activity 包路径迁移（`module.main.minigame` → `main.minigame`）。
  * 配置中继：Splash/MainActivity 不再覆写 `onNewIntent`，warm 重投递改挂
    `Activity#onNewIntent` 基类兜底（按实例类名过滤）。
- 与 v1.4.11 同签名密钥，可直接覆盖安装。

### 本版取证范围 / What this version is verified for

- 已在荣耀 MagicOS 真机（LDY-AN00，市场 16.1.12.303）覆盖安装并冷启：全部新锚点
  `armed` 日志确认；启动即触发的功能点有实际命中记录——更新页「发现更多」卡片、
  工具页运营入口、更新流桥接 `resp->null`、电池广播唤醒抑制、模块 SP 实时覆盖
  （`moduleSp live override gen=… keys=12`）。
  Installed over v1.4.11 on a real Honor device (market 16.1.12.303): all new anchors
  report armed; auto-triggered blocks (update-page card, tool-page entry, update-feed
  bridge, battery-receiver wake suppression, live SP override) have live hit logs.
- 操作级命中（真机逐项驱动 UI，2026-12-02 23:21–23:29）：
  * 首页搜索框滚动热词：**双向坐实**——开：`rollword blocked data(y) scene=…replica2/#1`、
    搜索框空白；关（设置页拨开关→SP 代次前进→冷启）：热词「千问🔥」恢复显示；
    再开：命中 #1 且恢复空白。
  * 我的页推荐流：`mine-feed req-core killed #1` + `resp-sink resp->empty #1`，页面无推荐流。
  * 搜索发现页：`search-req killed at source #1` + `search-adapter list->null #1`，页面无推荐。
  * 搜索结果广告展位：`search-ad booth removed x1`（`search list scan size=26/27` 构成核对），
    首位广告大卡消失、首条为普通应用。
  * 详情页推荐：`detail-recommend middle-bridge(new) killed #1` + `request killed #2`，
    「推荐」页签为「获取数据失败」空态（页签本身保留，属已知行为）。
  * 个性化广告弹窗：`block personalized-ads popup (V2 decision)`（每次冷启均命中），
    UMP 同意弹窗不再出现。
  * 设置页写链路：拨动开关→`conf_gen` 两次前进（1792774602303→1796221572494→1796221659443）、
    SP 文件权限保持 `644`；市场在前台恢复即 `moduleSp live override gen=<新代次> keys=12`，
    冷启读新代次生效。
  Everything above was driven and captured on the real device (23:21–23:29). Rolling
  hot-words verified both ways (blocked → empty box; switch off → "千问🔥" shown again;
  switch on → blocked). Mine/search/detail feeds, search-result ad booth, the UMP ad
  dialog and the settings write→live-override chain all have hit logs plus screenshots.
- 开屏广告：视图工厂 `splash.utils.a#h` 在同一市场版本上已有命中记录（该钩子本版未改动）；
  本次补测期间 Splash 页均 <0.6s 直进主页、服务端未下发开屏素材，数据侧锚点无命中。
  Splash: the view-factory hook `splash.utils.a#h` already has a live hit on this market
  version (unchanged in this release); during the re-test no splash material was served
  (Splash forwarded to MainActivity in under 0.6 s), so the data-path anchors stayed idle.
- 未触发、未取证：运营活动弹窗（服务端未推）、桌面卡片弹窗（设备「无应用待更新」，
  需降级装一个旧版应用制造更新项，改动设备应用前需用户同意）、搜索「装机必备」
  横滑（本次返回的列表不含该条目）。
  Not triggered: promo dialog (server push absent), widget dialog (no updatable apps;
  creating one means downgrading a device app — requires user consent), and the
  must-install strip (absent from the served result list).

---

## v1.4.11
versionCode 42 · 合并发布：含从未单独发布的 v1.4.10

⚠ AI-generated module / 本模块由 AI 生成，代码未经人工长期审计，请自行评估风险。

### 更新内容 / What's new

- ⚠ 本版改用新签名证书（旧密钥随本地数据事故丢失、不可恢复）：从 v1.4.9 及更早版本
  **必须先卸载旧模块再安装**，原地升级会被系统拒绝；卸载会连勾选状态一起丢，装好重勾一次。
  Signed with a new certificate (the old key is unrecoverably gone): uninstall the module
  before installing this build — an in-place update will be rejected, and your switches.
- 市场 16.1.10.301 适配，修开屏广告/搜索栏滚动热词/「把应用更新卡片加到桌面」弹窗回归。
  开屏的直接原因是参数表漂移：数据入口多了一个协程续传参数（3 参 → 5 参）、缓存类整体改名，
  按参数个数过滤的旧钩子在新版永不命中；已重挂新签名，旧钩子保留兼容老版本市场。
  Adapted to market 16.1.10.301 (splash ads, rolling hot words, the new "add update widget
  to desktop" dialog). The splash regression was parameter drift, not renaming: the data
  entry gained a coroutine parameter (3 → 5) and the cached-splash class was renamed, so the
  argc-filtered hooks silently stopped matching. New anchors added, old ones kept.
- 挂钩落空不再静默：方法在本版不存在时日志直接打 `MISSING 类#名`，升级后能一眼看出哪个
  锚点掉了（此前的表现为"钩子已装配"但广告照旧）。
  A hook that matches nothing now logs `MISSING class#method` instead of failing silently —
  previously a drifted anchor still reported "armed" while the ad kept showing.

### 本版取证范围 / What this version is verified for

- 搜索框滚动热词：开/关双向真机坐实。
- 开屏广告、小组件弹窗：钩子装配已确认，**实际命中未取证**——验证期间服务端未下发开屏素材、
  设备也没有可更新应用（弹窗缺触发条件）。若仍出现这两项，请带 LSPosed 日志（过滤
  `HonorMarketTamer`）反馈。
  Rolling hot-words verified both ways on device. Splash and the widget dialog are confirmed
  armed only — their live hits could not be captured (no splash material was served and no
  app was updatable). If either still shows, please report with your LSPosed log.

---

## v1.4.9
versionCode 40 · 合并发布：含从未单独发布的 v1.4.8（指纹解锁震动）

⚠ AI-generated module / 本模块由 AI 生成，代码未经人工长期审计，请自行评估风险。

### 更新内容 / What's new

- 新增「指纹解锁成功震动」：挂在 SystemUI 的 `KeyguardUpdateMonitor` 成功回调上，
  20 ms 短震，设置页可关；需勾选「系统用户界面」作用域，不需要系统框架。
  New: haptic feedback on successful fingerprint unlock, hooked inside SystemUI
  (20 ms one-shot, toggle in settings). Needs the System UI scope only.
- 修复推荐作用域从未显示：`xposedscope` 元数据此前用逗号拼接，而 LSPosed 按 `;`
  切分，整串被当成一个不存在的包名，模块详情页一条「推荐应用」都没有。
  Fixed the recommended-scope list never appearing: the `xposedscope` meta-data was
  comma-joined while LSPosed splits on `;`, so the whole string parsed as one
  non-existent package name.
- 市场 16.1.8.305 适配沿用 v1.4.6/1.4.7，本次未改动钩子逻辑。
  Market 16.1.8.305 adaptation carried over from v1.4.6/1.4.7; no hook changes here.

---

## v1.4.7
versionCode 38

⚠ AI-generated module / 本模块由 AI 生成，代码未经人工长期审计，请自行评估风险。

### 更新内容 / What's new

- 修复「运动健康传感器闸门」在部分设备上反复刷错误日志的问题：亮/灭屏接收器
  注册桩签名写错导致每次注册都抛异常、每 5 秒重试刷屏；现已修正，接收器一次
  注册成功，闸门按预期在熄屏停采、亮屏恢复。
  Fixed the health-sensor gate repeatedly logging errors on some devices: a wrong
  compile-time stub signature made the screen on/off receiver registration throw on
  every attempt and retry-spam the log every 5s. The receiver now registers in one
  shot and the gate stops/resumes sensor sampling as intended.
- 配置读取链路加固：对 LSPosed 即将弃用/移除的 XSharedPreferences 通道做兜底，
  框架升级移除该通道后自动降级到 conf 文件链路、不再影响开关生效。
  Hardened the config read path against the LSPosed XSharedPreferences channel that
  is being deprecated/removed: after a framework upgrade drops it, the module falls
  back to the conf-file channel automatically instead of breaking.
- 与 v1.3.3+ 同签名密钥，可直接覆盖安装，无需卸载。
  Same signing key as v1.3.3+ — install over the old one directly.
