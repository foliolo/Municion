import { describe, expect, it, vi } from "vitest";
import type { FeedbackMail } from "../src/feedbackMail";
import { DAY_MS, handleFeedback, type FeedbackDeps, type FeedbackEvent } from "../src/handleFeedback";

const CREATED_AT = Date.UTC(2026, 11, 10, 22, 15, 2);

const event: FeedbackEvent = {
  uid: "uid-123",
  id: "-Nfeedback1",
  feedback: { type: "bug", message: "La guía nueva no se guarda.", createdAt: CREATED_AT, locale: "es-ES" },
};

function deps(overrides: Partial<FeedbackDeps> = {}) {
  const sent: FeedbackMail[] = [];
  const logger = { info: vi.fn(), warn: vi.fn(), error: vi.fn() };
  const countBetween = vi.fn(async () => 1);
  const all: FeedbackDeps = {
    countBetween,
    userEmail: async () => "usuario@example.com",
    send: async (mail) => {
      sent.push(mail);
    },
    smtpUser: "soporte@apptolast.com",
    logger,
    ...overrides,
  };
  return { all, sent, logger, countBetween };
}

describe("handleFeedback", () => {
  it("sugerencias-y-valoracion AC6 a new message is mailed to the support address, replying to the user", async () => {
    const { all, sent } = deps();

    expect(await handleFeedback(event, all)).toBe("sent");

    expect(sent).toHaveLength(1);
    expect(sent[0].to).toBe("admin@apptolast.com");
    expect(sent[0].replyTo).toBe("usuario@example.com");
  });

  it("sugerencias-y-valoracion AC7 the limit counts the user's messages of the 24 hours up to this one", async () => {
    const { all, countBetween } = deps();

    await handleFeedback(event, all);

    // Bounded by this message's own time: a late trigger must not count the messages sent after it.
    expect(countBetween).toHaveBeenCalledWith("uid-123", CREATED_AT - DAY_MS, CREATED_AT);
  });

  it("sugerencias-y-valoracion AC7 the tenth message in 24 hours is mailed", async () => {
    const { all, sent } = deps({ countBetween: async () => 10 });

    expect(await handleFeedback(event, all)).toBe("sent");
    expect(sent).toHaveLength(1);
  });

  it("sugerencias-y-valoracion AC7 the eleventh message in 24 hours stays saved without a mail", async () => {
    const { all, sent, logger } = deps({ countBetween: async () => 11 });

    expect(await handleFeedback(event, all)).toBe("throttled");
    expect(sent).toHaveLength(0);
    expect(logger.warn).toHaveBeenCalled();
  });

  it("sugerencias-y-valoracion AC6 a mail that cannot be sent reaches the error log", async () => {
    const failure = new Error("SMTP 535 authentication failed");
    const { all, logger } = deps({
      send: async () => {
        throw failure;
      },
    });

    expect(await handleFeedback(event, all)).toBe("failed");
    expect(logger.error).toHaveBeenCalledWith(
      expect.any(String),
      expect.objectContaining({ uid: "uid-123", id: "-Nfeedback1", error: failure }),
    );
  });

  it("sugerencias-y-valoracion AC13 if the account email cannot be read the mail still goes, without reply address", async () => {
    const { all, sent, logger } = deps({
      userEmail: async () => {
        throw new Error("auth/user-not-found");
      },
    });

    expect(await handleFeedback(event, all)).toBe("sent");
    expect(sent[0].replyTo).toBeUndefined();
    expect(logger.warn).toHaveBeenCalled();
  });
});
