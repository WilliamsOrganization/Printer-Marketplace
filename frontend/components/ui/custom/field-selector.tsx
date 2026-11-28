import { InventoryItemField } from "@/lib/types";
import { FieldRadioGroup } from "./field-radio-group";
import { FieldChecklist } from "./field-checklist";
import { FieldColorPicker } from "./field-color-picker";
import { FieldTextInput } from "./field-text-input";

export function FieldSelector({
	field,
	selected,
	onChange,
	optionTexts = {},
	onTextChange,
	onColorSelected,
}: {
	field: InventoryItemField;
	selected: Set<number>;
	onChange: (next: Set<number>) => void;
	optionTexts?: Record<number, string>;
	onTextChange?: (optionId: number, text: string) => void;
	onColorSelected?: () => void;
}) {
	if (field.field_type === "radio_group") {
		return <FieldRadioGroup field={field} selected={selected} onChange={onChange} />;
	}

	if (field.field_type === "checklist") {
		return <FieldChecklist field={field} selected={selected} onChange={onChange} />;
	}

	if (field.field_type === "text_input") {
		return (
			<FieldTextInput
				field={field}
				selected={selected}
				onChange={onChange}
				texts={optionTexts}
				onTextChange={(optionId, text) => onTextChange?.(optionId, text)}
			/>
		);
	}

	if (field.field_type === "three_mf_color_picker") {
		return (
			<FieldColorPicker
				field={{ ...field, regions: field.regions ?? [] }}
				selected={selected}
				onChange={(next) => {
					onChange(next);
					onColorSelected?.();
				}}
			/>
		);
	}

	return null;
}
