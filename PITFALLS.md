# 踩坑记录 / Pitfalls & Lessons

> 构建 HonorMarketTamer 与逆向荣耀市场过程中真实踩过的坑，每条先给判据再给做法。
> 通用工具链坑（GBK 解码、BOM、jadx 用法等）只保留本项目相关的一句结论；节号保持
> 稳定，源码注释有引用（#16/#17）。
> Pitfalls actually hit while building HonorMarketTamer. Section numbers are stable
> because source comments reference them.

## 1. MagicOS 清单解析怪癖：属性顺序 / MagicOS manifest quirk: attribute order

`AndroidManifest.xml` 的 `<manifest>` 属性若按常规顺序（package 在前）书写，
MagicOS 的解析器会把 **versionCode 解析成 0**，LSPosed 会因此跳过模块。
必须让 versionCode/versionName 排在 package 之前（aapt 风格），构建脚本里永远
保持 `order_std=True`。

## 2. resources.arsc 必须是首条目且 STORED 对齐 / arsc must be the first zip entry

targetSdk≥30 硬性要求：resources.arsc 必须不压缩（STORED）且数据偏移 4 字节对齐。
做法：arsc 作为 zip 第一个条目写入，文件名恰 14 字节 → 数据偏移 = 30+14 = 44，
天然对齐。

## 3. 手写 ResTable_type：size 少算 4 字节 / Hand-built ResTable_type: size off-by-4

chunk 总长公式 = `entriesStart + Σ(entry 字节数)`。entriesStart 已经包含了条目
偏移表，不能把偏移表再加一次——否则声明 size 比物理字节多 4。**单 type 时溢出
落在包尾侥幸能装；一旦有第二个 type，下一个 chunk 解析即错位**，表现为安装时
`INSTALL_PARSE_FAILED_NOT_APK: Failed to load asset path`。

## 4. typeSpec 的 id 字段硬编码 / Hardcoded id in typeSpec

第二个 `_type_spec(2, ...)` 打包时把 id 写死为 1 → 表里出现两个 "typeId=1" 的
spec，type2 无主，AssetManager 整表拒绝加载。chunk 链校验器看不出来（结构自洽），
要对照字段值才现形。教训：参数化函数里的每个字段都要真的用参数。

## 7. 配置副本的优先级 / Config copy precedence

LSPosed 把模块数据重定向到 apexdata 目录且默认 660 权限，目标进程读不到。
设置页曾同时写 ① files 目录 ② apexdata prefs 同级 ③ root 写
/data/local/tmp，Hook 按 ①→②→③ 读。**③ 只在拿到过 root 时写入且之后不再
刷新，必须排末位**：排最前会让「撤 root 后继续拨开关」的设备永远读到陈旧配置。
v1.4.6 起无 root 主链路改为宿主直读模块 SP（#16），上述副本与 Provider /
组件启动通道降为兜底；各通道带 `conf_gen` 代次，读取方只认最新。

## 8. “请求源头拦截”模式 / Kill-the-request-at-source pattern

与其 hook UI 隐藏加载态，不如在请求发起处直接 `setResult(合成失败响应)`：
下游 null-safe 分支自己走完收尾逻辑，UI 干净落地，无残留请求、无等待。
合成响应要模仿应用自身的失败形态（如 BaseResp.errorCode=-1）。

## 9. 市场包没有位图图标 / The market APK ships no bitmap icons

基础包 res/ 只有 color 与混淆名矢量 XML，assets 全是素材图——启动图标无处可抽。
最终从桌面截屏按 uiautomator bounds 裁剪得到「用户看到的原图标」；给模块加图标
需要手搓 drawable 资源条目（见 #3、#4）。

## 10. 日志限频 / Log rate limiting

RecyclerView 高频重绑会让每次 GONE 都打一行日志（实测 645 行/6h）。
统一采样模式：`n <= N || n % M == 0`，计数器用 AtomicInteger。

## 12. 排查工具链 / Debugging toolkit

手搓二进制资源出错时，别盲试：`tools/_validate_arsc.py` 逐 chunk 对账
size/offset/end，`tools/_cmp_arsc.py` 拿真机大厂 APK 的 arsc 当标准答案对比
关键字段。二分变体 + 本地校验比反复 install 快得多。

## 14. 混淆版本漂移：按名钩子静默失效 / Silent hook misses after obfuscated-symbol drift

市场自升级会把混淆符号整体改名（真实请求核心、响应汇聚方法都换过名），按固定名
`hookAllMethods` 注册“成功”但永不触发——不报错、无日志，功能静默复活。铁律：
每个钩子装载后打 `armed` 日志，功能页实测命中计数（`killed #N` / `removed #N`）；
适配新版本先反编译新 APK 复核每个锚点，旧锚点保留作老版本存档。

漂移有两种，第二种更隐蔽：**方法名没变，参数表变了**。`HookUtil.tryHookFlex` 按
`argc` 过滤实参，名字挂得上（照样打 `armed`）但每次调用都被 argc 判掉 → 依旧静默失效。
16.1.10.301 的开屏回归就是这个：`v3.a#d` 从 3 参长成
`d(String,String,lj1,SplashLaunchGlobalConfig,ContinuationImpl)` 5 参，`CachedSplashScreenService`
整体改名成 `main.splash.cached.a` 且两个取数方法都补了 `ContinuationImpl`（1 参/0 参 → 2 参）。
所以复核锚点时必须逐个方法**读新 APK 的反编译签名行**核对参数个数，光看方法名在不在等于没看；
`armed` 日志旁边要跟着 `MISSING`（类里连同名方法都没有）才算自证完整。
另一个坑：协程实参的类名不含 `Continuation`（是 `Xxx$method$1` 这种协程自身），
所以不能靠类名过滤区分重载，只能按 argc + 类语义拦。

## 16. apexdata SP 直读：无拉起、无 root 的配置主链路 / apexdata SP direct-read

OEM 会封跨应用 Provider / URI 授权 / FUSE；通用的「跨应用组件启动」通路在本机
（Honor MagicOS / Android 16）还会被 **smart-launch / cached-splash 间歇击穿**——
设置页（异 uid）拉起市场时，OEM 直接喂缓存开屏快照、**跳过 Splash 的 onCreate**，
启动 extras 无人接收（shell 的 `am start` 走 uid 2000 不受影响，模块 app 拉起却
中招）。v1.4.6 改为**宿主直读模块自己的权威 SP**：LSPosed v2 把模块 SP 重定向到
apexdata（**路径重定向、非 bind mount**），叶子文件 660、目录链 711；设置页把
叶子 `chmod 644` 后，市场（异 uid）冷启动与 onResume 都能直读「此刻」最新配置，
不依赖被正确拉起、不依赖 root。

**写入侧（设置页 / 模块进程）**：
- 解析 SP 真实物理路径：① interface `getFilePath()`（stock / 较新 framework 有；
  OEM 无 → `NoSuchMethodError`，被吞）；② **反射 `SharedPreferencesImpl` 私有
  字段 `mFile`**；③ 常规 `dataDir/shared_prefs/<name>.xml` 兜底。
- 拨开关 = **同步 `commit()`（非异步 `apply()`）**，布尔值 + `conf_gen` 并入同一次
  commit，落盘先于随后 `chmod 644`。根因：`apply()` 异步刷盘会在 chmod 之后把
  文件权限重置回 660，异 uid 读不到。
- 投递环节**只读 gen、不再写 SP**（`confGen(sp)`），避免 chmod 后又一次异步 SP 写
  重置权限；`onCreate` 也 chmod 一次（覆盖新装机 SP 仍为默认 660 的场景）。

**读取侧（市场进程）**：
- 冷启动：`new XSharedPreferences(MODULE_PKG, PREFS_NAME).getFile()` → LSPosed 实时
  解析出 apexdata 重定向后真实路径 → `canRead` 则 `FileInputStream` 直读 → 解析 SP
  XML（布尔键 + conf_gen）→ 作为 `loadForHook` **最高优先级**源（#7 的副本降为兜底）。
- 热（warm）：钩 `android.app.Activity.onResume`（任何 Activity 进前台都触发），
  节流 10s 重读 SP、比 `conf_gen`，新则 `applyOverride` 热替换内存配置——开关即时
  生效、无需重启市场。

**坑**：
- `getFilePath()` 不在 OEM 的 `SharedPreferences` 接口上（`NoSuchMethodError`）→
  反射 `mFile`。build-stub 给接口声明 `getFilePath()` 只为**编译**通过；运行时 OEM
  上会抛，必须 try/catch 吞掉再走反射。
- apexdata 可能有**多个 uuid 目录**（一个陈旧属主 + 一个当前属主）——路径必须经 XSP
  **实时解析**，勿硬编码 uuid。
- SP 只存**用户拨过的键**（+ conf_gen），其余键保持默认。直读（拨过的键 + 默认值表
  补齐）= 用户真实意图，**不要假设 SP 含全部键**。
- 布尔仍须严格 `true/false`；`conf_gen` 是 `<long>`，无该键的老 SP gen 取 0
  （不会误覆盖已有配置）。
- 组件启动通道与 Provider 通道**保留为 stock / 冗余兜底**：SP 不可读时回退。
- **读取侧对 XSP 的依赖仅限路径解析**（`getFile()`），值不经 XSP。但 `getFile()`
  同属 XSP，LSPosed v2.2.0 标记废弃、v2.3.0 移除；apexdata 顶层 711、宿主异 uid
  枚举不了 uuid，无 XSP 则无法定位路径，故本主链路**仅在 LSPosed < 2.3.0 生效**。
  读取侧统一走 `safeXsp()`（吞 CNFE 返回 null），XSP 缺席时降级到 host-conf /
  conf 文件链路，不崩钩子。
- **build-stub 方法签名必须与真实框架逐字一致（含返回类型）**：v1.4.7 前本模块
  独立桩把 `Context.registerReceiver` 写成返回 `void`，真实框架返回 `Intent`，
  导致健康闸门注册亮/灭屏接收器时 `NoSuchMethodError`、每 5s 重试刷屏。

## 17. `xposedscope` 分隔符只能是分号 / `xposedscope` meta-data must be `;`-joined

LSPosed `ModuleUtil#getScopeList` 只有两支：`getInt("xposedscope") != 0` 才去读
`@array` 资源，否则 `getString("xposedscope").split(";")`。本模块的手写极简 arsc
里没有 array 类型资源，所以必然走字符串分支。此前用逗号拼接包名，整串被当成
**一个不存在的包名** → 模块详情页「推荐应用」一条都不显示；而钩子按
`lpp.packageName` 自己匹配，功能完全正常，因此极易误判成「用户没勾对作用域」。
正确写法：`com.hihonor.appmarket;com.hihonor.health;com.android.systemui`。

## 18. 构建杂项 / Build misc

- 老版 dalvik-dx 编译 lambda 会产出 VerifyError：全部用匿名内部类，自定义类用
  全限定名引用，避免 defpackage 冲突。
- `javac --release 8` 对源文件头部的 UTF-8 BOM 零容忍，报「非法字符」且指向整行；
  按字节探测并剥离 BOM。中文 Windows 下还需固定 `-encoding UTF-8`（或
  `JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8`），否则 javac 按 GBK 读源码直接失败。
  脚本默认 JDK21（JDK18+ 本身默认 UTF-8）容易掩盖这条；本机只有 JDK17，
  所以两处 `javac` 已把 `-encoding UTF-8` 写死在 build 脚本里，别再依赖隐式默认。
- apksig 的 v1 签名 .SF/.RSA 基名取自 SignerConfig 名称（截断到 8 字符），跟随
  keystore alias 生成即可，别硬编码。
- jadx fat jar 用 `java -jar` 启动的是 GUI（其 Main-Class）；无头环境用
  `java -cp jadx-*.jar jadx.cli.JadxCLI`，定点反编译加 `--single-class`。
