/** A message as stored under `users/{uid}/feedback/{id}`; the technical fields are optional. */
export interface FeedbackRecord {
  type: string;
  message: string;
  createdAt: number;
  locale: string;
  platform?: string;
  appVersion?: string;
  appBuild?: string;
  osVersion?: string;
  deviceModel?: string;
}

export interface FeedbackMailInput {
  uid: string;
  id: string;
  feedback: FeedbackRecord;
  userEmail: string | null;
}

export interface FeedbackMail {
  from: string;
  to: string;
  replyTo?: string;
  subject: string;
  text: string;
}

export const SUPPORT_ADDRESS = "admin@apptolast.com";

export function feedbackMail(_input: FeedbackMailInput, _smtpUser: string): FeedbackMail {
  throw new Error("not implemented (T28)");
}
