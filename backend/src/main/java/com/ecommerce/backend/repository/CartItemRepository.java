package com.ecommerce.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ecommerce.backend.entity.Cart;
import com.ecommerce.backend.entity.CartItem;
import com.ecommerce.backend.entity.InventoryItem;

/**
 * Data access layer for CartItem entities.
 */
public interface CartItemRepository extends JpaRepository<CartItem, Long> {
	/**
	 * Deletes a cart item by its id, scoped to the given cart.
	 * 
	 * @param id
	 *            the cart item id
	 * @param cart
	 *            the cart the item must belong to
	 */
	void deleteByIdAndCart(Long id, Cart cart);

	/**
	 * Finds all items in a cart.
	 * 
	 * @param cart
	 *            the cart
	 * @return the cart's items
	 */
	List<CartItem> findByCart(Cart cart);

	/**
	 * Finds the cart item for a given cart, inventory item and configuration.
	 * 
	 * @param cart
	 *            the cart
	 * @param inventoryItem
	 *            the inventory item
	 * @param configurationKey
	 *            the canonical form of the selected options
	 * @return the cart item, if this exact configuration is already in the cart
	 */
	Optional<CartItem> findByCartAndItemAndConfigurationKey(Cart cart, InventoryItem inventoryItem,
			String configurationKey);

	
	/**
	 * Deletes cart items by cart
	 */
	void deleteByCart(Cart cart);
}
