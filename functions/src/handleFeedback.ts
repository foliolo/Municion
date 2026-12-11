import { feedbackMail, type FeedbackMail, type FeedbackRecord } from "./feedbackMail";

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

/** What the handler needs from Firebase and SMTP, injected so it can be tested without them. */
export interface FeedbackDeps {
  /** Messages of the user with `createdAt` from `fromMs` to `toMs`, both included (the new one among them). */
  countBetween(uid: string, fromMs: number, toMs: number): Promise<number>;
  userEmail(uid: string): Promise<string | null>;
  send(mail: FeedbackMail): Promise<void>;
  smtpUser: string;
  logger: FeedbackLogger;
}

export type FeedbackOutcome = "sent" | "throttled" | "failed";

/** Mails per user in any 24 hours; later messages stay stored without a mail (AC7, D2). */
export const MAILS_PER_DAY = 10;
export const DAY_MS = 86_400_000;

/**
 * Mails a new message to the team. Retries are off: on failure the message stays in the database and the error in the
 * log, so nothing is mailed twice. `createdAt` comes from the server and clients cannot edit or delete messages, so
 * counting them is a reliable limit.
 */
export async function handleFeedback(event: FeedbackEvent, deps: FeedbackDeps): Promise<FeedbackOutcome> {
  const { uid, id, feedback } = event;
  try {
    // Up to this message's own time, so a trigger that runs late does not count later messages.
    const count = await deps.countBetween(uid, feedback.createdAt - DAY_MS, feedback.createdAt);
    if (count > MAILS_PER_DAY) {
      deps.logger.warn("Feedback over the daily mail limit: stored without a mail", { uid, id, count });
      return "throttled";
    }
    const userEmail = await deps.userEmail(uid).catch((error: unknown) => {
      deps.logger.warn("Could not read the account email: mailing without a reply address", { uid, id, error });
      return null;
    });
    await deps.send(feedbackMail({ uid, id, feedback, userEmail }, deps.smtpUser));
    deps.logger.info("Feedback mailed", { uid, id });
    return "sent";
  } catch (error) {
    deps.logger.error("Could not mail feedback", { uid, id, error });
    return "failed";
  }
}
