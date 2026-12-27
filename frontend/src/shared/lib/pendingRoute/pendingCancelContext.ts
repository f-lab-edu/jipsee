"use client";

import { createContext } from "react";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

/** 화면 전환 > 대기 중인 이동을 취소하는 함수 컨텍스트 */
export const PendingCancelContext = createContext<Nullable<() => void>>(null);
