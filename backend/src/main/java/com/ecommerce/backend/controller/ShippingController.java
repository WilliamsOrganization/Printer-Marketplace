package com.ecommerce.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.backend.dto.CreateShippingLabelRequest;
import com.ecommerce.backend.dto.ShipmentFromValues;
import com.ecommerce.backend.dto.ShipmentToRequest;
import com.ecommerce.backend.dto.UpdateContactRequest;
import com.ecommerce.backend.entity.Cart;
import com.ecommerce.backend.entity.Orders;
import com.ecommerce.backend.entity.Shipping;
import com.ecommerce.backend.entity.ShippingParcel;
import com.ecommerce.backend.entity.Users;
import com.ecommerce.backend.exception.ExistingShippingFound;
import com.ecommerce.backend.exception.ExistingUserFoundException;
import com.ecommerce.backend.exception.UnsupportedShippingDestination;
import com.ecommerce.backend.service.CartService;
import com.ecommerce.backend.service.OrderService;
import com.ecommerce.backend.service.ShippingService;
import com.ecommerce.backend.service.ShippoService;
import com.ecommerce.backend.service.UserService;
import com.goshippo.shippo_sdk.models.components.Rate;
import com.goshippo.shippo_sdk.models.components.WebhookPayloadTrack;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ShippingController
 */
@Slf4j
@RestController
@RequestMapping("/server/shipping")
@RequiredArgsConstructor
public class ShippingController {

	private final UserService userService;
	private final ShippoService shippoService;
	private final ShippingService shippingService;
	private final CartService cartService;
	private final OrderService orderService;

	/**
	 * Purchases a shipping label for an order, against the admin's chosen
	 * real-world box size/weight - triggered from the shipments admin table, not
	 * automatically at checkout.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	@PostMapping("/{orderId}/label")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Shipping> createShippingLabel(@PathVariable Long orderId,
			@RequestBody CreateShippingLabelRequest request)
			throws ExistingShippingFound, Exception, UnsupportedShippingDestination {
		Orders order = orderService.getOrder(orderId);
		Shipping existing = order.getShipping();
		if (existing != null && existing.getLabelPdfUrl() != null && !existing.getLabelPdfUrl().isBlank()) {
			throw new ExistingShippingFound("Shipping label already exists for order " + orderId);
		}
		Shipping shipping = shippingService.createShippingLabel(order, request.lengthCm(), request.widthCm(),
				request.heightCm(), request.weightGrams());
		return ResponseEntity.ok(shipping);
	}

	/**
	 * Quotes shipping rates for the current session's cart: combines all of its
	 * items into one estimated parcel (see ShippingService.estimateParcel) and asks
	 * Shippo for rates against it.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	@PostMapping("/rates")
	public ResponseEntity<List<Rate>> getShipmentRates(@RequestBody ShipmentToRequest shipmentToValues)
			throws ExistingUserFoundException, UnsupportedShippingDestination, Exception {
		// Cross-border (e.g. to the US) needs a Zonos-backed customs/duty
		// setup on the Shippo account that isn't configured yet - block it
		// here rather than let Shippo silently fail to purchase a label
		// later (see ShippingService.createShippingLabel's status check).
		if (!shipmentToValues.getCountry().equalsIgnoreCase("CA")) {
			throw new UnsupportedShippingDestination("We currently only ship within Canada");
		}
		ShipmentFromValues shipmentFromValues = new ShipmentFromValues();
		Users user = userService.getUserFromSession();
		Cart cart = cartService.getCartItems();
		userService.updateContactInfo(user, UpdateContactRequest.builder().email(shipmentToValues.getEmail())
				.phoneNumber(shipmentToValues.getPhone()).build());
		ShippingParcel parcel = shippingService.estimateParcel(cart);
		List<Rate> rates = shippoService.getShipmentRates(shipmentFromValues, shipmentToValues, parcel);
		return ResponseEntity.ok(rates);
	}

	/**
	 * Shippo's track_updated webhook - updates the shipment's status and last-known
	 * checkpoint as the carrier scans it. Exempted from session auth in
	 * SessionAuthFilter, same as the Stripe webhook - Shippo calls this directly
	 * with no session token.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	@PostMapping("/webhook")
	public ResponseEntity<Void> handleTrackingWebhook(@RequestBody WebhookPayloadTrack payload) {
		shippingService.applyTrackingUpdate(payload);
		return ResponseEntity.ok().build();
	}
}
