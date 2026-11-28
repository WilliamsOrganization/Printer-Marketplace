"use client";
// TODO **PRIORITY** product pages cannot be indexed if they arent wrapped inside a server component at runtime 
// remove "use client" -> "user server"
import { Card, CardContent, CardFooter } from "../card";
import Image from "next/image";
import { AddToCartButton } from "./add-to-cart-button";
import { InventoryItem } from "@/lib/types";
import { AnimatePresence, motion } from "framer-motion";
import { Button } from "../button";
import { useEffect, useState } from "react";
import { ProductCarousel } from "./product-carousel";
import { X } from "lucide-react";
import { cn } from "@/lib/utils";
import { FieldSelector } from "./field-selector";

const MotionCard = motion(Card);

function ProductCard({
	products,
	cardClassName,
}: {
	products: InventoryItem[];
	/** Overrides the default responsive card widths (e.g. for a single-item preview in a narrow container). */
	cardClassName?: string;
}) {
	const [selected, setSelected] = useState<InventoryItem | null>(null);
	// Track chosen options per field: fieldId -> set of selected option ids
	const [fieldSelections, setFieldSelections] = useState<Record<number, Set<number>>>({});
	// Text entered for text_input options: optionId -> text
	const [optionTexts, setOptionTexts] = useState<Record<number, string>>({});
	const [showPreview, setShowPreview] = useState(false);

	// Reset selections when a different product is opened
	useEffect(() => {
		if (selected?.fields?.length) {
			const initial: Record<number, Set<number>> = {};
			const initialTexts: Record<number, string> = {};
			for (const f of selected.fields) {
				initial[f.id] = new Set();
				if (f.field_type !== "text_input") continue;
				// Text inputs start with their default text, and are selected if it isn't empty
				for (const opt of f.options) {
					initialTexts[opt.id] = opt.text ?? "";
					if (initialTexts[opt.id].trim().length > 0) initial[f.id].add(opt.id);
				}
			}
			setFieldSelections(initial);
			setOptionTexts(initialTexts);
		} else {
			setFieldSelections({});
			setOptionTexts({});
		}
		setShowPreview(false);
	}, [selected]);

	useEffect(() => {
		const handleKeyDown = (e: KeyboardEvent) => {
			if (e.key === "Escape") setSelected(null);
		};
		window.addEventListener("keydown", handleKeyDown);
		return () => window.removeEventListener("keydown", handleKeyDown);
	}, []);

	return (
		<>
			{/* Flex-wrap instead of grid so a partial last row is centered.
			    Card widths mimic 2/3/4 columns: (100% - gaps) / cols, gap-4 = 1rem. */}
			<div className="flex flex-wrap justify-center gap-4">
				{products.map((product, i) => (
					<MotionCard
						key={product.id}
						layoutId={`card-${product.id}`}
						className={cn(
							"group overflow-hidden flex flex-col p-0 py-0 gap-0 hover:shadow-lg transition-shadow duration-200",
							"w-[calc((100%-1rem)/2)] sm:w-[calc((100%-2rem)/3)] lg:w-[calc((100%-3rem)/4)]",
							cardClassName,
						)}
					>
						{/* Image — clicking opens modal */}
						<CardContent
							className="p-0 cursor-pointer"
							onClick={() => setSelected(product)}
						>
							<motion.div
								layoutId={`image-${product.id}`}
								className="relative aspect-square bg-muted overflow-hidden"
							>
								<Image
									src={product.imageUrls?.[0] || `/stock-${i + 1}.jpg`}
									alt={product.itemTitle}
									fill
									className="object-cover group-hover:scale-105 transition-transform duration-300"
								/>
								{/* Hover overlay */}
								<div className="absolute inset-0 bg-black/0 group-hover:bg-black/25 transition-colors duration-300 flex items-end justify-center pb-4">
									<span className="font-serif italic text-white text-sm bg-black/40 backdrop-blur-sm px-4 py-1.5 translate-y-2 opacity-0 group-hover:translate-y-0 group-hover:opacity-100 transition-all duration-300">
										View details
									</span>
								</div>
							</motion.div>
						</CardContent>

						<CardFooter className="flex flex-col items-start gap-3 p-4">
							<div className="w-full">
								<div className="flex items-start justify-between gap-2">
									<motion.p
										layoutId={`title-${product.id}`}
										className="font-serif leading-snug line-clamp-1"
									>
										{product.itemTitle}
									</motion.p>
									<p className="text-sm shrink-0 tabular-nums text-muted-foreground">
										${product.itemCost.toFixed(2)}
									</p>
								</div>
							</div>
							<AddToCartButton item={product} quantity={1} onCustomize={() => setSelected(product)} />
						</CardFooter>
					</MotionCard>
				))}
			</div>

			<AnimatePresence>
				{selected && (
					<>
						{/* Backdrop - above the sticky site header (z-30) so it dims it
						    too and clicking anywhere closes the modal */}
						<motion.div
							className="fixed inset-0 bg-black/50 backdrop-blur-sm z-40"
							initial={{ opacity: 0 }}
							animate={{ opacity: 1 }}
							exit={{ opacity: 0 }}
							onClick={() => setSelected(null)}
						/>

						{/* Expanded card */}
						<motion.div
							layoutId={`card-${selected.id}`}
							className="fixed top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 z-50 bg-background rounded-2xl shadow-2xl overflow-hidden w-[85vw] max-w-[95vw] max-h-[90dvh] flex flex-col md:flex-row"
						>
							{/* Close button */}
							<Button
								size="icon"
								variant="ghost"
								className="absolute top-3 right-3 z-10 rounded-full bg-background/80 backdrop-blur-sm hover:bg-muted"
								onClick={() => setSelected(null)}
							>
								<X className="size-4" />
							</Button>

							{/* Left — Carousel. Stacks on top below md; capped height so the
							    square image doesn't fill a phone screen (center-cropped). */}
							<div className="relative w-full shrink-0 md:w-1/2 bg-muted self-stretch flex items-center justify-center overflow-hidden max-h-[38dvh] md:max-h-none md:min-h-[min(42.5vw,90dvh)]">
								<ProductCarousel product={selected} layoutId={`image-${selected.id}`} fieldSelections={fieldSelections} showPreview={showPreview} onShowPreviewChange={setShowPreview} />
							</div>

							{/* Right — Product info. Title + price + CTA stay fixed;
							    only the description scrolls. */}
							<div className="flex flex-col flex-1 min-h-0 p-6 md:p-8">
								{/* Title */}
								<div className="shrink-0 flex flex-col gap-2 mb-2 pr-10">
									<motion.h2
										layoutId={`title-${selected.id}`}
										className="text-3xl font-serif leading-tight"
									>
										{selected.itemTitle}
									</motion.h2>
								</div>

								{/* Price */}
								<div className="shrink-0 flex items-baseline gap-1.5 my-5">
									<span className="text-3xl font-serif">
										${selected.itemCost.toFixed(2)}
									</span>
									<span className="text-xs tracking-wide text-muted-foreground uppercase">
										CAD
									</span>
								</div>

								<div className="shrink-0 w-full h-px bg-border mb-5" />

								{/* Description + fields — scrollable region */}
								<motion.div
									initial={{ opacity: 0, y: 8 }}
									animate={{ opacity: 1, y: 0 }}
									exit={{ opacity: 0, y: 8 }}
									className="flex-1 min-h-0 overflow-y-auto"
								>
									<p className="text-sm text-muted-foreground leading-relaxed">
										{selected.itemDescription}
									</p>

									{/* Field selectors */}
									{selected.fields && selected.fields.length > 0 && (
										<div className="mt-5 flex flex-col gap-5">
											{selected.fields.map((field) => (
												<FieldSelector
													key={field.id}
													field={field}
													selected={fieldSelections[field.id] ?? new Set()}
													onChange={(next) =>
														setFieldSelections((prev) => ({
															...prev,
															[field.id]: next,
														}))
													}
													optionTexts={optionTexts}
													onTextChange={(optionId, text) =>
														setOptionTexts((prev) => ({ ...prev, [optionId]: text }))
													}
													onColorSelected={() => setShowPreview(true)}
												/>
											))}
										</div>
									)}
								</motion.div>

								{/* CTA */}
								<div className="shrink-0 mt-6 pt-4 border-t">
									<AddToCartButton item={selected} quantity={1} fieldSelections={fieldSelections} optionTexts={optionTexts} />
								</div>
							</div>
						</motion.div>
					</>
				)}
			</AnimatePresence>
		</>
	);
}

export default ProductCard;
