package com.kamonity.service;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
@Component public class DirectMessageRealtimePublisher {private final SimpMessagingTemplate messaging;public DirectMessageRealtimePublisher(SimpMessagingTemplate messaging){this.messaging=messaging;}public void publishAfterCommit(Long userId,Object payload){Runnable send=()->messaging.convertAndSendToUser(userId.toString(),"/queue/direct-messages",payload);if(TransactionSynchronizationManager.isSynchronizationActive())TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){send.run();}});else send.run();}}
