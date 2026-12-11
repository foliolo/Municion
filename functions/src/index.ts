import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getDatabase } from "firebase-admin/database";
import { defineSecret } from "firebase-functions/params";
import { logger, setGlobalOptions } from "firebase-functions/v2";
import { onValueCreated } from "firebase-functions/v2/database";
import { createTransport } from "nodemailer";
import type { FeedbackRecord } from "./feedbackMail";
import { handleFeedback, type FeedbackLogger } from "./handleFeedback";

// Google Workspace account and its app password, stored in Secret Manager (D1).
const SMTP_USER = defineSecret("SMTP_USER");
const SMTP_PASSWORD = defineSecret("SMTP_PASSWORD");

// A database trigger runs in the region of its instance (us-central1). Low volume: a few instances are plenty.
setGlobalOptions({ region: "us-central1", maxInstances: 2 });

initializeApp();

/** Mails each new in-app message to the team (sugerencias-y-valoracion, AC6, AC7, AC13). */
export const mailFeedback = onValueCreated(
  {
    ref: "/users/{uid}/feedback/{id}",
    secrets: [SMTP_USER, SMTP_PASSWORD],
    // No retries: a failed send leaves the message stored and the error logged, never a duplicate mail.
    retry: false,
  },
  async (event) => {
    const { uid, id } = event.params;
    const transport = createTransport({
      host: "smtp.gmail.com",
      port: 465,
      secure: true,
      auth: { user: SMTP_USER.value(), pass: SMTP_PASSWORD.value() },
    });
    await handleFeedback(
      { uid, id, feedback: event.data.val() as FeedbackRecord },
      {
        countBetween: async (user, fromMs, toMs) =>
          (
            await getDatabase().ref(`users/${user}/feedback`).orderByChild("createdAt").startAt(fromMs).endAt(toMs).get()
          ).numChildren(),
        userEmail: async (user) => (await getAuth().getUser(user)).email ?? null,
        send: async (mail) => {
          await transport.sendMail(mail);
        },
        smtpUser: SMTP_USER.value(),
        logger: structuredLogger,
      },
    );
  },
);

/** Cloud Logging drops the non-enumerable fields of an Error; keep its message and stack. */
const structuredLogger: FeedbackLogger = {
  info: (message, data) => logger.info(message, serializable(data)),
  warn: (message, data) => logger.warn(message, serializable(data)),
  error: (message, data) => logger.error(message, serializable(data)),
};

function serializable(data?: object): object | undefined {
  if (!data) return undefined;
  return Object.fromEntries(
    Object.entries(data).map(([key, value]) => [
      key,
      value instanceof Error ? { name: value.name, message: value.message, stack: value.stack } : value,
    ]),
  );
}
