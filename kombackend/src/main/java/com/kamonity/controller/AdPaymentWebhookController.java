package com.kamonity.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kamonity.model.AdPaymentLedger;
import com.kamonity.model.Advert;
import com.kamonity.repository.AdPaymentLedgerRepository;
import com.kamonity.repository.AdvertRepository;
import com.kamonity.service.AdPaymentWebhookVerifier;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/webhooks/payments")
public class AdPaymentWebhookController {
    private final AdPaymentWebhookVerifier verifier;
    private final AdPaymentLedgerRepository ledger;
    private final AdvertRepository adverts;
    private final ObjectMapper mapper;
    public AdPaymentWebhookController(AdPaymentWebhookVerifier verifier,AdPaymentLedgerRepository ledger,AdvertRepository adverts,ObjectMapper mapper){this.verifier=verifier;this.ledger=ledger;this.adverts=adverts;this.mapper=mapper;}

    @PostMapping("/adverts")
    @Transactional
    public Map<String,Object> recordVerifiedAdvertPayment(@RequestHeader(value="X-Payment-Signature",required=false)String signature,@RequestBody byte[] rawBody){
        if(!verifier.isConfigured())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Payment webhook signing secret is not configured.");
        if(!verifier.verify(rawBody,signature))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid payment webhook signature.");
        try{
            JsonNode event=mapper.readTree(new String(rawBody,StandardCharsets.UTF_8));
            if(!"payment.succeeded".equals(event.path("type").asText()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only successful payment events can enter the earnings ledger.");
            String eventId=required(event,"eventId"),transactionId=required(event,"transactionId"),currency=required(event,"currency").toUpperCase(Locale.ROOT);
            long advertId=event.path("advertId").asLong(-1);if(advertId<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Advert ID is required.");
            BigDecimal amount;try{amount=new BigDecimal(required(event,"amount"));}catch(NumberFormatException ex){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Payment amount is invalid.");}
            Instant start,end;
            if(ledger.existsByTransactionId(transactionId)||ledger.existsByProviderEventId(eventId))throw new ResponseStatusException(HttpStatus.CONFLICT,"Payment event is already recorded.");
            Advert advert=adverts.findById(advertId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Advert not found."));
            if(!advert.isActive()||advert.getStatus()!=Advert.Status.APPROVED||advert.getApprovedAt()==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"Only active, approved adverts can accrue earnings.");
            start=advert.getApprovedAt().atZone(java.time.ZoneId.systemDefault()).toInstant();
            if(advert.getDurationDays()==null||advert.getDurationDays()<1)throw new ResponseStatusException(HttpStatus.CONFLICT,"Advert duration is required for campaign accrual.");
            end=start.plus(java.time.Duration.ofDays(advert.getDurationDays()));
            BigDecimal expected=advert.getTotalAmountUgx()!=null?BigDecimal.valueOf(advert.getTotalAmountUgx()):advert.getAmount()==null?null:BigDecimal.valueOf(advert.getAmount());
            String expectedCurrency=advert.getDurationDays()!=null?advert.getPaymentCurrency():advert.getCurrency();
            if(expected==null||amount.compareTo(expected)!=0||!currency.equalsIgnoreCase(expectedCurrency))throw new ResponseStatusException(HttpStatus.CONFLICT,"Verified payment amount or currency does not match the advert price.");
            AdPaymentLedger saved=ledger.save(new AdPaymentLedger(advert,transactionId,eventId,amount,currency,start,end,Instant.now()));
            return Map.of("recorded",true,"ledgerId",saved.getId(),"verifiedAt",saved.getVerifiedAt().toString());
        }catch(ResponseStatusException ex){throw ex;}catch(Exception ex){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Malformed payment event.");}
    }
    private String required(JsonNode node,String key){String value=node.path(key).asText("").trim();if(value.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,key+" is required.");return value;}
}
