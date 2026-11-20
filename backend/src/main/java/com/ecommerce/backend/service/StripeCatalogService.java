package com.ecommerce.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ecommerce.backend.dto.CreateCatalogRequest;
import com.ecommerce.backend.dto.CreateCatalogResponse;
import com.ecommerce.backend.dto.EditCatalogRequest;
import com.ecommerce.backend.dto.ShippingQuote;
import com.ecommerce.backend.entity.Cart;
import com.ecommerce.backend.entity.CartItem;
import com.ecommerce.backend.entity.InventoryItem;
import com.goshippo.shippo_sdk.models.components.Rate;
import com.goshippo.shippo_sdk.models.components.Shipment;
import com.goshippo.shippo_sdk.models.operations.GetRateResponse;
import com.stripe.exception.StripeException;
import com.stripe.model.Price;
import com.stripe.model.Product;
import com.stripe.model.ProductCollection;
import com.stripe.model.checkout.Session;
import com.stripe.param.PriceCreateParams;
import com.stripe.param.PriceUpdateParams;
import com.stripe.param.ProductCreateParams;
import com.stripe.param.ProductListParams;
import com.stripe.param.ProductUpdateParams;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.param.checkout.SessionCreateParams.LineItem;
import com.stripe.param.checkout.SessionCreateParams.LineItem.PriceData;
import com.stripe.param.checkout.SessionCreateParams.ShippingOption.ShippingRateData;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Manages Stripe product/price catalog entries and builds checkout sessions for
 * the cart.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StripeCatalogService {
	private static final String SUCCESS_URL = "order-status?session_id={CHECKOUT_SESSION_ID}";

	private static final Long DOLLAR = 100L;

	private static final Long PAGE_SIZE = 100L;

	/**
	 * This method is used to map the cart items to line items.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	public static List<LineItem> mapCartItemstoLineItems(Cart cart) {
		List<LineItem> lineItems = new ArrayList<>();
		List<CartItem> cartItems = cart.getItems();
		for (CartItem cartItem : cartItems) {
			Long quantity = Long.valueOf(cartItem.getQuantity());

			PriceData.Builder priceData = PriceData.builder().setCurrency("CAD")
					.setUnitAmount(cartItem.getUnitPrice() * DOLLAR);
			String configuration = cartItem.describeConfiguration();
			if (configuration.isEmpty()) {
				priceData.setProduct(cartItem.getItem().getStripeProductId());
			} else {
				// Stripe only shows a linked product's own name and description, so
				// configured lines describe themselves to show the chosen options.
				priceData.setProductData(toConfiguredProductData(cartItem, configuration));
			}

			LineItem lineItem = LineItem.builder().setPriceData(priceData.build()).setQuantity(quantity).build();
			lineItems.add(lineItem);
		}
		return lineItems;
	}
	/**
	 * Builds an inline Stripe product for a configured cart line: the item's title
	 * and first image, with the selected options as the description.
	 */
	private static PriceData.ProductData toConfiguredProductData(CartItem cartItem, String configuration) {
		InventoryItem item = cartItem.getItem();
		PriceData.ProductData.Builder productData = PriceData.ProductData.builder().setName(item.getItemTitle())
				.setDescription(configuration).putMetadata("stripeProductId", item.getStripeProductId())
				.putMetadata("configurationKey", cartItem.getConfigurationKey());
		if (item.getImageUrls() != null && item.getImageUrls().length > 0) {
			productData.addImage(item.getImageUrls()[0]);
		}
		return productData.build();
	}

	/**
	 * Extracts the display name, price in cents, and currency from a Shippo rate
	 * quote.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	private static ShippingQuote toShippingQuote(GetRateResponse rate) {
		Rate newRate = rate.rate().orElseThrow(() -> new IllegalStateException("Rate not found on rateresponse"));
		String name = newRate.servicelevel().name().orElseThrow(() -> new IllegalStateException("No name on the rate found"));
		BigDecimal dollars = new BigDecimal(newRate.amount());
		Long amountInCents = dollars.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
		String currency = newRate.currency().toLowerCase();
		return new ShippingQuote(name, amountInCents, currency);
	}
	private final ShippoService shippoService;

	private final CartService cartService;

	private final OrderService orderService;

	@Value("${frontend.url}")
	private String frontendUrl;

	/**
	 * This method is used to activate a product that has been archived.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	public void activateProduct(String id) throws StripeException {
		Product resource = Product.retrieve(id);
		resource.update(ProductUpdateParams.builder().setActive(true).build());
	}

	/**
	 * creates a checkout session with the selected shipping rate attached to it.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	public String createCheckoutSession(String email, String selectedShippingID) throws Exception {
		Cart cart = cartService.getCartItems();
		List<LineItem> lineItems = mapCartItemstoLineItems(cart);
		// get quoted price from shippo service.
		GetRateResponse rateResponse = shippoService.getShipmentRateById(selectedShippingID);
		Rate rate = rateResponse.rate().orElseThrow(() -> new IllegalStateException("No rate found on the rate response"));
		Shipment shipment = shippoService.getShipmentForRate(rate);
		ShippingQuote quote = toShippingQuote(rateResponse);

		SessionCreateParams params = SessionCreateParams.builder().setSuccessUrl(frontendUrl + "/" + SUCCESS_URL)
				.setCancelUrl(frontendUrl).setCustomerEmail(email).addAllLineItem(lineItems)
				.addShippingOption(SessionCreateParams.ShippingOption.builder()
						.setShippingRateData(ShippingRateData.builder().setDisplayName(quote.name())
								.setType(ShippingRateData.Type.FIXED_AMOUNT)
								.setFixedAmount(ShippingRateData.FixedAmount.builder().setAmount(quote.amountInCents())
										.setCurrency(quote.currency()).build())
								.build())
						.build())
				.setMode(SessionCreateParams.Mode.PAYMENT).build();
		Session session = Session.create(params, null);
		orderService.createPendingOrder(session, shipment, quote, cart, selectedShippingID);

		return session.getUrl();
	}

	/**
	 * Creates a new Product item with a single Price.
	 *
	 * @param request
	 *            the request
	 * @return the response
	 */
	public CreateCatalogResponse createProductAndPrice(CreateCatalogRequest req) throws StripeException {
		ProductCreateParams productCreateParams = ProductCreateParams.builder().setName(req.getName())
				.setDescription(req.getDescription()).addAllImage(req.getImageUrls())
				.putMetadata("source", "springboot")
				.putMetadata("stock_qty_snapshot", String.valueOf(req.getQuantity())).build();
		Product product = Product.create(productCreateParams);

		PriceCreateParams priceCreateParams = PriceCreateParams.builder().setProduct(product.getId())
				.setUnitAmount(req.getUnitAmount() * DOLLAR).setCurrency(req.getCurrency().toLowerCase()).build();

		Price price = Price.create(priceCreateParams);

		return new CreateCatalogResponse(product.getId(), product.getName(), price.getUnitAmount(),
				price.getCurrency());
	}

	/**
	 * Archives a product without deleting it (setting active=false) - the same
	 * fallback deleteProduct uses when Stripe refuses a real delete, exposed on its
	 * own so an item can be archived directly.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	public void deactivateProduct(String id) throws StripeException {
		Product resource = Product.retrieve(id);
		resource.update(ProductUpdateParams.builder().setActive(false).build());
	}

	/**
	 * Deletes a Stripe product, falling back to archiving it (setting active=false)
	 * if Stripe refuses the delete because the product still has associated
	 * prices/usage.
	 *
	 * @param id
	 *            the Stripe product id
	 * @return true if the product was deleted, false if it was archived instead
	 */
	public boolean deleteProduct(String id) throws StripeException {
		Product resource = Product.retrieve(id);
		try {
			resource.delete();
			return true;
		} catch (StripeException e) {
			log.warn("Could not delete product {}, archiving instead: {}", id, e.getMessage());
			resource.update(ProductUpdateParams.builder().setActive(false).build());
			return false;
		}
	}

	/**
	 * Updates a Stripe product's name/description/images, and if a new unit amount
	 * is given, creates a new Price, sets it as the product's default, and
	 * deactivates the old one.
	 *
	 * @param id
	 *            the Stripe product id
	 * @param req
	 *            the fields to update; null fields are left unchanged
	 * @return the updated product
	 */
	public Product editProduct(String id, EditCatalogRequest req) throws StripeException {
		Product resource = Product.retrieve(id);

		ProductUpdateParams.Builder updateBuilder = ProductUpdateParams.builder();
		if (req.getName() != null)
			updateBuilder.setName(req.getName());
		if (req.getDescription() != null)
			updateBuilder.setDescription(req.getDescription());
		if (req.getImageUrls() != null)
			updateBuilder.addAllImage(req.getImageUrls());

		String oldPriceId = null;
		if (req.getUnitAmount() != null) {
			oldPriceId = resource.getDefaultPrice();
			String currency = req.getCurrency() != null ? req.getCurrency().toLowerCase() : "cad";
			Price newPrice = Price.create(PriceCreateParams.builder().setProduct(id)
					.setUnitAmount(req.getUnitAmount() * DOLLAR).setCurrency(currency).build());
			updateBuilder.setDefaultPrice(newPrice.getId());
		}

		// Apply the product update (which switches the default price over
		// to the new one) before touching the old price - Stripe refuses to
		// archive a price that's still the product's active default.
		Product updated = resource.update(updateBuilder.build());

		if (oldPriceId != null) {
			Price.retrieve(oldPriceId).update(PriceUpdateParams.builder().setActive(false).build());
		}

		return updated;
	}

	/**
	 * This is intended for managing seed data.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 * @return a list of ids that can be used to populate seed data.
	 */
	public ProductCollection getAllProducts() throws StripeException {
		ProductListParams productListParams = ProductListParams.builder().setLimit(PAGE_SIZE).build();
		return Product.list(productListParams);
	}

	/**
	 * This is intended for managing seed data.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 * @return a list of ids that can be used to populate seed data.
	 */
	public Session getCheckoutSession(String sessionId) throws StripeException {
		return Session.retrieve(sessionId);
	}

	/**
	 * This is the handler for complted checkout events.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	public void handleCompletedCheckoutEvent(Session session) {
		orderService.applyCompletedCheckout(session);
	}

	/**
	 * This is the handler for expired checkout events.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	public void handleExpiredCheckoutEvent(Session session) {
		orderService.applyExpiredCheckout(session.getId());
	}

	/**
	 * This is the handler for failed checkout events.
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	public void handleFailedCheckoutEvent(Session session) {
		orderService.applyFailedCheckout(session.getId());
	}

	/**
	 * This is the handler for successful checkout events. creates a shipping label
	 * and genereates the pdf and adds it to the shipping table url for the
	 * dashboard view
	 *
	 * @author William Ewanchuk https://github.com/ewanchukwilliam
	 */
	public void handleSuccessCheckoutEvent(Session deserializeSession) {
		orderService.applySuccessfulCheckout(deserializeSession);
		// FIX: Shitty blob storage implementation is shitty. fix it.
	}
}
