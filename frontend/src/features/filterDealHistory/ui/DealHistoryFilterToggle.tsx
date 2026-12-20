"use client";

import {
	AccordionContent,
	AccordionHeader,
	AccordionItem,
	AccordionRoot,
	AccordionTrigger,
	ActionButton,
	BottomSheetBackdrop,
	BottomSheetBody,
	BottomSheetContent,
	BottomSheetHeader,
	BottomSheetPositioner,
	BottomSheetRoot,
	BottomSheetTitle,
	BottomSheetTrigger,
} from "@seed-design/react";
import { useState } from "react";
import { dealHistoryFilterCopy } from "@/features/filterDealHistory/config/dealHistoryFilterCopy";
import { alignDealHistoryFilter } from "@/features/filterDealHistory/lib/alignDealHistoryFilter";
import { countChangedFilterItems } from "@/features/filterDealHistory/lib/countChangedFilterItems";
import { toFilterToggleLabel } from "@/features/filterDealHistory/lib/toFilterToggleLabel";
import type { DealHistoryFilter as DealHistoryFilterValue } from "@/features/filterDealHistory/model/dealHistoryFilter";
import DealHistoryFilter from "@/features/filterDealHistory/ui/DealHistoryFilter";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

type AmountKey = "amountMin" | "amountMax";
type AmountDraft = Record<AmountKey, Nullable<string>>;

const emptyAmountDraft: AmountDraft = { amountMin: null, amountMax: null };

interface DealHistoryFilterToggleProps {
	layout: ResponsiveVariant;
	filter: DealHistoryFilterValue;
	defaults: DealHistoryFilterValue;
	years: number[];
	areas: number[];
	onChange: (next: DealHistoryFilterValue) => void;
	onReset: () => void;
}

export default function DealHistoryFilterToggle({
	layout,
	filter,
	defaults,
	years,
	areas,
	onChange,
	onReset,
}: DealHistoryFilterToggleProps) {
	const [amountDraft, setAmountDraft] = useState(emptyAmountDraft);
	const [isSheetOpen, setIsSheetOpen] = useState(false);
	const label = toFilterToggleLabel(countChangedFilterItems(filter, defaults));
	const amountValues = {
		amountMin: amountDraft.amountMin ?? String(filter.amountMin ?? ""),
		amountMax: amountDraft.amountMax ?? String(filter.amountMax ?? ""),
	};

	const commitAmount = (keys: AmountKey[]) => {
		const committed = keys.filter((key) => amountDraft[key] !== null);

		if (committed.length === 0) {
			return;
		}

		let next = filter;

		for (const key of committed) {
			const draft = amountDraft[key] ?? "";

			next = alignDealHistoryFilter(
				{ ...next, [key]: draft === "" ? null : Number(draft) },
				key,
			);
		}

		setAmountDraft((previous) => {
			const rest = { ...previous };

			for (const key of committed) {
				rest[key] = null;
			}

			return rest;
		});
		onChange(next);
	};

	const handleReset = () => {
		setAmountDraft(emptyAmountDraft);
		onReset();
	};

	const handleSheetOpenChange = (open: boolean) => {
		if (!open) {
			commitAmount(["amountMin", "amountMax"]);
		}

		setIsSheetOpen(open);
	};

	const panel = (
		<DealHistoryFilter
			layout={layout}
			filter={filter}
			years={years}
			areas={areas}
			amountDraft={amountValues}
			onChange={onChange}
			onAmountDraftChange={(key, value) =>
				setAmountDraft((previous) => ({ ...previous, [key]: value }))
			}
			onAmountCommit={(key) => commitAmount([key])}
			onReset={handleReset}
		/>
	);
	const button = (
		<ActionButton variant="neutralWeak" size="small">
			{label}
		</ActionButton>
	);

	if (layout === "mobile") {
		return (
			<BottomSheetRoot open={isSheetOpen} onOpenChange={handleSheetOpenChange}>
				<BottomSheetTrigger asChild>{button}</BottomSheetTrigger>
				<BottomSheetBackdrop />
				<BottomSheetPositioner>
					<BottomSheetContent>
						<BottomSheetHeader>
							<BottomSheetTitle>
								{dealHistoryFilterCopy.sheetTitle}
							</BottomSheetTitle>
						</BottomSheetHeader>
						<BottomSheetBody>{panel}</BottomSheetBody>
					</BottomSheetContent>
				</BottomSheetPositioner>
			</BottomSheetRoot>
		);
	}

	return (
		<AccordionRoot>
			<AccordionItem value="filter">
				<AccordionHeader>
					<AccordionTrigger asChild>{button}</AccordionTrigger>
				</AccordionHeader>
				<AccordionContent>{panel}</AccordionContent>
			</AccordionItem>
		</AccordionRoot>
	);
}
