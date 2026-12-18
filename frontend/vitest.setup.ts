import { cleanup } from "@testing-library/react";
import { afterEach, vi } from "vitest";

class NoopResizeObserver {
	observe() {}
	unobserve() {}
	disconnect() {}
}

vi.stubGlobal("ResizeObserver", NoopResizeObserver);

afterEach(cleanup);
