import { AnalyticsView } from "@/components/ui/custom/analytics-view"
import { ChartAreaInteractive } from "@/components/ui/custom/chart-area-interactive"
import { InventoryOverview } from "@/components/ui/custom/dashboard-overview"

export default function AnalyticsPage() {
	return (
		<>
			<InventoryOverview />
			<div className="px-4 lg:px-6">
				<ChartAreaInteractive />
			</div>

			<AnalyticsView />
		</>
	)
}
