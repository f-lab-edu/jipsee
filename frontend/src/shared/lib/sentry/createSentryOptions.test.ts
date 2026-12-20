import * as Sentry from "@sentry/nextjs";
import { afterEach, describe, expect, it } from "vitest";
import { createSentryOptions } from "@/shared/lib/sentry/createSentryOptions";
import { initSentry } from "@/shared/lib/sentry/initSentry";

type EnvelopeLike = [unknown, [{ type: string }, unknown][]];

interface SentryEventLike {
	request?: { data?: unknown };
	user?: { id?: string; ip_address?: string; username?: string };
	exception?: { values?: { value?: string }[] };
}

const dsn = "https://public@localhost/1";

function startSentry() {
	const itemTypes: string[] = [];
	const events: SentryEventLike[] = [];
	const client = Sentry.init({
		...createSentryOptions(dsn),
		transport: () => ({
			send: async (envelope: EnvelopeLike) => {
				for (const item of envelope[1]) {
					itemTypes.push(item[0].type);

					if (item[0].type === "event") {
						events.push(item[1] as SentryEventLike);
					}
				}

				return {};
			},
			flush: async () => true,
		}),
	});

	return { client, itemTypes, events };
}

function withDigest(digest: string) {
	return Object.assign(new Error(digest), { digest });
}

afterEach(async () => {
	await Sentry.close();
	Sentry.getCurrentScope().setClient(undefined);
});

describe("initSentry", () => {
	it.each([undefined, ""])("DSN이 %j이면 Sentry를 초기화하지 않음", (value) => {
		initSentry(value);

		expect(Sentry.getClient()).toBeUndefined();
	});
});

describe("createSentryOptions", () => {
	it("요청 본문을 담은 오류는 본문과 사용자 정보 없이 오류 이벤트만 전송함", async () => {
		const { client, itemTypes, events } = startSentry();
		Sentry.getCurrentScope().addEventProcessor((event) => {
			event.request = { data: "질문 본문" };

			return event;
		});

		Sentry.captureException(new Error("서버 오류"));
		await Sentry.flush(1000);

		expect(itemTypes).toEqual(["event"]);
		expect(events).toHaveLength(1);
		expect(events[0]?.request?.data).toBeUndefined();
		expect(events[0]?.user?.id).toBeUndefined();
		expect(events[0]?.user?.ip_address).toBeUndefined();
		expect(events[0]?.user?.username).toBeUndefined();
		expect(client?.getOptions().dataCollection?.userInfo).toBe(false);
		expect(client?.getOptions().tracesSampleRate).toBeUndefined();
		expect(client?.getOptions().tracesSampler).toBeUndefined();
	});

	it("서버 렌더링 오류는 전송하고 notFound, 401 이동, 일일 한도 초과, 중단한 스트림은 전송하지 않음", async () => {
		const { events } = startSentry();

		Sentry.captureException(new Error("서버 렌더링 오류"));
		Sentry.captureException(withDigest("NEXT_HTTP_ERROR_FALLBACK;404"));
		Sentry.captureException(withDigest("NEXT_HTTP_ERROR_FALLBACK;401"));
		Sentry.captureException(withDigest("NEXT_REDIRECT;replace;/login;307;"));
		Sentry.captureException(
			Object.assign(new Error("한도 초과"), { code: "CHAT_DAILY_LIMIT" }),
		);
		Sentry.captureException(new DOMException("중단", "AbortError"));
		await Sentry.flush(1000);

		expect(events).toHaveLength(1);
		expect(events[0]?.exception?.values?.[0]?.value).toBe("서버 렌더링 오류");
	});
});
