export class TooManyRequestsError extends Error {
	constructor() {
		super("요청이 많아 조회 실패: 429");
		this.name = "TooManyRequestsError";
	}
}
