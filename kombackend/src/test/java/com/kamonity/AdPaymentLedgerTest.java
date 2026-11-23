package com.kamonity;

import com.kamonity.model.AdPaymentLedger;
import com.kamonity.model.Advert;
import com.kamonity.model.User;
import com.kamonity.service.AdPaymentWebhookVerifier;
import org.junit.jupiter.api.Test;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import static org.junit.jupiter.api.Assertions.*;

class AdPaymentLedgerTest {
    private AdPaymentLedger ledger(Instant start,Instant end,BigDecimal paid){
        User owner=new User("Advert Owner","owner@example.test");
        Advert advert=new Advert(owner,null,null,"Campaign",null,null,"https://example.test");
        return new AdPaymentLedger(advert,"txn-1","evt-1",paid,"UGX",start,end,start);
    }

    @Test void accruesStartingOnCampaignApprovalDayAndCapsAtPaidAmount(){
        Instant start=Instant.parse("2026-01-01T00:00:00Z");Instant end=Instant.parse("2026-01-15T00:00:00Z");
        AdPaymentLedger ledger=ledger(start,end,new BigDecimal("14000.0000"));
        assertEquals(new BigDecimal("1000.0000"),ledger.earnedAt(start));
        assertEquals(new BigDecimal("1000.0000"),ledger.earnedAt(start.plusSeconds(86399)));
        assertEquals(new BigDecimal("8000.0000"),ledger.earnedAt(start.plusSeconds(7*86400L)));
        assertEquals(new BigDecimal("14000.0000"),ledger.earnedAt(end.minusSeconds(1)));
        assertEquals(new BigDecimal("14000.0000"),ledger.earnedAt(end.plusSeconds(3*86400L)));
        assertEquals(new BigDecimal("0.0000"),ledger.earnedAt(start.minusSeconds(1)));
    }

    @Test void rejectsNonPositivePaymentsAndInvalidCampaignDates(){
        User owner=new User("Advert Owner","owner@example.test");Advert advert=new Advert(owner,null,null,"Campaign",null,null,"https://example.test");Instant start=Instant.parse("2026-01-01T00:00:00Z");
        assertThrows(IllegalArgumentException.class,()->new AdPaymentLedger(advert,"txn","evt",BigDecimal.ZERO,"UGX",start,start.plusSeconds(86400),start));
        assertThrows(IllegalArgumentException.class,()->new AdPaymentLedger(advert,"txn","evt",BigDecimal.TEN,"UGX",start,start,start));
    }

    @Test void verifiesHmacAndRefusesMissingConfiguration(){
        String secret="local-test-signing-secret";byte[] payload="{\"type\":\"payment.succeeded\"}".getBytes(StandardCharsets.UTF_8);
        AdPaymentWebhookVerifier verifier=new AdPaymentWebhookVerifier(secret);
        assertFalse(verifier.verify(payload,"not-a-signature"));
        assertFalse(new AdPaymentWebhookVerifier("").verify(payload,"anything"));
        assertTrue(verifier.verify(payload,"sha256="+sign(secret,payload)));
    }
    private String sign(String secret,byte[] payload){try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return HexFormat.of().formatHex(mac.doFinal(payload));}catch(Exception e){throw new IllegalStateException(e);}}
}
