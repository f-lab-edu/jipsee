"use client";

import { createContext } from "react";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

/** 화면 전환 > 대기 화면이 있는 경로면 이동을 시작하고 true를 반환하는 함수 */
export type PendingNavigate = (href: string) => boolean;

/** 화면 전환 > 이동 함수 컨텍스트 */
export const PendingRouteContext =
	createContext<Nullable<PendingNavigate>>(null);
