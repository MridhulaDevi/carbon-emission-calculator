package com.example.carbon_emission.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class EmailAfterCommitService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    EmailAfterCommitService.class
            );

    public void send(Runnable emailTask) {

        if (TransactionSynchronizationManager
                .isActualTransactionActive()
                && TransactionSynchronizationManager
                .isSynchronizationActive()) {

            TransactionSynchronizationManager
                    .registerSynchronization(
                            new TransactionSynchronization() {

                                @Override
                                public void afterCommit() {
                                    sendSafely(emailTask);
                                }
                            }
                    );

        } else {

            sendSafely(emailTask);
        }
    }

    private void sendSafely(Runnable emailTask) {

        try {

            emailTask.run();

        } catch (Exception e) {

            logger.error(
                    "CarbonDown email delivery failed",
                    e
            );
        }
    }
}