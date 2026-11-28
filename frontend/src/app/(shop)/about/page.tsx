import Image from "next/image";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/button";

const ABOUT_IMAGE = "/amy.jpg";

export default function AboutPage() {
	return (
		<div className="flex flex-col">
			<section className="px-6 py-20 md:px-10">
				{/* Two columns on md+: image left, description right. Stacks on mobile. */}
				<div className="grid w-full max-w-6xl mx-auto gap-10 md:grid-cols-2 md:gap-16 md:items-center">
					{/* Left — image */}
					<div className="relative aspect-3/4 w-full overflow-hidden rounded-2xl bg-muted">
						<Image
							src={ABOUT_IMAGE}
							alt="About Me!"
							fill
							priority
							sizes="(min-width: 768px) 50vw, 100vw"
							className="object-cover"
						/>
					</div>

					{/* Right — description */}
					<div className="flex flex-col gap-6">
						<div className="flex flex-col gap-3">
							<p className="text-xs tracking-[0.25em] uppercase text-muted-foreground">
								Our story
							</p>
							<h1 className="text-4xl font-serif leading-snug">About us</h1>
						</div>

						<div className="h-px w-full bg-border" />

						<div className="flex flex-col gap-4 text-sm text-muted-foreground leading-relaxed">
							<p>
								Every order, every &lsquo;like&rsquo;, every bit of support has meant
								the world to me, you guys!
							</p>
							<p>I love what I do: bringing your visions to life.</p>
							<p>
								Stay tuned, &rsquo;cause there&rsquo;s new stuff coming! While I travel
								abroad this winter, I&rsquo;m going to be working on new designs and
								products for y&rsquo;all.
							</p>
						</div>

						<Button asChild className="self-start">
							<Link href="/">
								Shop the collection
								<ArrowRight className="ml-2 size-4" />
							</Link>
						</Button>
					</div>
				</div>
			</section>
		</div>
	);
}
