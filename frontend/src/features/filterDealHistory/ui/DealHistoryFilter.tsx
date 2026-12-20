"use client";

import {
	ActionButton,
	CheckboxHiddenInput,
	ChipLabel,
	ChipToggle,
	FieldsetHeader,
	FieldsetLabel,
	FieldsetRoot,
	HStack,
	VStack,
} from "@seed-design/react";
import { useId } from "react";
import { buildingDealCopy } from "@/entities/building/config/buildingDealCopy";
import { dealHistoryFilterCopy } from "@/features/filterDealHistory/config/dealHistoryFilterCopy";
import { dealHistoryFilterStyles } from "@/features/filterDealHistory/config/dealHistoryFilterStyles";
import { alignDealHistoryFilter } from "@/features/filterDealHistory/lib/alignDealHistoryFilter";
import {
	allAreasValue,
	toNextAreas,
} from "@/features/filterDealHistory/lib/toNextAreas";
import {
	type DealHistoryFilter as DealHistoryFilterValue,
	dealHistoryTypes,
} from "@/features/filterDealHistory/model/dealHistoryFilter";
import DealHistoryAmountInput from "@/features/filterDealHistory/ui/DealHistoryAmountInput";
import DealHistorySelect from "@/features/filterDealHistory/ui/DealHistorySelect";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

const months = Array.from({ length: 12 }, (_, index) => index + 1);

interface DealHistoryFilterProps {
	layout: ResponsiveVariant;
	filter: DealHistoryFilterValue;
	years: number[];
	areas: number[];
	amountDraft: { amountMin: string; amountMax: string };
	onChange: (next: DealHistoryFilterValue) => void;
	onAmountDraftChange: (key: "amountMin" | "amountMax", value: string) => void;
	onAmountCommit: (key: "amountMin" | "amountMax") => void;
	onReset: () => void;
}

export default function DealHistoryFilter({
	layout,
	filter,
	years,
	areas,
	amountDraft,
	onChange,
	onAmountDraftChange,
	onAmountCommit,
	onReset,
}: DealHistoryFilterProps) {
	const style = dealHistoryFilterStyles[layout];
	const { fields } = dealHistoryFilterCopy;
	const periodLabelId = useId();
	const typeLabelId = useId();
	const areaLabelId = useId();
	const amountLabelId = useId();
	const yearItems = years.map((year) => ({
		value: String(year),
		label: `${year}${dealHistoryFilterCopy.yearSuffix}`,
	}));
	const monthItems = months.map((month) => ({
		value: String(month),
		label: `${month}${dealHistoryFilterCopy.monthSuffix}`,
	}));
	const areaItems = [
		{ value: allAreasValue, label: dealHistoryFilterCopy.allAreas },
		...areas.map((area) => ({
			value: String(area),
			label: `${area}${buildingDealCopy.areaUnit}`,
		})),
	];
	const areaValue =
		filter.areas.length === 0 ? [allAreasValue] : filter.areas.map(String);

	const handlePeriodChange = (
		key: "from" | "to",
		part: keyof YearMonth,
		[value]: string[],
	) => {
		if (value === undefined) {
			return;
		}

		onChange(
			alignDealHistoryFilter(
				{ ...filter, [key]: { ...filter[key], [part]: Number(value) } },
				key,
			),
		);
	};

	const handleTypeChange = (type: (typeof dealHistoryTypes)[number]) => {
		const types = dealHistoryTypes.filter((candidate) => {
			if (candidate === type) {
				return !filter.types.includes(candidate);
			}

			return filter.types.includes(candidate);
		});

		onChange({ ...filter, types });
	};

	return (
		<VStack {...style.panel}>
			<FieldsetRoot aria-labelledby={periodLabelId}>
				<FieldsetHeader>
					<FieldsetLabel id={periodLabelId}>{fields.period}</FieldsetLabel>
				</FieldsetHeader>
				<VStack {...style.periodContent}>
					<HStack {...style.periodGroup}>
						<DealHistorySelect
							labelId={periodLabelId}
							value={[String(filter.from.year)]}
							items={yearItems}
							onValueChange={(value) =>
								handlePeriodChange("from", "year", value)
							}
						/>
						<DealHistorySelect
							labelId={periodLabelId}
							value={[String(filter.from.month)]}
							items={monthItems}
							onValueChange={(value) =>
								handlePeriodChange("from", "month", value)
							}
						/>
					</HStack>
					<HStack {...style.periodGroup}>
						<DealHistorySelect
							labelId={periodLabelId}
							value={[String(filter.to.year)]}
							items={yearItems}
							onValueChange={(value) => handlePeriodChange("to", "year", value)}
						/>
						<DealHistorySelect
							labelId={periodLabelId}
							value={[String(filter.to.month)]}
							items={monthItems}
							onValueChange={(value) =>
								handlePeriodChange("to", "month", value)
							}
						/>
					</HStack>
				</VStack>
			</FieldsetRoot>
			<FieldsetRoot aria-labelledby={typeLabelId}>
				<FieldsetHeader>
					<FieldsetLabel id={typeLabelId}>{fields.type}</FieldsetLabel>
				</FieldsetHeader>
				<HStack {...style.chipContent}>
					{dealHistoryTypes.map((type) => (
						<ChipToggle
							key={type}
							checked={filter.types.includes(type)}
							onCheckedChange={() => handleTypeChange(type)}
						>
							<CheckboxHiddenInput />
							<ChipLabel>{buildingDealCopy.typeLabels[type]}</ChipLabel>
						</ChipToggle>
					))}
				</HStack>
			</FieldsetRoot>
			<FieldsetRoot aria-labelledby={areaLabelId}>
				<FieldsetHeader>
					<FieldsetLabel id={areaLabelId}>{fields.area}</FieldsetLabel>
				</FieldsetHeader>
				<DealHistorySelect
					labelId={areaLabelId}
					value={areaValue}
					items={areaItems}
					multiple={true}
					onValueChange={(value) =>
						onChange({ ...filter, areas: toNextAreas(areaValue, value) })
					}
				/>
			</FieldsetRoot>
			<FieldsetRoot aria-labelledby={amountLabelId}>
				<FieldsetHeader>
					<FieldsetLabel id={amountLabelId}>{fields.amount}</FieldsetLabel>
				</FieldsetHeader>
				<HStack {...style.amountGroup}>
					<DealHistoryAmountInput
						labelId={amountLabelId}
						placeholder={dealHistoryFilterCopy.amountMinPlaceholder}
						value={amountDraft.amountMin}
						onValueChange={(value) => onAmountDraftChange("amountMin", value)}
						onCommit={() => onAmountCommit("amountMin")}
					/>
					<DealHistoryAmountInput
						labelId={amountLabelId}
						placeholder={dealHistoryFilterCopy.amountMaxPlaceholder}
						value={amountDraft.amountMax}
						onValueChange={(value) => onAmountDraftChange("amountMax", value)}
						onCommit={() => onAmountCommit("amountMax")}
					/>
				</HStack>
			</FieldsetRoot>
			<HStack {...style.resetRow}>
				<ActionButton variant="ghost" size="small" onClick={onReset}>
					{dealHistoryFilterCopy.reset}
				</ActionButton>
			</HStack>
		</VStack>
	);
}
