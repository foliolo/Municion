import { describe, expect, it } from "vitest";
import { feedbackMail, type FeedbackMailInput, type FeedbackRecord } from "../src/feedbackMail";

const SMTP_USER = "soporte@apptolast.com";

const technical = {
  platform: "android",
  appVersion: "4.2.0",
  appBuild: "48",
  osVersion: "15",
  deviceModel: "Google Pixel 8",
};

const record = (extra: Partial<FeedbackRecord> = {}): FeedbackRecord => ({
  type: "suggestion",
  message: "Me gustaría exportar las compras a CSV.\nGracias.",
  createdAt: Date.UTC(2026, 11, 10, 22, 15, 2),
  locale: "es-ES",
  ...technical,
  ...extra,
});

const input = (extra: Partial<FeedbackMailInput> = {}): FeedbackMailInput => ({
  uid: "uid-123",
  id: "-Nfeedback1",
  feedback: record(),
  userEmail: "usuario@example.com",
  ...extra,
});

const withoutTechnical = (): FeedbackRecord => ({
  type: "bug",
  message: "La guía nueva no se guarda.",
  createdAt: Date.UTC(2026, 11, 10, 22, 15, 2),
  locale: "en-GB",
});

describe("feedbackMail", () => {
  it("sugerencias-y-valoracion AC6 goes from the SMTP account to the support address", () => {
    const mail = feedbackMail(input(), SMTP_USER);

    expect(mail.to).toBe("admin@apptolast.com");
    expect(mail.from).toBe('"Tu Armería" <soporte@apptolast.com>');
  });

  it("sugerencias-y-valoracion AC6 the subject names the type, the app version and the platform", () => {
    expect(feedbackMail(input(), SMTP_USER).subject).toBe("[Tu Armería] Sugerencia · 4.2.0 (Android)");
    expect(
      feedbackMail(input({ feedback: record({ type: "other", platform: "ios" }) }), SMTP_USER).subject,
    ).toBe("[Tu Armería] Otro · 4.2.0 (iOS)");
  });

  it("sugerencias-y-valoracion AC6 without technical data the subject only names the type", () => {
    expect(feedbackMail(input({ feedback: withoutTechnical() }), SMTP_USER).subject).toBe("[Tu Armería] Error");
  });

  it("sugerencias-y-valoracion AC6 the body has type, date in Madrid, user, email, language, message, data and id", () => {
    const text = feedbackMail(input(), SMTP_USER).text;

    expect(text).toContain("Tipo: Sugerencia");
    expect(text).toContain("Fecha: 2026-12-10 23:15:02 (Europe/Madrid)");
    expect(text).toContain("Usuario: uid-123");
    expect(text).toContain("Correo: usuario@example.com");
    expect(text).toContain("Idioma: es-ES");
    expect(text).toContain("Me gustaría exportar las compras a CSV.\nGracias.");
    expect(text).toContain("Datos técnicos: App 4.2.0 (48) · Android 15 · Google Pixel 8");
    expect(text).toContain("Id: -Nfeedback1");
  });

  it("sugerencias-y-valoracion AC6 the date follows Madrid's summer time", () => {
    const summer = record({ createdAt: Date.UTC(2026, 6, 1, 10, 0, 0) });

    expect(feedbackMail(input({ feedback: summer }), SMTP_USER).text).toContain("Fecha: 2026-07-01 12:00:00 (Europe/Madrid)");
  });

  it("sugerencias-y-valoracion AC6 the body says when technical data was not included", () => {
    expect(feedbackMail(input({ feedback: withoutTechnical() }), SMTP_USER).text).toContain(
      "Datos técnicos: no incluidos",
    );
  });

  it("sugerencias-y-valoracion AC6 a reply goes to the account's email", () => {
    expect(feedbackMail(input(), SMTP_USER).replyTo).toBe("usuario@example.com");
  });

  it("sugerencias-y-valoracion AC13 an account without email gets no reply address and the body says so", () => {
    const mail = feedbackMail(input({ userEmail: null }), SMTP_USER);

    expect(mail.replyTo).toBeUndefined();
    expect(mail.text).toContain("Correo: sin correo (cuenta anónima); no se puede responder");
  });

  it("sugerencias-y-valoracion AC6 user text never adds a line break to a header", () => {
    const mail = feedbackMail(
      input({
        feedback: record({ appVersion: "4.2.0\r\nBcc: someone@example.com", platform: "android" }),
        userEmail: "usuario@example.com\r\nBcc: someone@example.com",
      }),
      SMTP_USER,
    );

    expect(mail.subject).not.toMatch(/[\r\n]/);
    expect(mail.replyTo ?? "").not.toMatch(/[\r\n]/);
  });
});
