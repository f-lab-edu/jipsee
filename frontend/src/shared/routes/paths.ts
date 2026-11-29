export const paths = {
	home: "/",
	search: "/search",
	searchWithKeyword: (keyword: string) =>
		`/search?keyword=${encodeURIComponent(keyword)}`,
	login: "/login",
	loginWithNext: (next: string) => `/login?next=${encodeURIComponent(next)}`,
	oauthAuthorization: (segment: string) => `/oauth2/authorization/${segment}`,
	logoutAction: "/api/auth/logout",
	withdrawAction: "/api/account/withdraw",
	chat: "/chat",
	chatWithBuilding: (id: string) =>
		`/chat?buildingId=${encodeURIComponent(id)}`,
	chatDetail: (id: number) => `/chat/${id}`,
	chatHistory: "/chat/history",
	chatMessagesApi: "/api/chats/messages",
	chatDeleteAction: (id: number) => `/api/chat/${id}/delete`,
	me: "/me",
	dataSources: "/policies/data-sources",
	terms: "/policies/terms",
	privacy: "/policies/privacy",
	buildings: "/buildings",
	building: (id: string) => `/buildings/${encodeURIComponent(id)}`,
	buildingsSearchApi: "/api/buildings/search",
	buildingNearbyDealsApi: (id: string) =>
		`/api/buildings/${encodeURIComponent(id)}/nearby-deals`,
	sitemap: "/sitemap.xml",
	llmsText: "/llms.txt",
} as const;
