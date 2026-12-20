"use client";

import IconChevronDownFill from "@karrotmarket/react-monochrome-icon/IconChevronDownFill";
import {
	SelectContent,
	SelectItem,
	SelectItemBody,
	SelectItemLabel,
	SelectPositioner,
	SelectRoot,
	SelectScrollArea,
	SelectSuffixIcon,
	SelectTrigger,
	SelectValue,
} from "@seed-design/react";

interface DealHistorySelectProps {
	labelId: string;
	value: string[];
	items: { value: string; label: string }[];
	multiple?: boolean;
	onValueChange: (value: string[]) => void;
}

export default function DealHistorySelect({
	labelId,
	value,
	items,
	multiple = false,
	onValueChange,
}: DealHistorySelectProps) {
	return (
		<SelectRoot value={value} multiple={multiple} onValueChange={onValueChange}>
			<SelectTrigger size="responsive" aria-labelledby={labelId}>
				<SelectValue />
				<SelectSuffixIcon svg={<IconChevronDownFill />} />
			</SelectTrigger>
			<SelectPositioner>
				<SelectContent>
					<SelectScrollArea>
						{items.map((item) => (
							<SelectItem
								key={item.value}
								value={item.value}
								label={item.label}
							>
								<SelectItemBody>
									<SelectItemLabel />
								</SelectItemBody>
							</SelectItem>
						))}
					</SelectScrollArea>
				</SelectContent>
			</SelectPositioner>
		</SelectRoot>
	);
}
