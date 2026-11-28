package com.ecommerce.backend.entity;

import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotNull;

import com.fasterxml.jackson.annotation.JsonManagedReference;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * InventoryItemFieldTextInput is a field where the customer picks an option and
 * enters their own text for it, such as an engraving.
 *
 * @author William Ewanchuk https://github.com/ewanchukwilliam
 */
@Getter
@Setter
@Entity
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DiscriminatorValue("text_input")
public class InventoryItemFieldTextInput extends InventoryItemField {

	@OneToMany(mappedBy = "inventoryItemField", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@NonNull
	@NotNull
	private List<InventoryItemFieldOptionsTextInput> options;

	/**
	 * Returns the options for this field.
	 */
	public List<InventoryItemFieldOptionsTextInput> getOptions() {
		return options;
	}
}
