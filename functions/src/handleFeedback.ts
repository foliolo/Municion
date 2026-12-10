import type { FeedbackMail, FeedbackRecord } from "./feedbackMail";

export interface FeedbackEvent {
  uid: string;
  id: string;
  feedback: FeedbackRecord;
}

export interface FeedbackLogger {
  info(message: string, data?: object): void;
  warn(message: string, data?: object): void;
  error(message: string, data?: object): void;
}

export interface FeedbackDeps {
  /** Messages of [uid] whose `createdAt` is at or after [sinceMs], the new one included. */
  countSince(uid: string, sinceMs: number): Promise<number>;
  userEmail(uid: string): Promise<string | null>;
  send(mail: FeedbackMail): Promise<void>;
  smtpUser: string;
  logger: FeedbackLogger;
}

export type FeedbackOutcome = "sent" | "throttled" | "failed";

export const MAILS_PER_DAY = 10;
export const DAY_MS = 86_400_000;

export async function handleFeedback(_event: FeedbackEvent, _deps: FeedbackDeps): Promise<FeedbackOutcome> {
  throw new Error("not implemented (T28)");
}
