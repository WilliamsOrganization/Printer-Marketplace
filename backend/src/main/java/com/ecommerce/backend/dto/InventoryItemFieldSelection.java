package com.ecommerce.backend.dto;

import java.util.List;
import java.util.Map;

/**
 * InventoryItemFieldSelection is one configured field sent when adding a cart
 * item. texts maps option id to the text the customer entered and is only used
 * by text_input fields.
 */
public record InventoryItemFieldSelection(Long fieldId, List<Long> optionIds, Map<Long, String> texts) {
};
