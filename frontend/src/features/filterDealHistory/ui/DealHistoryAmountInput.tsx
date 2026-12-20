"use client";

import {
	TextFieldInput,
	TextFieldRoot,
	TextFieldSuffixText,
} from "@seed-design/react";
import { dealHistoryFilterCopy } from "@/features/filterDealHistory/config/dealHistoryFilterCopy";

const nonDigitPattern = /\D/g;

interface DealHistoryAmountInputProps {
	labelId: string;
	placeholder: string;
	value: string;
	onValueChange: (value: string) => void;
	onCommit: () => void;
}

export default function DealHistoryAmountInput({
	labelId,
	placeholder,
	value,
	onValueChange,
	onCommit,
}: DealHistoryAmountInputProps) {
	return (
		<TextFieldRoot>
			<TextFieldInput
				inputMode="numeric"
				aria-labelledby={labelId}
				placeholder={placeholder}
				value={value}
				onChange={(event) =>
					onValueChange(event.target.value.replace(nonDigitPattern, ""))
				}
				onBlur={onCommit}
			/>
			<TextFieldSuffixText>
				{dealHistoryFilterCopy.amountUnit}
			</TextFieldSuffixText>
		</TextFieldRoot>
	);
}
