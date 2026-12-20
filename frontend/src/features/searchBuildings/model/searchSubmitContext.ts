import { createContext } from "react";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export type SearchSubmit = (keyword: string) => void;

export const SearchSubmitContext = createContext<Nullable<SearchSubmit>>(null);
