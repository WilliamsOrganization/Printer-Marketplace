package com.ecommerce.backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.backend.dto.AddCartItemRequest;
import com.ecommerce.backend.dto.AddCartItemResponse;
import com.ecommerce.backend.dto.InventoryItemFieldSelection;
import com.ecommerce.backend.entity.Cart;
import com.ecommerce.backend.entity.CartItem;
import com.ecommerce.backend.entity.CartItemField;
import com.ecommerce.backend.entity.CartItemFieldChecklist;
import com.ecommerce.backend.entity.CartItemFieldOptionsDropdown;
import com.ecommerce.backend.entity.CartItemFieldOptionsTextInput;
import com.ecommerce.backend.entity.CartItemFieldRadioGroup;
import com.ecommerce.backend.entity.CartItemFieldTextInput;
import com.ecommerce.backend.entity.CartItemFieldThreeMFColorPicker;
import com.ecommerce.backend.entity.CartItemFieldThreeMFRegion;
import com.ecommerce.backend.entity.InventoryItem;
import com.ecommerce.backend.entity.InventoryItemField;
import com.ecommerce.backend.entity.InventoryItemFieldChecklist;
import com.ecommerce.backend.entity.InventoryItemFieldOptions;
import com.ecommerce.backend.entity.InventoryItemFieldOptionsThreeMFColorRegion;
import com.ecommerce.backend.entity.InventoryItemFieldRadioGroup;
import com.ecommerce.backend.entity.InventoryItemFieldTextInput;
import com.ecommerce.backend.entity.InventoryItemFieldThreeMFColorPicker;
import com.ecommerce.backend.entity.InventoryItemFieldThreeMFRegion;
import com.ecommerce.backend.entity.Sessions;
import com.ecommerce.backend.entity.Users;
import com.ecommerce.backend.repository.CartItemRepository;
import com.ecommerce.backend.repository.CartRepository;
import com.ecommerce.backend.repository.InventoryItemFieldOptionsRepository;
import com.ecommerce.backend.repository.InventoryItemFieldRepository;
import com.ecommerce.backend.repository.InventoryItemRepository;
import com.ecommerce.backend.repository.SessionRepository;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

/**
 * CartService
 */
@Service
@RequiredArgsConstructor
public class CartService {
	/**
	 * Matches the default length of CartItemFieldOptionsTextInput.text.
	 */
	private static final int MAX_TEXT_INPUT_LENGTH = 255;

	/**
	 * Builds a key that is identical for identical selections, regardless of the
	 * order they were sent in.
	 */
	private static String configurationKey(List<InventoryItemFieldSelection> selections) {
		List<String> parts = new ArrayList<>();
		for (InventoryItemFieldSelection selection : selections) {
			List<Long> ids = new ArrayList<>(selection.optionIds());
			ids.sort(null);
			String part = selection.fieldId() + ":" + ids;
			// Different text is a different configuration, so it gets its own cart line
			if (selection.texts() != null && !selection.texts().isEmpty())
				part += ":" + new TreeMap<>(selection.texts());
			parts.add(part);
		}
		parts.sort(null);
		return String.join(";", parts);
	}

	private final UserService userService;
	private final SessionRepository sessionRepository;
	private final CartRepository cartRepository;
	private final CartItemRepository cartItemRepository;
	private final InventoryItemRepository inventoryItemRepository;
	private final InventoryItemFieldRepository inventoryItemFieldRepository;

	private final InventoryItemFieldOptionsRepository inventoryItemFieldOptionsRepository;

	/**
	 * createCartItem creates a new cart item
	 *
	 * @param cartItemRequest
	 * @return
	 */
	public AddCartItemResponse createCartItem(AddCartItemRequest cartItemRequest, Users user, Cart cart) {
		InventoryItem inventoryItem = inventoryItemRepository.findById(cartItemRequest.itemId()).orElseThrow();
		Sessions session = sessionRepository.findByUser(user).orElseThrow();

		List<InventoryItemFieldSelection> selections = cartItemRequest.inventoryFieldItemSelections() == null
				? List.of()
				: cartItemRequest.inventoryFieldItemSelections();

		List<CartItemField> fieldSelections = validateFieldSelections(selections, inventoryItem);
		String key = configurationKey(selections);

		Optional<CartItem> existing = cartItemRepository.findByCartAndItemAndConfigurationKey(cart, inventoryItem, key);
		if (existing.isPresent()) {
			CartItem cartItem = existing.get();
			cartItem.setQuantity(cartItem.getQuantity() + cartItemRequest.quantity());
			return new AddCartItemResponse(cartItemRepository.save(cartItem), session.getToken());
		}

		CartItem cartItem = CartItem.builder().item(inventoryItem).quantity(cartItemRequest.quantity())
				.cartItemFields(fieldSelections).configurationKey(key).cart(cart).build();
		return new AddCartItemResponse(cartItemRepository.save(cartItem), session.getToken());
	}

	/**
	 * deleteCartItem deletes a cart item
	 *
	 * @param id
	 */
	@Transactional
	public void deleteCartItem(Long id) {
		Cart cart = cartRepository.findByUser(userService.getUserFromSession()).orElseThrow();
		cartItemRepository.deleteByIdAndCart(id, cart);
	}

	private List<InventoryItemFieldOptions> findSelectedOptions(InventoryItemFieldSelection field,
			InventoryItemField inventoryItemField) {
		return inventoryItemFieldOptionsRepository.findByIdInAndInventoryItemField(field.optionIds(),
				inventoryItemField);
	}

	/**
	 * finds a cart for a given user if exists
	 *
	 * @Cart
	 *
	 */
	public Cart getCart(Users user) {
		return cartRepository.findByUser(user).orElseGet(() -> {
			Cart newCart = Cart.builder().user(user).build();
			return cartRepository.save(newCart);
		});
	}

	private void getCartChecklistOptions(List<CartItemField> fieldSelections, InventoryItemFieldSelection field,
			List<InventoryItemFieldOptions> selected, InventoryItemFieldChecklist checklist) {
		if (field.optionIds().isEmpty())
			throw new IllegalArgumentException("Checklist needs at least one option");
		if (selected.size() != field.optionIds().size())
			throw new IllegalArgumentException("Invalid option for " + checklist.getLabel());
		List<CartItemFieldOptionsDropdown> cartChecklistOptions = new ArrayList<>();
		for (InventoryItemFieldOptions option : selected) {
			cartChecklistOptions.add(CartItemFieldOptionsDropdown.from(option));
		}
		fieldSelections.add(CartItemFieldChecklist.builder().label(checklist.getLabel())
				.description(checklist.getDescription()).options(cartChecklistOptions).build());
	}

	/**
	 * getCartItems returns the cart items for the current user
	 *
	 * @return
	 */
	public Cart getCartItems() {
		return getCart(userService.getUserFromSession());
	}

	private void getCartRadioOption(List<CartItemField> fieldSelections, InventoryItemFieldSelection field,
			List<InventoryItemFieldOptions> selected, InventoryItemFieldRadioGroup radioGroup) {
		if (field.optionIds().size() != 1)
			throw new IllegalArgumentException("Radio group needs exactly one option");
		if (selected.size() != field.optionIds().size())
			throw new IllegalArgumentException("Invalid option for " + radioGroup.getLabel());
		List<CartItemFieldOptionsDropdown> cartRadioOption = new ArrayList<>();
		for (InventoryItemFieldOptions option : selected) {
			cartRadioOption.add(CartItemFieldOptionsDropdown.from(option));
		}
		fieldSelections.add(CartItemFieldRadioGroup.builder().label(radioGroup.getLabel())
				.description(radioGroup.getDescription()).options(cartRadioOption).build());
	}

	private void getCartTextInputOptions(List<CartItemField> fieldSelections, InventoryItemFieldSelection field,
			List<InventoryItemFieldOptions> selected, InventoryItemFieldTextInput textInput) {
		if (field.optionIds().isEmpty())
			throw new IllegalArgumentException("Text input needs at least one option");
		if (selected.size() != field.optionIds().size())
			throw new IllegalArgumentException("Invalid option for " + textInput.getLabel());
		Map<Long, String> texts = field.texts() == null ? Map.of() : field.texts();
		List<CartItemFieldOptionsTextInput> cartTextOptions = new ArrayList<>();
		for (InventoryItemFieldOptions option : selected) {
			String text = texts.getOrDefault(option.getId(), "").strip();
			if (text.isEmpty())
				throw new IllegalArgumentException(option.getLabel() + " needs text");
			if (text.length() > MAX_TEXT_INPUT_LENGTH)
				throw new IllegalArgumentException(
						option.getLabel() + " must be at most " + MAX_TEXT_INPUT_LENGTH + " characters");
			cartTextOptions.add(CartItemFieldOptionsTextInput.from(option, text));
		}
		fieldSelections.add(CartItemFieldTextInput.builder().label(textInput.getLabel())
				.description(textInput.getDescription()).options(cartTextOptions).build());
	}

	private void getCartThreeMFRegionOptions(List<CartItemField> fieldSelections, InventoryItemFieldSelection field,
			InventoryItemFieldThreeMFColorPicker colorPicker) {
		Set<Long> optionIds = new HashSet<>(field.optionIds());
		if (optionIds.size() != field.optionIds().size())
			throw new IllegalArgumentException("Duplicate option for " + colorPicker.getLabel());
		List<CartItemFieldThreeMFRegion> cartRegions = new ArrayList<>();
		for (InventoryItemFieldThreeMFRegion region : colorPicker.getRegions()) {
			List<InventoryItemFieldOptionsThreeMFColorRegion> chosen = region.getOptions().stream()
					.filter(option -> optionIds.contains(option.getId())).toList();
			if (chosen.isEmpty())
				throw new IllegalArgumentException(region.getName() + " needs a color");
			if (chosen.size() > 1)
				throw new IllegalArgumentException(region.getName() + " has more than one color selected");
			cartRegions.add(CartItemFieldThreeMFRegion.from(region, chosen.get(0)));
		}
		// Every region matched exactly one id, so any leftover id belongs to no region
		if (cartRegions.size() != optionIds.size())
			throw new IllegalArgumentException("Invalid option for " + colorPicker.getLabel());
		fieldSelections.add(CartItemFieldThreeMFColorPicker.from(colorPicker, cartRegions));
	}

	/**
	 * Throws if the same field appears more than once in the selections.
	 */
	private void rejectDuplicateFields(List<InventoryItemFieldSelection> selections) {
		Set<Long> seenFieldIds = new HashSet<>();
		for (InventoryItemFieldSelection selection : selections) {
			if (!seenFieldIds.add(selection.fieldId())) {
				throw new IllegalArgumentException("Field " + selection.fieldId() + " submitted more than once");
			}
		}
	}

	/**
	 * Throws if a radio group or color picker on the item has no selection.
	 * Checklists and text inputs are optional, matching isFieldRequired on the
	 * frontend.
	 */
	private void requireMandatoryFields(List<InventoryItemFieldSelection> selections, InventoryItem inventoryItem) {
		if (inventoryItem.getFields() == null)
			return;
		Set<Long> submittedFieldIds = new HashSet<>();
		for (InventoryItemFieldSelection selection : selections) {
			submittedFieldIds.add(selection.fieldId());
		}
		for (InventoryItemField field : inventoryItem.getFields()) {
			boolean required = !(field instanceof InventoryItemFieldChecklist)
					&& !(field instanceof InventoryItemFieldTextInput);
			if (required && !submittedFieldIds.contains(field.getId())) {
				throw new IllegalArgumentException(field.getLabel() + " must be selected");
			}
		}
	}

	/**
	 * if cart item exists, update quantity
	 *
	 * @param id
	 * @param quantity
	 * @return
	 */
	public CartItem updateCartItemQuantity(Long id, Integer quantity) {
		CartItem cartItem = cartItemRepository.findById(id).orElseThrow();
		cartItem.setQuantity(quantity);
		return cartItemRepository.save(cartItem);
	}

	private List<CartItemField> validateFieldSelections(List<InventoryItemFieldSelection> inventoryFieldItemSelections,
			InventoryItem inventoryItem) {
		List<CartItemField> fieldSelections = new ArrayList<>();
		rejectDuplicateFields(inventoryFieldItemSelections);
		for (InventoryItemFieldSelection field : inventoryFieldItemSelections) {
			InventoryItemField inventoryItemField = inventoryItemFieldRepository
					.findByIdAndInventoryItem(field.fieldId(), inventoryItem)
					.orElseThrow(() -> new IllegalArgumentException(
							"Field " + field.fieldId() + " does not exist on this item"));
			switch (inventoryItemField) {
				case InventoryItemFieldRadioGroup radioGroup :
					getCartRadioOption(fieldSelections, field, findSelectedOptions(field, radioGroup), radioGroup);
					break;
				case InventoryItemFieldChecklist checklist :
					getCartChecklistOptions(fieldSelections, field, findSelectedOptions(field, checklist), checklist);
					break;
				case InventoryItemFieldTextInput textInput :
					getCartTextInputOptions(fieldSelections, field, findSelectedOptions(field, textInput), textInput);
					break;
				// 3MF options hang off regions rather than the field, so they resolve through it
				case InventoryItemFieldThreeMFColorPicker threeMFColorPicker :
					getCartThreeMFRegionOptions(fieldSelections, field, threeMFColorPicker);
					break;
				default :
					throw new IllegalArgumentException("Field " + field.fieldId() + " is not a valid field type");
			}
		}
		requireMandatoryFields(inventoryFieldItemSelections, inventoryItem);
		return fieldSelections;
	}

	@Transactional
    public void clearCartforUser(@NonNull Users user) {
		Cart cart = cartRepository.findByUser(user).orElseThrow();
		cartItemRepository.deleteByCart(cart);
    }
}
