package com.example.choose;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// A qualifier value of our own, in addition to the bean name "smsNotifier".
@Component
@Qualifier("urgent")
@Order(3)
public class SmsNotifier implements Notifier {
	public String send(String message) {
		return "[sms] " + message;
	}
}
