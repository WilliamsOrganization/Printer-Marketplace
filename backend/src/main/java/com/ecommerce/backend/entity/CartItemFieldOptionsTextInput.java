package com.ecommerce.backend.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * CartItemFieldOptionsTextInput is the text a customer entered for a
 * text_input CartItemField, along with the option's label and price.
 *
 * @author William Ewanchuk https://github.com/ewanchukwilliam
 */
@Getter
@Setter
@Entity
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DiscriminatorValue("text_input")
public class CartItemFieldOptionsTextInput extends CartItemFieldOptions {
	/**
	 * Copies an inventory text input option into the cart with the customer's
	 * text.
	 */
	public static CartItemFieldOptionsTextInput from(InventoryItemFieldOptions option, String text) {
		return builder().label(option.getLabel()).price(option.getPrice()).text(text).build();
	}

	private String text;
}
