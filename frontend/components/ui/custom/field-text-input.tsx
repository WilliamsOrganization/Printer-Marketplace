import { useState } from "react";
import { InventoryItemField } from "@/lib/types";
import { Input } from "../input";
import { Label } from "../label";

/**
 * Renders each text_input option as a text box. The box starts with the
 * option's default text, showing the placeholder as ghost text while empty.
 * An option counts as selected while its box has text in it; options with
 * default text are pre-selected by the product card.
 */
export function FieldTextInput({
	field,
	selected,
	onChange,
}: {
	field: InventoryItemField;
	selected: Set<number>;
	onChange: (next: Set<number>) => void;
}) {
	const [texts, setTexts] = useState<Record<number, string>>(() =>
		Object.fromEntries(field.options.map((opt) => [opt.id, opt.text ?? ""])),
	);

	const formatPrice = (price: number) =>
		price > 0 ? ` (+$${price.toFixed(2)})` : "";

	const updateText = (id: number, value: string) => {
		setTexts((prev) => ({ ...prev, [id]: value }));
		const next = new Set(selected);
		if (value.trim().length > 0) next.add(id);
		else next.delete(id);
		onChange(next);
	};

	return (
		<div className="flex flex-col gap-2">
			<Label className="text-sm font-medium">{field.label}</Label>
			{field.description && (
				<p className="text-xs text-muted-foreground">{field.description}</p>
			)}
			{field.options.map((opt) => (
				<div key={opt.id} className="flex flex-col gap-1">
					<Label htmlFor={`opt-${opt.id}`} className="text-sm font-normal">
						{opt.label}{formatPrice(opt.price)}
					</Label>
					<Input
						id={`opt-${opt.id}`}
						placeholder={opt.placeholder ?? ""}
						value={texts[opt.id] ?? ""}
						onChange={(e) => updateText(opt.id, e.target.value)}
					/>
				</div>
			))}
		</div>
	);
}
