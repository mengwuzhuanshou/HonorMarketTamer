package com.tamer.honormarket.hooks;

import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodHook.MethodHookParam;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * 指纹解锁成功震动反馈（作用域：com.android.systemui，键 fingerprint_vibrate，默认开）。
 *
 * 锚点（MagicOS 10 手机 SystemUI 反编译实证）：
 *   com.android.keyguard.KeyguardUpdateMonitor#onFingerprintAuthenticated(int userId, int fingerId)
 * 由 FingerprintManager.AuthenticationCallback.onAuthenticationSucceeded 投递的
 * Runnable 调用，仅在当前用户校验通过的指纹成功路径触发；子类
 * com.hihonor.keyguard.HwKeyguardUpdateMonitor 未覆写该方法，故挂框架类即可命中。
 * SystemUI 是普通 app 进程（非 system_server），不依赖 lsp_fix 系统框架注入。
 *
 * 震动全程反射（build-stub 不含 Vibrator/VibrationEffect，且避免 API 漂移）；
 * 任一通道失败静默降级，绝不抛异常影响宿主解锁流程。
 */
public final class FingerprintVibration {

    private static final String KUM = "com.android.keyguard.KeyguardUpdateMonitor";

    private static volatile boolean sInstalled = false;

    public static void install(ClassLoader cl) {
        if (sInstalled) return;
        sInstalled = true;
        HookUtil.tryHook(cl, KUM, "onFingerprintAuthenticated",
                new String[]{"int", "int"}, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            vibrate(param.thisObject);
                        } catch (Throwable t) {
                            XposedBridge.log("[HonorMarketTamer] fp vibrate failed: " + t);
                        }
                    }
                });
    }

    /** 从 KeyguardUpdateMonitor 实例取 mContext，触发一次短震动。 */
    private static void vibrate(Object kumInstance) {
        if (kumInstance == null) return;
        Object ctx = XposedHelpers.getObjectField(kumInstance, "mContext");
        if (ctx == null) return;

        int ms = 20;
        // 首选：VibratorManager -> default Vibrator + VibrationEffect（API 31+）
        try {
            Object vmgr = callGetService(ctx, "vibrator_manager");
            if (vmgr != null) {
                Object vibrator = XposedHelpers.callMethod(vmgr, "getDefaultVibrator");
                if (vibrator != null && oneShot(vibrator, ms)) return;
            }
        } catch (Throwable ignored) { }

        // 兜底：旧 Vibrator 服务 + 已废弃 pattern 接口
        try {
            Object vibrator = callGetService(ctx, "vibrator");
            if (vibrator != null) {
                Method hasVibrator = vibrator.getClass().getMethod("hasVibrator");
                Boolean ok = (Boolean) hasVibrator.invoke(vibrator);
                if (ok != null && ok) {
                    Method v = vibrator.getClass().getMethod(
                            "vibrate", long[].class, int.class);
                    v.invoke(vibrator, new long[]{0, (long) ms}, new int[]{-1});
                }
            }
        } catch (Throwable ignored) { }
    }

    /** VibrationEffect.createOneShot(ms, DEFAULT_AMPLITUDE=-1) 并 vibrator.vibrate(effect)。 */
    private static boolean oneShot(Object vibrator, int ms) throws Throwable {
        Class<?> effectCls = Class.forName("android.os.VibrationEffect");
        Method create = effectCls.getMethod("createOneShot", long.class, int.class);
        Object effect = create.invoke(null, (long) ms, -1);
        Method hasVibrator = vibrator.getClass().getMethod("hasVibrator");
        Boolean ok = (Boolean) hasVibrator.invoke(vibrator);
        if (ok == null || !ok) return false;
        Method v = vibrator.getClass().getMethod("vibrate", effectCls);
        v.invoke(vibrator, effect);
        return true;
    }

    private static Object callGetService(Object ctx, String name) {
        try {
            Method m = ctx.getClass().getMethod("getSystemService", String.class);
            return m.invoke(ctx, name);
        } catch (Throwable t) {
            return null;
        }
    }

    private FingerprintVibration() { }
}
