package com.kamonity;

import com.kamonity.model.Advert;
import com.kamonity.model.User;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class AdvertEditUsageTest {
 @Test void updatingAdCreativeDoesNotChangeCampaignPricingDatesOrPaymentDetails()throws Exception{
  User owner=new User("Advert Owner","owner@example.test");
  Advert ad=new Advert(owner,"old-cover.jpg",Advert.MediaType.IMAGE,"Old title","Old description",null,"https://example.test");
  ad.setPricing(60,1000L,"verified transaction details");ad.approve();
  LocalDateTime approved=ad.getApprovedAt(),expires=ad.getExpiresAt();int version=ad.getApprovalVersion();
  ad.setAdContent("New title","New description","new-cover.jpg","https://example.test/new",Advert.MediaType.IMAGE,owner.getId());
  assertEquals("New title",ad.getTitle());assertEquals("New description",ad.getDescription());assertEquals("new-cover.jpg",ad.getMediaKey());
  assertEquals(60,ad.getDurationDays());assertEquals(1000L,ad.getPricePerDayUgx());assertEquals("verified transaction details",ad.getTransactionDetails());assertEquals(60000L,ad.getTotalAmountUgx());assertEquals(approved,ad.getApprovedAt());assertEquals(expires,ad.getExpiresAt());assertEquals(version,ad.getApprovalVersion());assertEquals(Advert.Status.APPROVED,ad.getStatus());
 }
 private static void set(Object target,String name,Object value)throws Exception{Field field=target.getClass().getDeclaredField(name);field.setAccessible(true);field.set(target,value);}
}
