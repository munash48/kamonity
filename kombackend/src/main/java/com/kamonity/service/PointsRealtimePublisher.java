package com.kamonity.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Map;

@Component
public class PointsRealtimePublisher {
 private final SimpMessagingTemplate messaging;
 public PointsRealtimePublisher(SimpMessagingTemplate messaging){this.messaging=messaging;}
 public void publishAfterCommit(Long userId,double points){if(userId==null)return;Runnable publish=()->messaging.convertAndSend("/topic/points",Map.of("userId",userId,"points",points));if(TransactionSynchronizationManager.isSynchronizationActive())TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){publish.run();}});else publish.run();}
}
