package com.fantasy.ligabarrio;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECPoint;
import java.util.Base64;

public class GeneradorVapid {
    public static void main(String[] args) throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
        kpg.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair pair = kpg.generateKeyPair();

        ECPublicKey pubKey = (ECPublicKey) pair.getPublic();
        ECPrivateKey privKey = (ECPrivateKey) pair.getPrivate();

        ECPoint w = pubKey.getW();
        byte[] x = toFixed32Bytes(w.getAffineX());
        byte[] y = toFixed32Bytes(w.getAffineY());
        byte[] pubRaw = new byte[65];
        pubRaw[0] = 0x04;
        System.arraycopy(x, 0, pubRaw, 1, 32);
        System.arraycopy(y, 0, pubRaw, 33, 32);

        byte[] privRaw = toFixed32Bytes(privKey.getS());

        String publicKey = Base64.getUrlEncoder().withoutPadding().encodeToString(pubRaw);
        String privateKey = Base64.getUrlEncoder().withoutPadding().encodeToString(privRaw);

        System.out.println("VAPID_PUBLIC_KEY=" + publicKey);
        System.out.println("VAPID_PRIVATE_KEY=" + privateKey);
    }

    private static byte[] toFixed32Bytes(BigInteger value) {
        byte[] bytes = value.toByteArray();
        byte[] result = new byte[32];
        if (bytes.length == 32) {
            return bytes;
        } else if (bytes.length > 32) {
            System.arraycopy(bytes, bytes.length - 32, result, 0, 32);
        } else {
            System.arraycopy(bytes, 0, result, 32 - bytes.length, bytes.length);
        }
        return result;
    }
}