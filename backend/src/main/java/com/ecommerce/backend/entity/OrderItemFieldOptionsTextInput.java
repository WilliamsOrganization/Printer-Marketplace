package com.ecommerce.backend.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * OrderItemFieldOptionsTextInput is the text a customer entered for a
 * text_input OrderItemField, along with the option's label and price.
 *
 * @author William Ewanchuk https://github.com/ewanchukwilliam
 */
@Getter
@Setter
@Entity
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DiscriminatorValue("text_input")
public class OrderItemFieldOptionsTextInput extends OrderItemFieldOptions {

	/**
	 * Copies a cart text option into the order, keeping the price the customer
	 * was charged.
	 */
	public static OrderItemFieldOptionsTextInput from(CartItemFieldOptionsTextInput source) {
		return builder().label(source.getLabel()).price(source.getPrice()).text(source.getText()).build();
	}

	private String text;
}
