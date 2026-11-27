package com.ecommerce.backend.seeding;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.ecommerce.backend.repository.InventoryItemRepository;
import com.ecommerce.backend.service.StripeCatalogService;

import lombok.extern.slf4j.Slf4j;

/**
 * Seeds and cleans out the data for InventoryItems Stripe IDs and Image file
 * uploads in blob storage.
 */
@Slf4j
@Configuration
public class InventoryItemInitializer {
	// private static final Long ID = 1L;
	// private static final Long QUANTITY = 10L;
	// private static final String CURRENCY = "CAD";
	// // dollars, not cents - StripeCatalogService multiplies by 100 internally
	// private static final Long UNIT_AMOUNT = 2L;
	// TODO: make these local uploads
	// private static final List<String> IMAGE_URLS =
	// List.of("https://placehold.co/600x400.png");
	private static final Logger logger = LoggerFactory.getLogger(InventoryItemInitializer.class);

	@Value("${app.admin.password}")
	private String password;

	@Value("${app.admin.email}")
	private String email;

	@Value("${app.admin.phone}")
	private String phone;

	/**
	 * This is intended for managing inventory item seed data. Use this url to clear
	 * out stripe data https://dashboard.stripe.com/test/settings/data
	 * 
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	@Bean
	ApplicationRunner createDefaultInventory(InventoryItemRepository inventoryItemRepository,
			StripeCatalogService stripeCatalogService) {
		return args -> {
			if (inventoryItemRepository.count() > 0) {
				logger.info("[INIT]: no seed data detected clearing out stripe. populating new data");
			} else {
				logger.info("[INIT]: Seed data populated skipping");
			}
		};
	}
}
