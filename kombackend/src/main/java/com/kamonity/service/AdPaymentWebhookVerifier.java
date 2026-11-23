package com.kamonity.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class AdPaymentWebhookVerifier {
    private final String secret;
    public AdPaymentWebhookVerifier(@Value("${AD_PAYMENT_WEBHOOK_SECRET:}")String secret){this.secret=secret==null?"":secret;}
    public boolean isConfigured(){return !secret.isBlank();}
    public boolean verify(byte[] payload,String signature){
        if(!isConfigured()||payload==null||signature==null||signature.isBlank())return false;
        try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));byte[] expected=mac.doFinal(payload);String supplied=signature.startsWith("sha256=")?signature.substring(7):signature;byte[] actual=HexFormat.of().parseHex(supplied);return MessageDigest.isEqual(expected,actual);}catch(Exception ignored){return false;}
    }
}
