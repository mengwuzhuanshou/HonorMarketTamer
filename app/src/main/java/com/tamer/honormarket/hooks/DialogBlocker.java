package com.tamer.honormarket.hooks;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodHook.MethodHookParam;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** 运营弹窗/悬浮窗/推广弹窗屏蔽（弹性签名版） */
public final class DialogBlocker {

    private static final String ADD_WIDGET_DIALOG =
            "com.hihonor.appmarket.base.widget.card.dialog.AddWidgetDialogFragment";
    private static final String PERS_ADS_DIALOG =
            "com.hihonor.appmarket.dialog.personalizedads.PersonalizedAdsDialogFragment";
    private static final String BASE_UIKIT_DIALOG =
            "com.hihonor.appmarket.widgets.dialog.BaseUikitDialogFragment";
    private static final String MAIN_FRAME_TEMP =
            "com.hihonor.appmarket.main.frame.fragments.MainFrameFragmentTemp";

    public static void hook(final ClassLoader cl, final com.tamer.honormarket.TamerConfig cfg) {
        if (cfg.get(com.tamer.honormarket.TamerConfig.KEY_OP_DIALOG,
                    com.tamer.honormarket.TamerConfig.defaultValueOf(
                            com.tamer.honormarket.TamerConfig.KEY_OP_DIALOG))) {
            // 【16.1.13.301 适配】OperationDialog 整体反混淆：q0/k0/j0/i0 全部消失，
            // show 入口变回真名 show(FragmentActivity,OperationVO,Runnable)（3 参，
            // 与老 q0 签名逐字同形；调用方 MainFrameFragment 及其 reShowOperationDialog$2）。
            // 下面四个老钩子原样保留作老版本存档（新版无声明方法 → MISSING 日志，无害）。
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.operation.ui.OperationDialog",
                    "show", 3, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            XposedBridge.log("[HonorMarketTamer] block OperationDialog.show");
                            param.setResult(null);
                        }
                    });
            // 【16.1.12.303 适配】显示入口再漂移：q0(FragmentActivity,OperationVO,Runnable)
            // （jadx OperationDialog.q0 即 show 入口；本版 j0/i0 均已变 2 参点击处理）。
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.operation.ui.OperationDialog",
                    "q0", 3, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            XposedBridge.log("[HonorMarketTamer] block OperationDialog.q0 (show)");
                            param.setResult(null);
                        }
                    });
            // 【16.1.10.301 适配】显示入口再漂移：k0(FragmentActivity,OperationVO,Runnable)。
            // 本版 OperationDialog 里 j0 已变成 j0(int,View)（2 参），i0 变成 0 参 getter，
            // 只有 k0(3) 是真正的 show 入口。老 j0/i0(3) 钩子保留作老版本兼容。
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.operation.ui.OperationDialog",
                    "k0", 3, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            XposedBridge.log("[HonorMarketTamer] block OperationDialog.k0 (show)");
                            param.setResult(null);
                        }
                    });
            // 【16.1.8.305 适配】运营弹窗显示入口从 i0 挪到 j0。
            //  - 16.1.7 及以前：i0(3参) 是弹窗内容装配/显示路径；
            //  - 16.1.8.305：i0 变成 i0(int,View)（2 参，点按上报+dismiss 路径），
            //    显示入口是 j0(FragmentActivity,OperationVO,Runnable)（3 参，
            //    MainFrameFragment.reShowOperationDialog / u2 调用，内部 a0(activity) 弹框）。
            // 两版都按 3 参拦：老 i0(3) 与 新 j0(3)；新版 i0 已 2 参 → 老钩子自然落空。
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.operation.ui.OperationDialog",
                    "j0", 3, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            XposedBridge.log("[HonorMarketTamer] block OperationDialog.j0 (show)");
                            param.setResult(null);
                        }
                    });
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.operation.ui.OperationDialog",
                    "i0", 3, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            XposedBridge.log("[HonorMarketTamer] block OperationDialog.i0");
                            param.setResult(null);
                        }
                    });
        }

        if (cfg.get(com.tamer.honormarket.TamerConfig.KEY_OP_FLOAT,
                    com.tamer.honormarket.TamerConfig.defaultValueOf(
                            com.tamer.honormarket.TamerConfig.KEY_OP_FLOAT))) {
            HookUtil.tryHookFlex(cl,
                    "com.hihonor.appmarket.main.features.operfloating.OperationFloatingWindowManager",
                    "b", 2, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            XposedBridge.log("[HonorMarketTamer] block op-float event");
                            param.setResult(null);
                        }
                    });
            HookUtil.tryHookFlex(cl,
                    "com.hihonor.appmarket.operation.widget.floatingwindow.window.a",
                    "k", 6, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            XposedBridge.log("[HonorMarketTamer] block float window.k");
                            param.setResult(null);
                        }
                    });
        }

        boolean widgetTip = cfg.get(com.tamer.honormarket.TamerConfig.KEY_WIDGET_TIP,
                com.tamer.honormarket.TamerConfig.defaultValueOf(
                        com.tamer.honormarket.TamerConfig.KEY_WIDGET_TIP));
        boolean persAd = cfg.get(com.tamer.honormarket.TamerConfig.KEY_PERS_AD,
                com.tamer.honormarket.TamerConfig.defaultValueOf(
                        com.tamer.honormarket.TamerConfig.KEY_PERS_AD));
        if (widgetTip || persAd) {
            // 老版本（≤16.1.8.305）显示入口是 c0(FragmentActivity,String) 2 参
            HookUtil.tryHookFlex(cl, BASE_UIKIT_DIALOG, "c0", 2,
                    new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            blockWidgetOrPersAd(param, cfg);
                        }
                    });

            // 【16.1.10.301 适配】本版 c0 变成 1 参（c0(FragmentActivity)），真正落点是
            // show(FragmentManager,String) 与 e0(FragmentManager,String) 两个 2 参 final
            // 方法：WidgetCardDialogDelegate / MainFrameFragment 都直接调 e0。
            // 【16.1.12.303 适配】e0 变 0 参（内部收尾），实际提交走 show 或 l0
            // （MainFrameFragment.X2 弹桌面卡片用 AddWidgetDialogFragment#l0，l0 不经 show）。
            // 只按 thisObject 的实际类名命中这两类弹窗，不碰协议等其它 Uikit 弹窗。
            try {
                Class<?> baseDialog = XposedHelpers.findClass(BASE_UIKIT_DIALOG, cl);
                XC_MethodHook showSink = new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args != null && param.args.length == 2) {
                            blockWidgetOrPersAd(param, cfg);
                        }
                    }
                };
                // 【16.1.13.301 适配】BaseUikitDialogFragment 也反混淆了：e0 消失，
                // l0 改名 showByCommitNowAllowingStateLoss(FragmentManager,String)（2 参，
                // 方法体与老 l0 同形）；show 拆成三个重载——show(FragmentActivity) 1 参、
                // show(FragmentActivity,String) 2 参、show(FragmentManager,String) 2 参，
                // 前两个逐级委托到第三个，所以 2 参过滤仍能全覆盖。
                // 桌面卡片提交路径（WidgetCardDelegate → AddWidgetDialogFragment）走的是
                // 改名后的那个，不挂上就会整条漏掉。
                int nShow = XposedBridge.hookAllMethods(baseDialog, "show", showSink).size();
                int nE0 = XposedBridge.hookAllMethods(baseDialog, "e0", showSink).size();
                int nL0 = XposedBridge.hookAllMethods(baseDialog, "l0", showSink).size();
                int nCommit = XposedBridge.hookAllMethods(baseDialog,
                        "showByCommitNowAllowingStateLoss", showSink).size();
                XposedBridge.log("[HonorMarketTamer] widget/pers-ad dialog armed on "
                        + "BaseUikitDialogFragment show=" + nShow + " e0=" + nE0
                        + " l0=" + nL0 + " commitNow=" + nCommit + " (argc=2)");
            } catch (Throwable t) {
                XposedBridge.log("[HonorMarketTamer] widget/pers-ad dialog hook FAILED: " + t);
            }

            if (persAd) {
                // 【16.1.12.303 适配】个性化广告弹窗改成 Google UMP 同意弹窗：
                // PersonalizedAdsDialogFragment 整类删除、无同名替代；弹窗决策收口在
                // MainFrameFragmentTemp#V2(String,String,String)→kotlin.Pair<Boolean,Boolean>
                // （checkPersonalizedAdsInfo$2 / checkPersonalizedAdsForHomePage$3 依据
                // getFirst() 决定是否 Q2→showUmpConsentDialog）。把决策替换成
                // (false,false)（与该方法自身"无需弹窗"分支同形）即等效不弹。
                // 【16.1.13.301 适配】V2 改名 tryShowPersonalizedAdsDialog(String,String,String)，
                // 仍 3 参、仍返回 Pair，调用点仍是那两处决策站；从 static 变实例方法，
                // Xposed 看到的 param.args 不变。两个名字都挂，日志按实际命中的方法名区分。
                HookUtil.FlexCallback persAdBlock = new HookUtil.FlexCallback() {
                    @Override
                    public void fire(MethodHookParam param) {
                        try {
                            Class<?> pairCls = XposedHelpers.findClass("kotlin.Pair", cl);
                            Object pair = pairCls
                                    .getConstructor(Object.class, Object.class)
                                    .newInstance(Boolean.FALSE, Boolean.FALSE);
                            param.setResult(pair);
                            XposedBridge.log("[HonorMarketTamer] "
                                    + "block personalized-ads popup ("
                                    + param.method.getName() + " decision)");
                        } catch (Throwable t) {
                            XposedBridge.log("[HonorMarketTamer] pers-ad decision err: " + t);
                        }
                    }
                };
                HookUtil.tryHookFlex(cl, MAIN_FRAME_TEMP,
                        "tryShowPersonalizedAdsDialog", 3, persAdBlock);
                HookUtil.tryHookFlex(cl, MAIN_FRAME_TEMP, "V2", 3, persAdBlock);
            }
        }
    }

    /** 按弹窗实例的实际类名拦截（c0/show/e0 共用） */
    private static void blockWidgetOrPersAd(MethodHookParam param,
            com.tamer.honormarket.TamerConfig cfg) {
        if (param.thisObject == null) {
            return;
        }
        String cls = param.thisObject.getClass().getName();
        if (cls.equals(ADD_WIDGET_DIALOG)
                && cfg.get(com.tamer.honormarket.TamerConfig.KEY_WIDGET_TIP, true)) {
            XposedBridge.log("[HonorMarketTamer] block AddWidgetDialogFragment");
            param.setResult(null);
        } else if (cls.equals(PERS_ADS_DIALOG)
                && cfg.get(com.tamer.honormarket.TamerConfig.KEY_PERS_AD, true)) {
            XposedBridge.log("[HonorMarketTamer] block PersonalizedAdsDialogFragment");
            param.setResult(null);
        }
    }

    private DialogBlocker() {}
}
