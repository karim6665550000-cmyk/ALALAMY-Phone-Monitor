import express from "express";
import rateLimit from "express-rate-limit";

const app = express();
app.use(express.json({ limit: "8kb" }));
app.use("/api/", rateLimit({ windowMs: 15 * 60 * 1000, limit: 20, standardHeaders: "draft-8", legacyHeaders: false }));

const port = Number(process.env.PORT || 3000);
const apiKey = process.env.GEMINI_API_KEY;
const model = process.env.GEMINI_MODEL || "gemini-2.5-flash";

app.get("/health", (_req, res) => {
  res.json({ ok: true, service: "ALALAMY AI", provider: "Gemini" });
});

app.post("/api/chat", async (req, res) => {
  try {
    if (!apiKey) {
      return res.status(503).json({ error: "خدمة Gemini مش متجهزة على الخادم لسه." });
    }

    const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
    if (!message || message.length > 4000) {
      return res.status(400).json({ error: "اكتب رسالة صحيحة لا تتجاوز 4000 حرف." });
    }

    const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": apiKey
      },
      body: JSON.stringify({
        systemInstruction: {
          parts: [{
            text: "أنت مساعد تطبيق العالمي ALALAMY AI. تحدث باللغة العربية المصرية بوضوح واحترام. ساعد المستخدم في فهم الهاتف والشبكات والتقنية. لا تدّعِ أنك فحصت الجهاز فعلياً، واطلب التفاصيل اللازمة عند الحاجة."
          }]
        },
        contents: [{ role: "user", parts: [{ text: message }] }],
        generationConfig: { maxOutputTokens: 700, temperature: 0.7 }
      }),
      signal: AbortSignal.timeout(45000)
    });

    const data = await response.json();
    if (!response.ok) {
      console.error("Gemini request failed with status:", response.status);
      return res.status(502).json({ error: "حصلت مشكلة في خدمة المساعد. حاول مرة تانية." });
    }

    const reply = data.candidates?.[0]?.content?.parts
      ?.map(part => part.text || "")
      .join("")
      .trim();

    if (!reply) {
      return res.status(502).json({ error: "Gemini مرجّعش رد نصي. جرّب تاني." });
    }
    return res.json({ reply });
  } catch (error) {
    console.error("AI request failed:", error?.name || "unknown");
    return res.status(502).json({ error: "تعذر الاتصال بالمساعد. حاول مرة تانية." });
  }
});

app.listen(port, "0.0.0.0", () => {
  console.log(`ALALAMY Gemini backend listening on port ${port}`);
});
