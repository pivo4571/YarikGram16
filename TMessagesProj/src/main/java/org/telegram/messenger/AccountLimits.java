package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.tgnet.ConnectionsManager;

import java.util.ArrayList;
import java.util.Comparator;

/** Separates stored sessions from accounts allowed to use the network. */
public final class AccountLimits {
    private static volatile boolean[] networkAccounts;
    private static int loginAccount = -1;

    private AccountLimits() {
    }

    private static SharedPreferences preferences() {
        return ApplicationLoader.applicationContext.getSharedPreferences("yarikgram_accounts", Context.MODE_PRIVATE);
    }

    public static int getSlotLimit() {
        return clamp(preferences().getInt("slots", UserConfig.MAX_ACCOUNT_COUNT));
    }

    public static void setSlotLimit(int limit) {
        int slotLimit = clamp(limit);
        int syncLimit = Math.min(getSyncLimit(), slotLimit);
        preferences().edit().putInt("slots", slotLimit).putInt("sync", syncLimit).apply();
        refreshNetworkPolicy();
    }

    public static int getSyncLimit() {
        return Math.min(getSlotLimit(), clamp(preferences().getInt("sync", 1)));
    }

    public static void setSyncLimit(int limit) {
        preferences().edit().putInt("sync", Math.min(getSlotLimit(), clamp(limit))).apply();
        refreshNetworkPolicy();
    }

    private static int clamp(int limit) {
        return Math.max(1, Math.min(UserConfig.MAX_ACCOUNT_COUNT, limit));
    }

    public static boolean isNetworkAllowed(int account) {
        if (account < 0 || account >= UserConfig.MAX_ACCOUNT_COUNT) {
            return false;
        }
        boolean[] snapshot = networkAccounts;
        return snapshot != null ? snapshot[account] : account == UserConfig.selectedAccount;
    }

    public static synchronized void beginLogin(int account) {
        loginAccount = account;
        refreshNetworkPolicy();
    }

    public static synchronized void endLogin(int account) {
        if (loginAccount == account) {
            loginAccount = -1;
            refreshNetworkPolicy();
        }
    }

    public static synchronized void refreshNetworkPolicy() {
        final int selected = UserConfig.selectedAccount;
        boolean[] allowed = new boolean[UserConfig.MAX_ACCOUNT_COUNT];
        allowed[selected] = true;

        ArrayList<Integer> signedIn = new ArrayList<>();
        for (int account = 0; account < allowed.length; account++) {
            if (account != selected && UserConfig.isValidAccount(account)) {
                signedIn.add(account);
            }
        }
        signedIn.sort(Comparator.comparingInt((Integer account) -> UserConfig.getInstance(account).loginTime).reversed());
        int additional = Math.min(getSyncLimit() - 1, signedIn.size());
        for (int index = 0; index < additional; index++) {
            allowed[signedIn.get(index)] = true;
        }

        // A foreground login can briefly open a new connection. Pausing its screen revokes it.
        if (loginAccount >= 0) {
            allowed[loginAccount] = true;
        }
        boolean[] previouslyAllowed = networkAccounts;
        networkAccounts = allowed;
        ConnectionsManager.applyAccountNetworkPolicy(allowed);

        if (previouslyAllowed != null) {
            MediaController.observeAccount(selected);
            for (int account = 0; account < allowed.length; account++) {
                if (allowed[account] && !previouslyAllowed[account] && UserConfig.isValidAccount(account)) {
                    MediaController.observeAccount(account);
                    ConnectionsManager.getInstance(account).resumeNetworkMaybe();
                    PushListenerController.registerAllowedAccount(account);
                }
            }
        }
    }
}
