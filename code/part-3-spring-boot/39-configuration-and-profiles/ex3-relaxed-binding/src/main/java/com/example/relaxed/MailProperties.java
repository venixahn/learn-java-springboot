package com.example.relaxed;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

// mail.from-address, mail.retry-count, mail.recipients
// Relaxed binding: the same setting can also come from MAIL_FROMADDRESS (an environment
// variable), --mail.fromAddress (camelCase) and so on.
@ConfigurationProperties("mail")
public record MailProperties(String fromAddress, int retryCount, List<String> recipients) {
}
