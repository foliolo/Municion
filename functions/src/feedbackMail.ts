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
  /** Email of the Firebase Auth account; `null` for anonymous accounts. */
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
const APP_NAME = "Tu Armería";
const TIME_ZONE = "Europe/Madrid";

const TYPE_LABELS: Record<string, string> = { suggestion: "Sugerencia", bug: "Error", other: "Otro" };
const PLATFORM_LABELS: Record<string, string> = { android: "Android", ios: "iOS" };

/** The plain-text mail the team receives for one message; a reply goes to the account's email (AC6, AC13). */
export function feedbackMail(input: FeedbackMailInput, smtpUser: string): FeedbackMail {
  const { uid, id, feedback, userEmail } = input;
  const type = TYPE_LABELS[feedback.type] ?? TYPE_LABELS.other;
  const platform = feedback.platform ? (PLATFORM_LABELS[feedback.platform] ?? feedback.platform) : undefined;
  const hasTechnical = feedback.appVersion !== undefined && platform !== undefined;

  const subject = hasTechnical ? `[${APP_NAME}] ${type} · ${feedback.appVersion} (${platform})` : `[${APP_NAME}] ${type}`;
  const technical = hasTechnical
    ? `App ${feedback.appVersion} (${feedback.appBuild ?? "?"}) · ${platform} ${feedback.osVersion ?? "?"} · ${feedback.deviceModel ?? "?"}`
    : "no incluidos";
  const email = userEmail ? oneLine(userEmail) : "sin correo (cuenta anónima); no se puede responder";

  const text = [
    `Tipo: ${type}`,
    `Fecha: ${madridTime(feedback.createdAt)} (${TIME_ZONE})`,
    `Usuario: ${uid}`,
    `Correo: ${email}`,
    `Idioma: ${oneLine(feedback.locale)}`,
    `Datos técnicos: ${oneLine(technical)}`,
    `Id: ${id}`,
    "",
    "Mensaje:",
    feedback.message,
  ].join("\n");

  const mail: FeedbackMail = {
    from: `"${APP_NAME}" <${smtpUser}>`,
    to: SUPPORT_ADDRESS,
    subject: oneLine(subject),
    text,
  };
  const replyTo = userEmail && isPlainAddress(userEmail) ? userEmail : undefined;
  if (replyTo) mail.replyTo = replyTo;
  return mail;
}

/** Header values come partly from the user: a line break would start a new header. */
function oneLine(value: string): string {
  return value.replace(/[\r\n]+/g, " ").trim();
}

function isPlainAddress(value: string): boolean {
  return /^[^\s<>"@]+@[^\s<>"@]+$/.test(value);
}

/** `yyyy-mm-dd hh:mm:ss` in Madrid time, summer time included. */
function madridTime(epochMs: number): string {
  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: TIME_ZONE,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    hourCycle: "h23",
  }).formatToParts(new Date(epochMs));
  const part = (type: Intl.DateTimeFormatPartTypes) => parts.find((p) => p.type === type)?.value ?? "??";
  return `${part("year")}-${part("month")}-${part("day")} ${part("hour")}:${part("minute")}:${part("second")}`;
}
