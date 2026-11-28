package com.ecommerce.backend.entity;

import java.util.ArrayList;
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
 * OrderItemFieldTextInput is the option and text a customer entered for a
 * text_input field on an ordered item.
 *
 * @author William Ewanchuk https://github.com/ewanchukwilliam
 */
@Getter
@Setter
@Entity
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DiscriminatorValue("text_input")
public class OrderItemFieldTextInput extends OrderItemField {

	/**
	 * Copies a cart text input and its entered text into the order.
	 */
	public static OrderItemFieldTextInput from(CartItemFieldTextInput source) {
		List<OrderItemFieldOptionsTextInput> options = new ArrayList<>();
		for (CartItemFieldOptionsTextInput option : source.getOptions()) {
			options.add(OrderItemFieldOptionsTextInput.from(option));
		}
		return builder().label(source.getLabel()).description(source.getDescription()).options(options).build();
	}

	@ManyToMany(cascade = CascadeType.ALL)
	@JoinTable(name = "order_item_field_options_text_input", joinColumns = @JoinColumn(name = "text_input_id"), inverseJoinColumns = @JoinColumn(name = "options_id"))
	@NonNull
	@NotNull
	private List<OrderItemFieldOptionsTextInput> options;

	/**
	 * Returns the options for this field.
	 */
	public List<OrderItemFieldOptionsTextInput> getOptions() {
		return options;
	}
}
