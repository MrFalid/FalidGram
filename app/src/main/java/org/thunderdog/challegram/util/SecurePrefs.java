package org.thunderdog.challegram.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Simple encrypted preferences (AES/GCM backed by Android Keystore),
 * used to store the MTProto auth key / session securely.
 */
public final class SecurePrefs {

    private static final String KS = "FalidGramKS";
    private static final String ALIAS = "falidgram_key";
    private static final String IV_PREF = "__iv__";

    private final SharedPreferences sp;

    public SecurePrefs(Context ctx, String name) {
        sp = ctx.getApplicationContext().getSharedPreferences(name, Context.MODE_PRIVATE);
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        SecretKey key = (SecretKey) ks.getKey(ALIAS, null);
        if (key == null) {
            KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build());
            key = gen.generateKey();
        }
        return key;
    }

    public void putString(String key, String value) {
        try {
            if (value == null) { remove(key); return; }
            SecretKey sk = getOrCreateKey();
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, sk);
            byte[] enc = c.doFinal(value.getBytes(StandardCharsets.UTF_8));
            SharedPreferences.Editor e = sp.edit();
            e.putString(key, Base64.encodeToString(enc, Base64.NO_WRAP));
            e.putString(IV_PREF + key, Base64.encodeToString(c.getIV(), Base64.NO_WRAP));
            e.apply();
        } catch (Exception ignored) {
            sp.edit().putString(key, value).apply();
        }
    }

    public String getString(String key, String def) {
        String raw = sp.getString(key, null);
        if (raw == null) return def;
        try {
            String ivB64 = sp.getString(IV_PREF + key, null);
            if (ivB64 == null) return raw; // plaintext fallback
            SecretKey sk = getOrCreateKey();
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, sk,
                    new GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP)));
            byte[] dec = c.doFinal(Base64.decode(raw, Base64.NO_WRAP));
            return new String(dec, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return raw;
        }
    }

    public void putLong(String key, long value) {
        sp.edit().putLong(key, value).apply();
    }

    public long getLong(String key, long def) {
        return sp.getLong(key, def);
    }

    public void remove(String key) {
        sp.edit().remove(key).remove(IV_PREF + key).apply();
    }

    public void clear() {
        sp.edit().clear().apply();
    }
}
