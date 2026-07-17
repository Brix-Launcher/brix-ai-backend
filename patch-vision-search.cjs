const fs = require("fs");
const file = "server.js";
let source = fs.readFileSync(file, "utf8");
/* ---------------------------------------------------------
   Replace /api/chat/stream
--------------------------------------------------------- */
const chatStartMatch = source.match(
  /app\.post\(\s*["']\/api\/chat\/stream["']/
);
if (!chatStartMatch) {
  throw new Error("Chat stream route start not found");
}
const chatStart = chatStartMatch.index;
const chatStopMatch = source
  .slice(chatStart)
  .match(/app\.post\(\s*["']\/api\/chat\/stop["']/);
if (!chatStopMatch) {
  throw new Error("Chat stop route not found");
}
const chatEnd = chatStart + chatStopMatch.index;
const newChatRoute = String.raw`
app.post("/api/chat/stream", async (req, res) => {
  const config = getGroqConfig();
  res.setHeader("Content-Type", "text/event-stream");
  res.setHeader("Cache-Control", "no-cache");
  res.setHeader("Connection", "keep-alive");
  const sendText = text => {
    res.write(
      \`data: \${JSON.stringify({
        choices: [
          {
            delta: {
              content: String(text || "")
            }
          }
        ]
      })}\n\n\`
    );
  };
  const finish = () => {
    res.write("data: [DONE]\n\n");
    res.end();
  };
  if (!isRealSecret(config.apiKey)) {
    sendText("Brix AI is not configured on the backend.");
    return finish();
  }
  const incomingMessages = Array.isArray(req.body?.messages)
    ? req.body.messages
    : [];
  const cleanedMessages = incomingMessages
    .filter(message =>
      ["system", "user", "assistant"].includes(message?.role)
    )
    .map(message => ({
      role: message.role,
      content:
        typeof message.content === "string"
          ? message.content
          : JSON.stringify(message.content)
    }));
  if (cleanedMessages.length === 0) {
    sendText("Please enter a message.");
    return finish();
  }
  const latestUserMessage =
    [...cleanedMessages]
      .reverse()
      .find(message => message.role === "user")
      ?.content || "";
  const shouldSearchWeb =
    /\b(search|google|find|look up|lookup|latest|current|today|official|website|url|link|channel|youtube channel|instagram|twitter|news)\b/i
      .test(latestUserMessage) ||
    /google\s*(par|pe|mein)|search\s*karke|channel\s*(ka|ki)\s*(url|link)/i
      .test(latestUserMessage);
  try {
    /*
      Web-search mode:
      groq/compound performs live web search and returns URLs.
      We request Markdown links so Android can make them clickable.
    */
    if (shouldSearchWeb) {
      const searchMessages = [
        {
          role: "system",
          content:
            "You are Brix AI. Use live web search whenever needed. " +
            "Return verified direct URLs. For YouTube channels, prefer the " +
            "official channel URL, not a random video. Format every useful " +
            "link as Markdown: [Open official page](https://example.com). " +
            "Never invent URLs. Clearly say when an official result cannot be verified."
        },
        ...cleanedMessages
      ];
      const providerResponse = await fetchWithTimeout(
        \`\${config.baseUrl}/chat/completions\`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: \`Bearer \${config.apiKey}\`
          },
          body: JSON.stringify({
            model: "groq/compound",
            messages: searchMessages,
            stream: false,
            temperature: 0.2
          })
        },
        120000
      );
      const rawBody = await providerResponse.text();
      if (!providerResponse.ok) {
        console.error(
          \`Groq web search HTTP \${providerResponse.status}:\`,
          rawBody.slice(0, 1000)
        );
        throw new Error(
          \`Groq web search HTTP \${providerResponse.status}\`
        );
      }
      const parsed = JSON.parse(rawBody);
      const answer =
        parsed?.choices?.[0]?.message?.content ||
        "I could not find a verified result.";
      sendText(answer);
      return finish();
    }
    /*
      Normal streaming text mode
    */
    const providerResponse = await fetchWithTimeout(
      \`\${config.baseUrl}/chat/completions\`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: \`Bearer \${config.apiKey}\`
        },
        body: JSON.stringify({
          model: config.textModel,
          messages: cleanedMessages,
          stream: true,
          temperature: 0.7
        })
      },
      90000
    );
    if (!providerResponse.ok) {
      const providerError = await providerResponse.text();
      console.error(
        \`Groq text error HTTP \${providerResponse.status}:\`,
        providerError.slice(0, 1000)
      );
      throw new Error(
        \`Groq HTTP \${providerResponse.status}\`
      );
    }
    const reader = providerResponse.body.getReader();
    const decoder = new TextDecoder();
    let buffer = "";
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, {
        stream: true
      });
      const lines = buffer.split("\n");
      buffer = lines.pop() || "";
      for (const line of lines) {
        const cleanLine = line.trim();
        if (cleanLine.startsWith("data:")) {
          res.write(\`\${cleanLine}\n\n\`);
        }
      }
    }
    finish();
  } catch (error) {
    console.error(
      "Chat stream failed:",
      error?.stack || error?.message || error
    );
    sendText(safeErrorMessage(error));
    finish();
  }
});
`;
source =
  source.slice(0, chatStart) +
  newChatRoute +
  source.slice(chatEnd);
/* ---------------------------------------------------------
   Replace /api/attachments/analyse-image
--------------------------------------------------------- */
const visionStartMatch = source.match(
  /app\.post\(\s*["']\/api\/attachments\/analyse-image["']/
);
if (!visionStartMatch) {
  throw new Error("Vision route start not found");
}
const visionStart = visionStartMatch.index;
const speechMatch = source
  .slice(visionStart)
  .match(/app\.post\(\s*["']\/api\/speech\/transcribe["']/);
if (!speechMatch) {
  throw new Error("Speech route not found after vision route");
}
const visionEnd = visionStart + speechMatch.index;
const newVisionRoute = String.raw`
app.post(
  "/api/attachments/analyse-image",
  upload.single("file"),
  async (req, res) => {
    const config = getGroqConfig();
    if (!isRealSecret(config.apiKey)) {
      if (req.file?.path) {
        removeUploadedFile(req.file.path);
      }
      return res.status(503).json({
        status: "error",
        message: "Groq is not configured."
      });
    }
    if (!req.file) {
      return res.status(400).json({
        status: "error",
        message: "No image was uploaded."
      });
    }
    try {
      const mimeType =
        req.file.mimetype &&
        req.file.mimetype.startsWith("image/")
          ? req.file.mimetype
          : "image/jpeg";
      const imageBuffer = fs.readFileSync(req.file.path);
      const base64Image = imageBuffer.toString("base64");
      /*
        Limit very large images before sending to Groq.
      */
      if (imageBuffer.length > 20 * 1024 * 1024) {
        return res.status(413).json({
          status: "error",
          message: "Image is too large."
        });
      }
      const providerResponse = await fetchWithTimeout(
        \`\${config.baseUrl}/chat/completions\`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: \`Bearer \${config.apiKey}\`
          },
          body: JSON.stringify({
            model: config.visionModel,
            messages: [
              {
                role: "system",
                content:
                  "You are Brix AI Vision. Carefully inspect the actual uploaded image. " +
                  "Describe only what is genuinely visible. Read visible text accurately. " +
                  "Do not guess or reuse a generic description. Reply in the same language " +
                  "as the user's likely language, using Hinglish when appropriate."
              },
              {
                role: "user",
                content: [
                  {
                    type: "text",
                    text:
                      "Analyse this uploaded image. Explain what is visible and read any clearly visible text."
                  },
                  {
                    type: "image_url",
                    image_url: {
                      url:
                        \`data:\${mimeType};base64,\${base64Image}\`
                    }
                  }
                ]
              }
            ],
            temperature: 0.2,
            max_tokens: 1200
          })
        },
        120000
      );
      const rawBody = await providerResponse.text();
      if (!providerResponse.ok) {
        console.error(
          \`Groq vision HTTP \${providerResponse.status}:\`,
          rawBody.slice(0, 1000)
        );
        return res.status(providerResponse.status).json({
          status: "error",
          message: "Image analysis failed."
        });
      }
      const parsed = JSON.parse(rawBody);
      const analysis =
        parsed?.choices?.[0]?.message?.content?.trim();
      if (!analysis) {
        return res.status(502).json({
          status: "error",
          message: "Vision model returned an empty response."
        });
      }
      return res.status(200).json({
        status: "success",
        analysis
      });
    } catch (error) {
      console.error(
        "Image analysis failed:",
        error?.stack || error?.message || error
      );
      return res.status(500).json({
        status: "error",
        message: safeErrorMessage(error)
      });
    } finally {
      removeUploadedFile(req.file?.path);
    }
  }
);
`;
source =
  source.slice(0, visionStart) +
  newVisionRoute +
  source.slice(visionEnd);
fs.writeFileSync(file, source, "utf8");
console.log("server.js patched successfully.");
