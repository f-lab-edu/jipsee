const listeners = new Set<() => void>();
let resetCount = 0;

export function subscribeDealHistoryReset(listener: () => void): () => void {
	listeners.add(listener);

	return () => {
		listeners.delete(listener);
	};
}

export function getDealHistoryResetCount(): number {
	return resetCount;
}

export function getServerDealHistoryResetCount(): 0 {
	return 0;
}

export function increaseDealHistoryResetCount(): void {
	resetCount += 1;

	for (const listener of listeners) {
		listener();
	}
}
