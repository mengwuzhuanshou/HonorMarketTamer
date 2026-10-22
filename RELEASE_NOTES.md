# HonorMarketTamer Release notes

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
