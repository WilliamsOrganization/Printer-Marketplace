package com.ecommerce.backend.entity;

import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.validation.constraints.NotNull;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * CartItemFieldTextInput holds the option and text a customer entered for a
 * text_input field on an item in their cart.
 *
 * @author William Ewanchuk https://github.com/ewanchukwilliam
 */
@Getter
@Setter
@Entity
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DiscriminatorValue("text_input")
public class CartItemFieldTextInput extends CartItemField {

	@ManyToMany(cascade = CascadeType.ALL)
	@JoinTable(name = "cart_item_field_options_text_input", joinColumns = @JoinColumn(name = "text_input_id"), inverseJoinColumns = @JoinColumn(name = "options_id"))
	@NonNull
	@NotNull
	private List<CartItemFieldOptionsTextInput> options;

	/**
	 * Returns the selected options for this field.
	 */
	public List<CartItemFieldOptionsTextInput> getOptions() {
		return options;
	}

	/**
	 * Includes the entered text, e.g. "Engraving: Front (Happy Birthday)".
	 */
	@Override
	public String describe() {
		List<String> parts = options.stream().map(option -> option.getLabel() + " (" + option.getText() + ")")
				.toList();
		return getLabel() + ": " + String.join(", ", parts);
	}
}
