package com.forksy.backend.auth;

import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class AccountEmailDelivery {
	private static final Logger log = LoggerFactory.getLogger(AccountEmailDelivery.class);
	private final JavaMailSender mailSender;
	private final URI frontendOrigin;
	private final String from;

	AccountEmailDelivery(
			JavaMailSender mailSender,
			@Value("${forksy.frontend-origin}") URI frontendOrigin,
			@Value("${forksy.account.mail-from}") String from) {
		this.mailSender = mailSender;
		this.frontendOrigin = frontendOrigin;
		this.from = from;
	}

	@Async
	@TransactionalEventListener
	public void send(AccountEmailService.Delivery delivery) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(delivery.email());
		message.setSubject(delivery.purpose().subject);
		URI link = frontendOrigin.resolve(delivery.purpose().path + "#token=" + delivery.token());
		message.setText(delivery.purpose().subject + " using this one-time link:\n\n" + link
				+ "\n\nIf you did not request this email, you can ignore it.");
		try {
			mailSender.send(message);
		} catch (MailException exception) {
			log.warn("Account email delivery failed for {} ({})", delivery.purpose(), exception.getClass().getSimpleName());
		}
	}
}
