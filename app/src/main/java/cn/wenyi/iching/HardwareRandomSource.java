package cn.wenyi.iching;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyInfo;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;

/** Reads nonces generated inside StrongBox KeyMint, whose entropy pool includes a hardware TRNG. */
final class HardwareRandomSource {
    private static final String ALIAS="wenyi_strongbox_rng_v1";

    static final class Result {
        final int[] bytes;
        final String source;
        Result(int[] bytes,String source){this.bytes=bytes;this.source=source;}
    }

    private HardwareRandomSource() {}

    static Result read(Context context,int count) throws Exception {
        if(count<=0)throw new IllegalArgumentException("随机字节数量必须大于 0");
        if(Build.VERSION.SDK_INT<Build.VERSION_CODES.P||!context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE))
            throw new IllegalStateException("设备未提供 StrongBox");

        KeyStore keyStore=KeyStore.getInstance("AndroidKeyStore");keyStore.load(null);
        if(!keyStore.containsAlias(ALIAS))generateStrongBoxKey();
        SecretKey key=(SecretKey)keyStore.getKey(ALIAS,null);
        KeyInfo info=(KeyInfo)SecretKeyFactory.getInstance(key.getAlgorithm(),"AndroidKeyStore").getKeySpec(key,KeyInfo.class);
        boolean strongBox=Build.VERSION.SDK_INT>=Build.VERSION_CODES.S
                ?info.getSecurityLevel()==KeyProperties.SECURITY_LEVEL_STRONGBOX
                :info.isInsideSecureHardware();
        if(!strongBox){keyStore.deleteEntry(ALIAS);throw new IllegalStateException("密钥未由 StrongBox 保护");}

        int[] output=new int[count];int offset=0;
        while(offset<count) {
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key);
            byte[] iv=cipher.getIV();
            cipher.doFinal(new byte[0]);
            if(iv==null||iv.length<12)throw new IllegalStateException("StrongBox 未返回有效随机 IV");
            for(int i=0;i<iv.length&&offset<count;i++)output[offset++]=iv[i]&0xff;
        }
        return new Result(output,"本机硬件真随机 · StrongBox KeyMint TRNG");
    }

    @TargetApi(Build.VERSION_CODES.P)
    private static void generateStrongBoxKey() throws Exception {
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        KeyGenParameterSpec spec=new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setIsStrongBoxBacked(true)
                .build();
        generator.init(spec);generator.generateKey();
    }
}
