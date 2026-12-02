package com.tamer.honormarket.hooks;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodHook.MethodHookParam;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * 首页（及各主页面顶部）搜索框滚动热词横幅屏蔽。
 *
 * 锚点：com.hihonor.appmarket.widgets.CommonMainTitleView（全名类，首页
 * fragment_main_menu 的 search_bar_view 就是它）。
 *  - static D(view, hotWords, assId, traceId, strategyId) 是热词数据的唯一入口，
 *    before-hook 把列表换成空 List → startHotWordsRolling 记 "data empty" 后不再轮播；
 *  - I() changeWord 是轮换出口，直接吞掉做双保险（防其它路径塞数据），顺带停掉埋点上报。
 * 16.1.10.301 漂移：D 原名 A（5 参），I 原名 F（0 参）；旧名保留作老版本兼容。
 * 16.1.12.303 漂移（jadx 实证）：数据入口变为静态合成 y(view,List,String,String,String)
 * （原名 A/D）；轮换出口变回 D()（0 参），同版本 I 变 1 参(Context)。旧名全部保留兜底。
 * 搜索框本身的点击进搜索页不受影响（搜索应用永远可用）。
 */
public final class RollWordBlocker {
    private static final String TAG = "[HonorMarketTamer] ";
    private static final String CLS =
            "com.hihonor.appmarket.widgets.CommonMainTitleView";
    private static final AtomicInteger sFBlocked = new AtomicInteger();
    private static final AtomicInteger sABlocked = new AtomicInteger();

    private RollWordBlocker() { }

    public static void hook(final ClassLoader cl,
            com.tamer.honormarket.TamerConfig cfg) {
        if (!cfg.get(com.tamer.honormarket.TamerConfig.KEY_HOME_ROLLWORD, false)) {
            return;
        }
        try {
            final Class<?> clazz = XposedHelpers.findClass(CLS, cl);
            // 16.1.10.301：数据入口 A(5) → D(5)
            XposedBridge.hookAllMethods(clazz, "D", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        if (param.args.length == 5 && clazz.isInstance(param.args[0])
                                && param.args[1] instanceof java.util.List) {
                            param.args[1] = new ArrayList<Object>();
                            int n = sABlocked.incrementAndGet();
                            if (n <= 8 || n % 100 == 0) {
                                XposedBridge.log(TAG + "rollword blocked data(D) scene="
                                        + param.args[4] + " #" + n);
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "rollword D err: " + t);
                    }
                }
            });
            // 16.1.10.301：changeWord F() → I()
            XposedBridge.hookAllMethods(clazz, "I", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        if (param.args.length == 0) {
                            param.setResult(null);
                            int n = sFBlocked.incrementAndGet();
                            if (n <= 8) {
                                XposedBridge.log(TAG + "rollword blocked changeWord(I) #"
                                        + n);
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "rollword I err: " + t);
                    }
                }
            });
            // 老版本（≤16.1.8.305）锚点，新版本自动落空
            XposedBridge.hookAllMethods(clazz, "A", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        if (param.args.length == 5 && clazz.isInstance(param.args[0])) {
                            param.args[1] = new ArrayList<Object>();
                            int n = sABlocked.incrementAndGet();
                            if (n <= 8 || n % 100 == 0) {
                                XposedBridge.log(TAG + "rollword blocked data scene="
                                        + param.args[4] + " #" + n);
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "rollword A err: " + t);
                    }
                }
            });
            XposedBridge.hookAllMethods(clazz, "F", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        if (param.args.length == 0) {
                            param.setResult(null);
                            int n = sFBlocked.incrementAndGet();
                            if (n <= 8) {
                                XposedBridge.log(TAG + "rollword blocked changeWord #"
                                        + n);
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "rollword F err: " + t);
                    }
                }
            });
            // ==== 16.1.12.303 适配 ====
            // 数据入口：静态合成 y(view, List, assId, traceId, strategyId)（jadx:
            // CommonMainTitleView.y 即 startHotWordsRolling）。与老 A/D 同形：
            // args[0] 是 view 实例、args[1] 是热词列表 → 换空 ArrayList，
            // 方法体开头判空后打印 "startHotWordsRolling: data empty" 直接返回。
            XposedBridge.hookAllMethods(clazz, "y", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        if (param.args.length == 5 && clazz.isInstance(param.args[0])
                                && param.args[1] instanceof java.util.List) {
                            param.args[1] = new ArrayList<Object>();
                            int n = sABlocked.incrementAndGet();
                            if (n <= 8 || n % 100 == 0) {
                                XposedBridge.log(TAG + "rollword blocked data(y) scene="
                                        + param.args[4] + " #" + n);
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "rollword y err: " + t);
                    }
                }
            });
            // 轮换出口：0 参 D()（同版本 I 变 1 参 Context，老 I(0) 钩子自然落空）。
            XposedBridge.hookAllMethods(clazz, "D", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        if (param.args.length == 0) {
                            param.setResult(null);
                            int n = sFBlocked.incrementAndGet();
                            if (n <= 8) {
                                XposedBridge.log(TAG + "rollword blocked changeWord(D0) #"
                                        + n);
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "rollword D0 err: " + t);
                    }
                }
            });
            XposedBridge.log(TAG + "RollWordBlocker armed on CommonMainTitleView "
                    + "(y/D0 + legacy A/D/I/F)");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "RollWordBlocker FAILED: " + t);
        }
    }
}
