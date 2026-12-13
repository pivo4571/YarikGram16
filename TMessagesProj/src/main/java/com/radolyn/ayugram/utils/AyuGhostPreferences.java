package com.radolyn.ayugram.utils;

import org.telegram.messenger.UserConfig;

import tw.nekomimi.nekogram.NekoConfig;

public class AyuGhostPreferences {
    public static final String ghostReadExclusionPrefix = "ghostModeReadExclusion_";
    public static final String ghostTypingExclusionPrefix = "ghostModeTypingExclusion_";

    private static String key(String prefix, int account, long dialogId) {
        long userId = UserConfig.getInstance(account).getClientUserId();
        return userId == 0 ? null : prefix + account + "_" + userId + "_" + dialogId;
    }

    private static void set(String prefix, int account, long dialogId, boolean value) {
        String key = key(prefix, account, dialogId);
        if (key != null) {
            NekoConfig.getPreferences().edit().putBoolean(key, value).apply();
        }
    }

    private static boolean get(String prefix, int account, long dialogId) {
        String key = key(prefix, account, dialogId);
        return key != null && NekoConfig.getPreferences().getBoolean(key, false);
    }

    public static void setGhostModeReadExclusion(int account, long chatId, boolean value) {
        set(ghostReadExclusionPrefix, account, chatId, value);
    }

    public static boolean getGhostModeReadExclusion(int account, long chatId) {
        return get(ghostReadExclusionPrefix, account, chatId);
    }

    public static void setGhostModeTypingExclusion(int account, long chatId, boolean value) {
        set(ghostTypingExclusionPrefix, account, chatId, value);
    }

    public static boolean getGhostModeTypingExclusion(int account, long chatId) {
        return get(ghostTypingExclusionPrefix, account, chatId);
    }

    public static void setGhostModeReadExclusion(long chatId, boolean value) {
        setGhostModeReadExclusion(UserConfig.selectedAccount, chatId, value);
    }

    public static boolean getGhostModeReadExclusion(long chatId) {
        return getGhostModeReadExclusion(UserConfig.selectedAccount, chatId);
    }

    public static void setGhostModeTypingExclusion(long chatId, boolean value) {
        setGhostModeTypingExclusion(UserConfig.selectedAccount, chatId, value);
    }

    public static boolean getGhostModeTypingExclusion(long chatId) {
        return getGhostModeTypingExclusion(UserConfig.selectedAccount, chatId);
    }
}
