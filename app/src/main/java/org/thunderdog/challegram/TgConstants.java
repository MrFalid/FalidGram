package org.thunderdog.challegram;

/**
 * Telegram API credentials (official keys registered for this account).
 * api_id / api_hash are used by the MTProto client, exactly like in
 * the official Telegram-Android source (BuildVarsConfig.java).
 */
public final class TgConstants {

    private TgConstants() {}

    /** Your api_id from https://my.telegram.org */
    public static final int API_ID = 39503746;

    /** Your api_hash from https://my.telegram.org */
    public static final String API_HASH = "f0aeb48101ea438b85a7d9643b102f34";

    /** Production DC list (mirrors telegram-android TgNetwork constants) */
    public static final String[][] DATA_CENTERS = {
        {"1", "149.154.175.53", "443"},
        {"2", "149.154.167.51", "443"},
        {"3", "149.154.175.100", "443"},
        {"4", "149.154.167.91", "443"},
        {"5", "149.154.171.5", "443"},
    };

    public static final String APP_VERSION = "11.0.0";
    public static final String DEVICE_MODEL = "FalidGram Android";
    public static final String SYSTEM_VERSION = "Android";
    public static final String LANG_CODE = "ru";

    /** Session storage keys */
    public static final String PREF_AUTH = "auth.session";
    public static final String PREF_ME = "auth.me";
    public static final String PREF_DC = "auth.dc";
}
