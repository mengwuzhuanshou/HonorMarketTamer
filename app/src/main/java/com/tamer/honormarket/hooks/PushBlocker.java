package com.tamer.honormarket.hooks;

import de.robv.android.xposed.XC_MethodHook.MethodHookParam;
import de.robv.android.xposed.XposedBridge;

/**
 * 推送/通知屏蔽（弹性签名版，不再使用 "int"/"boolean" 等字符串参数类型）。
 */
public final class PushBlocker {

    public static void hook(ClassLoader cl, final com.tamer.honormarket.TamerConfig cfg) {
        boolean push = cfg.get(com.tamer.honormarket.TamerConfig.KEY_PUSH,
                com.tamer.honormarket.TamerConfig.defaultValueOf(
                        com.tamer.honormarket.TamerConfig.KEY_PUSH));

        if (push) {
            // P1：推送到达入口 c(单参)—— 类型感知：放行更新族(type 以 1 开头)，拦其它
            HookUtil.tryHookAll(cl,
                    "com.hihonor.appmarket.base.support.push.honor.AppMarketPushMessageService",
                    "c", new de.robv.android.xposed.XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (param.args == null || param.args.length != 1) return;
                            String[] info = probePushType(param.args[0]);
                            String type = info[0], action = info[1];
                            if (type != null && type.startsWith("1")) {
                                XposedBridge.log("[HonorMarketTamer] push allowed(update-family)"
                                        + " type=" + type + " action=" + action);
                                return; // 应用更新/静默更新族 → 放行
                            }
                            XposedBridge.log("[HonorMarketTamer] suppressed push"
                                    + " type=" + type + " action=" + action);
                            param.setResult(null);
                        }
                    });

            // N1：推送→系统通知展示总入口（3 参静态方法）——按服务类型串放行更新族
            HookUtil.tryHookFlex(cl,
                    "com.hihonor.appmarket.base.support.push.notification.a",
                    "a", 3, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            Object p1 = param.args[1];
                            if (p1 == null || !p1.getClass().getName().endsWith(
                                    "ActivityPushNotificationService")) return;
                            String type = null;
                            try {
                                Object d = de.robv.android.xposed.XposedHelpers.callMethod(p1, "D");
                                if (d != null) type = String.valueOf(d);
                            } catch (Throwable ignored) {}
                            if (type != null && type.startsWith("1")) {
                                XposedBridge.log("[HonorMarketTamer] notify allowed(update-family) type=" + type);
                                return;
                            }
                            XposedBridge.log("[HonorMarketTamer] block push notify(N1) type=" + type);
                            param.setResult(null);
                        }
                    });

            // N5：顶部横幅
            HookUtil.tryHookFlex(cl,
                    "com.hihonor.appmarket.business.notification.topnotify.TopNotifyManager",
                    "trigger", 1, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            Object a0 = param.args[0];
                            if (a0 != null && a0.getClass().getName().endsWith(".EVENT")) {
                                XposedBridge.log("[HonorMarketTamer] block top-notify(trigger)");
                                param.setResult(null);
                            }
                        }
                    });
            HookUtil.tryHookFlex(cl,
                    "com.hihonor.appmarket.business.notification.topnotify.TopNotifyManager",
                    "z", 1, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            Object a0 = param.args[0];
                            if (a0 != null && a0.getClass().getName().endsWith("TopNotifyPushData")) {
                                XposedBridge.log("[HonorMarketTamer] block top-notify(z)");
                                param.setResult(null);
                            }
                        }
                    });
            // 【16.1.12.303 适配】顶部横幅入口再漂移：静态 N(TopNotifyPushData)
            // （jadx 实证：msgCanvas 协程入口；同版本 z 变 3 参协程体，老 1 参钩子落空）。
            HookUtil.tryHookFlex(cl,
                    "com.hihonor.appmarket.business.notification.topnotify.TopNotifyManager",
                    "N", 1, new HookUtil.FlexCallback() {
                        @Override
                        public void fire(MethodHookParam param) {
                            Object a0 = param.args[0];
                            if (a0 != null && a0.getClass().getName().endsWith("TopNotifyPushData")) {
                                XposedBridge.log("[HonorMarketTamer] block top-notify(N)");
                                param.setResult(null);
                            }
                        }
                    });
        }

        // 消息中心红点/未读（随 KEY_MSG_CENTER）
        if (cfg.get(com.tamer.honormarket.TamerConfig.KEY_MSG_CENTER,
                    com.tamer.honormarket.TamerConfig.defaultValueOf(
                            com.tamer.honormarket.TamerConfig.KEY_MSG_CENTER))) {
            // 带日志回调：lp9 两条钩子历史上从未生效过，取证必须能看到命中字面量，
            // 复用 HookUtilNull 的静默回调 would 让真机验证无从下手。
            final HookUtil.FlexCallback msgRepoBlock = new HookUtil.FlexCallback() {
                @Override
                public void fire(MethodHookParam param) {
                    XposedBridge.log("[HonorMarketTamer] msg-center unread suppressed (lp9#"
                            + param.method.getName() + ")");
                    param.setResult(null);
                }
            };
            // 16.1.7 及以前锚点（305 已改名/改类，留档无害）
            HookUtil.tryHookFlex(cl, "tp5", "e", 1, HookUtilNull.get());
            HookUtil.tryHookFlex(cl, "tp5", "g", 1, HookUtilNull.get());
            HookUtil.tryHookFlex(cl, "rk4", "l", 1, HookUtilNull.get());
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.msgcenterview.MsgGroupViewModel",
                    "l", 1, HookUtilNull.get());
            // 16.1.8.305 适配：InteractionMsgRepository 由 rk4 迁到
            // msgcenterview.repository.a 且 l(1) 改造成挂起函数 y(2)。
            // 【v1.4.14 启用】NormalMsgRepository 真身是 defpackage.lp9（.source
            // "NormalMsgRepository.kt"，e(ArrayList)/g(int) 静态）。v56 从来不是它：
            // 16.1.12.303 里 v56=ImmersionProxy（e(Z)/g()，g 是 0 参，argc=1 永不命中），
            // 16.1.13.301 里 v56=FragmentTrackNodeProperty——那两条 v56 钩子历史上
            // 从未生效，属错锚而非漂移，留档无害。2026-12-13 用户表态启用 lp9：
            // 带日志回调挂 e(1)/g(1)，命中打 msg-center unread suppressed，便于真机取证。
            HookUtil.tryHookFlex(cl, "lp9", "e", 1, msgRepoBlock);
            HookUtil.tryHookFlex(cl, "lp9", "g", 1, msgRepoBlock);
            HookUtil.tryHookFlex(cl, "v56", "e", 1, HookUtilNull.get());
            HookUtil.tryHookFlex(cl, "v56", "g", 1, HookUtilNull.get());
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.msgcenterview.repository.a",
                    "y", 2, HookUtilNull.get());
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.msgcenterview.MsgGroupViewModel",
                    "k", 1, HookUtilNull.get());
            // 【16.1.13.301 适配】MsgGroupViewModel 整类混淆成 msgcenterview.c
            // （.source "MsgGroupViewModel.kt"，MsgCenterActivityV2 的字段类型实证），
            // 红点更新方法 k(I)V → l(I)V（两版方法体都打 "updateUnreadRedDotCount: count ="）。
            // 注意同名的 k 在本版是 k(String)V（老版的 j(String)），语义不同，不要挂。
            // 老 MsgGroupViewModel#l(1) 那条在老版本里本就不存在（死锚），保留不动。
            HookUtil.tryHookFlex(cl, "com.hihonor.appmarket.msgcenterview.c",
                    "l", 1, HookUtilNull.get());
        }

        // 更新提醒通知（默认保留）
        if (cfg.get(com.tamer.honormarket.TamerConfig.KEY_UPDATE_NOTIFY,
                    com.tamer.honormarket.TamerConfig.defaultValueOf(
                            com.tamer.honormarket.TamerConfig.KEY_UPDATE_NOTIFY))) {
            HookUtil.tryHookFlex(cl,
                    "com.hihonor.appmarket.slientcheck.checkupdate.au.UpdateNotifyHandler",
                    "g", 2, HookUtilNull.get());
            // 【16.1.12.303 适配】UpdateNotifyHandler 类被内联成 defpackage.g4b
            // （compiled from UpdateNotifyHandler.kt；i(String,String) 与老 g 同体：
            // action=="UpdateNotification" → 解析 BaseNotifyVO → NotificationModule 发通知）。
            // 【16.1.13.301 适配】又换字母：g4b → rbd（.source "UpdateNotifyHandler.kt"
            // 实证，:188 i(String,String) 方法体带 "UpdateNotification" 分发与
            // "UpdateNotifyHandler" 日志 tag，结构逐字同形）。本版 g4b 已变成一个
            // 完全无关的接口 RequestMetricsListener，老钩子必然 MISSING。
            // 注册点也从 ui4 挪到 ut5（new-instance rbd），接口 cy5 → oa7，与钩子无关。
            HookUtil.tryHookFlex(cl, "rbd", "i", 2, HookUtilNull.get());
            HookUtil.tryHookFlex(cl, "g4b", "i", 2, HookUtilNull.get());
        }

        // 全部系统通知总闸（默认保留；4 参 v 方法）
        if (cfg.get(com.tamer.honormarket.TamerConfig.KEY_ALL_NOTIFY,
                    com.tamer.honormarket.TamerConfig.defaultValueOf(
                            com.tamer.honormarket.TamerConfig.KEY_ALL_NOTIFY))) {
            HookUtil.tryHookFlex(cl,
                    "com.hihonor.appmarket.business.notification.controller.NotificationControllerImpl",
                    "v", 4, HookUtilNull.get());
        }
    }

    /** 反射探测消息对象的 pushNotifyType / action；返回 [type, action]，缺失为 null */
    private static String[] probePushType(Object msg) {
        String type = null, action = null;
        if (msg == null) return new String[]{null, null};
        String[] typeM = {"getPushNotifyType", "pushNotifyType"};
        for (String m : typeM) {
            try {
                Object r = de.robv.android.xposed.XposedHelpers.callMethod(msg, m);
                if (r != null) { type = String.valueOf(r); break; }
            } catch (Throwable ignored) {}
        }
        try {
            Object r = de.robv.android.xposed.XposedHelpers.callMethod(msg, "getAction");
            if (r != null) action = String.valueOf(r);
        } catch (Throwable ignored) {}
        if (type == null) {
            // 参数可能是原始 JSON 字符串：用纯字符串查找提取字段
            String s = String.valueOf(msg);
            type = extractJsonString(s, "pushNotifyType");
            if (type == null) type = extractJsonString(s, "PushNotifyType");
            if (action == null) action = extractJsonString(s, "action");
        }
        return new String[]{type, action};
    }

    /** 从 JSON 文本里取字符串字段值（无转义处理，够用于日志与分类） */
    private static String extractJsonString(String json, String key) {
        if (json == null) return null;
        String needle = "\"" + key + "\":";
        int i = json.indexOf(needle);
        if (i < 0) return null;
        int start = json.indexOf('"', i + needle.length());
        if (start < 0 || start > i + needle.length() + 2) {
            start = json.indexOf('"', i + needle.length());
            if (start < 0) return null;
        }
        int end = json.indexOf('"', start + 1);
        if (end < 0) return null;
        return json.substring(start + 1, end);
    }

    /** 共用：单参方法直接返回 null 的小回调集合 */
    static final class HookUtilNull {
        private static volatile HookUtil.FlexCallback instance;
        static HookUtil.FlexCallback get() {
            if (instance == null) {
                synchronized (HookUtilNull.class) {
                    if (instance == null) {
                        instance = new HookUtil.FlexCallback() {
                            @Override
                            public void fire(MethodHookParam param) {
                                param.setResult(null);
                            }
                        };
                    }
                }
            }
            return instance;
        }
    }

    private PushBlocker() {}
}
