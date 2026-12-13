import express from "express";
import OpenAI from "openai";
import rateLimit from "express-rate-limit";

const app = express();
app.use(express.json({ limit: "8kb" }));
app.use("/api/", rateLimit({ windowMs: 15 * 60 * 1000, limit: 20, standardHeaders: "draft-8", legacyHeaders: false }));

const port = Number(process.env.PORT || 3000);
const apiKey = process.env.OPENAI_API_KEY;
const model = process.env.OPENAI_MODEL || "gpt-5.5";

app.get("/health", (_req, res) => {
  res.json({ ok: true, service: "ALALAMY AI" });
});

app.post("/api/chat", async (req, res) => {
  try {
    if (!apiKey) {
      return res.status(503).json({ error: "خدمة الذكاء الاصطناعي غير مهيأة على الخادم." });
    }

    const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
    if (!message || message.length > 4000) {
      return res.status(400).json({ error: "اكتب رسالة صحيحة لا تتجاوز 4000 حرف." });
    }

    const client = new OpenAI({ apiKey });
    const response = await client.responses.create({
      model,
      store: false,
      instructions: "أنت مساعد تطبيق العالمي ALALAMY AI. تحدث باللغة العربية المصرية بوضوح واحترام. ساعد المستخدم في فهم الهاتف والشبكات والتقنية. لا تدّعِ أنك فحصت الجهاز فعلياً، واطلب التفاصيل اللازمة عند الحاجة.",
      input: message,
      max_output_tokens: 700
    });

    const reply = response.output_text?.trim();
    if (!reply) {
      return res.status(502).json({ error: "لم يصل رد نصي من خدمة الذكاء الاصطناعي." });
    }
    return res.json({ reply });
  } catch (error) {
    console.error("AI request failed:", error?.status || error?.name || "unknown");
    return res.status(502).json({ error: "حصلت مشكلة أثناء الاتصال بالمساعد. حاول مرة تانية." });
  }
});

app.listen(port, "0.0.0.0", () => {
  console.log(`ALALAMY AI backend listening on port ${port}`);
});
