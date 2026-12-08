package com.falidgram.app.tg;

/**
 * Регистрационные данные приложения (my.telegram.org -> API development tools).
 * api_id / api_hash не являются секретом: они выдаются под конкретное приложение
 * и встроены в каждый MTProto-клиент.
 */
public final class TgConstants {

    private TgConstants() {}

    /** api_id из my.telegram.org */
    public static final int API_ID = 39503746;

    /** api_hash из my.telegram.org */
    public static final String API_HASH = "f0aeb48101ea438b85a7d9643b102f34";

    /** device_model / system_version, которые видит Telegram в списке сессий. */
    public static final String DEVICE_MODEL = "FalidGram";
    public static final String SYSTEM_VERSION = "Android";
    public static final String APP_VERSION = "0.1.0";
    public static final String LANG_CODE = "en";

    /** Production DC list (для выбора ближайшего дата-центра). */
    public static final Dc[] PRODUCTION_DCS = {
            new Dc(1, "149.154.175.53", 443),
            new Dc(2, "149.154.167.51", 443),
            new Dc(3, "149.154.175.100", 443),
            new Dc(4, "149.154.167.91", 443),
            new Dc(5, "91.108.56.130", 443),
    };

    public static final class Dc {
        public final int id;
        public final String ip;
        public final int port;

        Dc(int id, String ip, int port) {
            this.id = id;
            this.ip = ip;
            this.port = port;
        }
    }
}
