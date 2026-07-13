package cn.wenyi.iching;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Stores the user-provided AgentLLM key encrypted by an Android Keystore key. */
final class AgentLlmConfig {
    static final String MODEL="c-iching";
    static final String BASE_URL="https://agentllm.linkyun.co/v1";
    private static final String ALIAS="wenyi_agentllm_key_v1";
    private static final String PREFS="agentllm_config";
    private final SharedPreferences preferences;

    AgentLlmConfig(Context context){preferences=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);}

    boolean isConfigured(){return !getApiKey().isEmpty();}

    void saveApiKey(String apiKey) throws Exception {
        String clean=apiKey==null?"":apiKey.trim(); if(clean.isEmpty())throw new IllegalArgumentException("API Key 不能为空");
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE,getOrCreateKey());
        byte[] encrypted=cipher.doFinal(clean.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        preferences.edit().putString("cipher",Base64.encodeToString(encrypted,Base64.NO_WRAP))
                .putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).apply();
    }

    String getApiKey(){
        try {
            String cipherText=preferences.getString("cipher",""); String iv=preferences.getString("iv",""); if(cipherText.isEmpty()||iv.isEmpty())return "";
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.DECRYPT_MODE,getOrCreateKey(),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(cipherText,Base64.NO_WRAP)),java.nio.charset.StandardCharsets.UTF_8).trim();
        } catch(Exception ignored){return "";}
    }

    void clear(){preferences.edit().clear().apply();}

    private SecretKey getOrCreateKey() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore"); store.load(null);
        if(store.containsAlias(ALIAS))return (SecretKey)store.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
}
