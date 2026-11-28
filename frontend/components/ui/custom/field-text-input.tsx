import { InventoryItemField } from "@/lib/types";
import { Input } from "../input";
import { Label } from "../label";

/**
 * Renders each text_input option as a text box, showing the placeholder as
 * ghost text while empty. An option counts as selected while its box has text
 * in it. The text itself is held by the product card so it can be sent with
 * the cart item.
 */
export function FieldTextInput({
	field,
	selected,
	onChange,
	texts,
	onTextChange,
}: {
	field: InventoryItemField;
	selected: Set<number>;
	onChange: (next: Set<number>) => void;
	texts: Record<number, string>;
	onTextChange: (optionId: number, text: string) => void;
}) {
	const formatPrice = (price: number) =>
		price > 0 ? ` (+$${price.toFixed(2)})` : "";

	const updateText = (id: number, value: string) => {
		onTextChange(id, value);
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
						maxLength={255}
						value={texts[opt.id] ?? ""}
						onChange={(e) => updateText(opt.id, e.target.value)}
					/>
				</div>
			))}
		</div>
	);
}
