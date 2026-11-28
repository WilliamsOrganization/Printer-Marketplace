import { SectionCards } from "@/components/ui/custom/section-cards"

/**
 * Stat cards + sessions chart shared between the dashboard home page and
 * the analytics page, so both stay in sync with a single component instead
 * of two copies drifting apart.
 */
export function InventoryOverview() {
  return (
    <>
      <SectionCards />
    </>
  )
}
