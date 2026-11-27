package com.ecommerce.backend.seeding;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ecommerce.backend.entity.Users;
import com.ecommerce.backend.repository.UserRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * DataInitializer
 */
@Slf4j
@Configuration
public class UserDataInitializer {
	private static final Logger logger = LoggerFactory.getLogger(UserDataInitializer.class);

	@Value("${app.admin.password}")
	private String password;

	@Value("${app.admin.email}")
	private String email;

	@Value("${app.admin.phone}")
	private String phone;
	
	@Value("${app.admin.amypassword}")
	private String amypassword;

	@Value("${app.admin.amyemail}")
	private String amyemail;

	@Value("${app.admin.amyphone}")
	private String amyphone;


	@Bean
	ApplicationRunner createDefaultAdmin(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		return args -> {
			if (userRepository.findByEmail(email).isEmpty()) {
				logger.info("[INIT]: No default admin detected " + "populating seed data for email: {}", email);
				Users admin = Users.builder().password(passwordEncoder.encode(password)).email(email).phoneNumber(phone)
						.isAdmin(true).userRole(Users.Role.ADMIN).build();
				userRepository.save(admin);
			}
		};
	}

	@Bean
	ApplicationRunner createDefaultUser(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		return args -> {
			if (userRepository.findByEmail(amyemail).isEmpty()) {
				logger.info("[INIT]: No default user detected " + "populating seed data for email: {}", amyemail);
				Users user = Users.builder().password(passwordEncoder.encode(amypassword)).email(amyemail).phoneNumber(amyphone)
						.isAdmin(false).userRole(Users.Role.ADMIN).build();
				userRepository.save(user);
			}
		};
	}
}
