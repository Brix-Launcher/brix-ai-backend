require("dotenv").config();
const express = require("express");
const cors = require("cors");
const multer = require("multer");
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");
const app = express();
const port = Number(process.env.PORT || process.env.DEFAULT_APP_PORT || 3000);
const uploadsDirectory = path.join(__dirname, "uploads");
fs.mkdirSync(uploadsDirectory, { recursive: true });
app.use(cors());
app.use(express.json({ limit: "5mb" }));
app.use("/uploads", express.static(uploadsDirectory));
const generatedImagesDirectory = path.join(
  __dirname,
  "generated-images"
);
fs.mkdirSync(generatedImagesDirectory, {
  recursive: true
});
app.use(
  "/generated-images",
  express.static(generatedImagesDirectory)
);
const upload = multer({
  dest: uploadsDirectory,
  limits: {
    fileSize: 20 * 1024 * 1024
  }
});
function isRealSecret(value) {
  if (!value) return false;
  const normalized = value.trim().toLowerCase();
  return ![
    "",
    "secret value",
    "blank",
    "undefined",
    "null",
    "placeholder",
    "placeholder_groq_api_key"
  ].includes(normalized);
}
function getGroqConfig() {
  return {
    apiKey: (process.env.GROQ_API_KEY || "").trim(),
    baseUrl: (
      process.env.GROQ_BASE_URL ||
      "https://api.groq.com/openai/v1"
    ).replace(/\/+$/, ""),
    textModel: (
      process.env.GROQ_TEXT_MODEL ||
      "openai/gpt-oss-120b"
    ).trim(),
    visionModel: (
      process.env.GROQ_VISION_MODEL ||
      "meta-llama/llama-4-scout-17b-16e-instruct"
    ).trim(),
    speechModel: (
      process.env.GROQ_SPEECH_MODEL ||
      "whisper-large-v3-turbo"
    ).trim()
  };
}
function safeErrorMessage(error) {
  if (error?.name === "AbortError") {
    return "The request timed out.";
  }
  return "Brix AI is temporarily unavailable.";
}
async function fetchWithTimeout(url, options = {}, timeoutMs = 45000) {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, {
      ...options,
      signal: controller.signal
    });
  } finally {
    clearTimeout(timeout);
  }
}
function removeUploadedFile(filePath) {
  if (!filePath) return;
  fs.unlink(filePath, () => {
    // Ignore cleanup errors.
  });
}
function findUploadedFile(fileId) {
  if (!fileId || fileId.includes("..") || fileId.includes("/") || fileId.includes("\\")) {
    return null;
  }
  const files = fs.readdirSync(uploadsDirectory);
  const match = files.find(
    fileName => fileName === fileId || fileName.startsWith(`${fileId}-`)
  );
  return match ? path.join(uploadsDirectory, match) : null;
}
async function checkGroq() {
  const config = getGroqConfig();
  if (!isRealSecret(config.apiKey)) {
    return {
      configured: false,
      reachable: false,
      status: "missing_configuration"
    };
  }
  try {
    const response = await fetchWithTimeout(
      `${config.baseUrl}/chat/completions`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${config.apiKey}`
        },
        body: JSON.stringify({
          model: config.textModel,
          messages: [
            {
              role: "user",
              content: "Reply with exactly: OK"
            }
          ],
          max_tokens: 8
        })
      },
      15000
    );
    if (response.ok) {
      return {
        configured: true,
        reachable: true,
        status: "connected"
      };
    }
    if (response.status === 401 || response.status === 403) {
      return {
        configured: true,
        reachable: false,
        status: "unauthorized"
      };
    }
    if (response.status === 429) {
      return {
        configured: true,
        reachable: false,
        status: "rate_limited"
      };
    }
    return {
      configured: true,
      reachable: false,
      status: "unavailable"
    };
  } catch (error) {
    return {
      configured: true,
      reachable: false,
      status: error?.name === "AbortError" ? "timeout" : "unavailable"
    };
  }
}
app.get("/api/health", (req, res) => {
  res.status(200).json({
    status: "ok",
    service: "Brix AI Backend"
  });
});
app.get("/api/providers/status", async (req, res) => {
  const groq = await checkGroq();
  res.status(200).json({
    backend: {
      reachable: true
    },
    groq,
    text: {
      configured: groq.configured,
      reachable: groq.reachable,
      status: groq.status
    },
    vision: {
      configured: groq.configured,
      reachable: groq.reachable,
      status: groq.status
    },
    speech: {
      configured: groq.configured,
      reachable: groq.reachable,
      status: groq.status
    }
  });
});


app.post("/api/chat/stream", async (req, res) => {
  const config = getGroqConfig();
  res.setHeader("Content-Type", "text/event-stream");
  res.setHeader("Cache-Control", "no-cache");
  res.setHeader("Connection", "keep-alive");
  const sendText = text => {
    res.write(
      `data: ${JSON.stringify({
        choices: [
          {
            delta: {
              content: String(text || "")
            }
          }
        ]
      })}\n\n`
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
            "Return verified direct URLs. Put every URL on its own separate line in raw https:// format so the Android app can make it clickable. For YouTube channels, prefer the " +
            "official channel URL, not a random video. Format every useful " +
            "link as Markdown: [Open official page](https://example.com). " +
            "Never invent URLs. Clearly say when an official result cannot be verified."
        },
        ...cleanedMessages
      ];
      const providerResponse = await fetchWithTimeout(
        `${config.baseUrl}/chat/completions`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${config.apiKey}`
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
          `Groq web search HTTP ${providerResponse.status}:`,
          rawBody.slice(0, 1000)
        );
        throw new Error(
          `Groq web search HTTP ${providerResponse.status}`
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
      `${config.baseUrl}/chat/completions`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${config.apiKey}`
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
        `Groq text error HTTP ${providerResponse.status}:`,
        providerError.slice(0, 1000)
      );
      throw new Error(
        `Groq HTTP ${providerResponse.status}`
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
          res.write(`${cleanLine}\n\n`);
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
app.post("/api/chat/stop", (req, res) => {
  res.status(200).json({
    status: "success",
    message: "Stop request received."
  });
});
app.post(
  "/api/attachments/upload",
  upload.single("file"),
  (req, res) => {
    if (!req.file) {
      return res.status(400).json({
        status: "error",
        message: "No file was uploaded."
      });
    }
    const originalExtension =
      path.extname(req.file.originalname || "") || "";
    const fileId = crypto.randomUUID();
    const finalFileName = `${fileId}${originalExtension}`;
    const finalPath = path.join(uploadsDirectory, finalFileName);
    fs.renameSync(req.file.path, finalPath);
    const forwardedProtocol = req.headers["x-forwarded-proto"];
    const protocol =
      forwardedProtocol ||
      (req.secure ? "https" : "http");
    const host = req.get("host");
    res.status(200).json({
      status: "success",
      fileId,
      attachmentId: fileId,
      fileName: req.file.originalname,
      mimeType: req.file.mimetype,
      size: req.file.size,
      url: `${protocol}://${host}/uploads/${finalFileName}`
    });
  }
);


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
        `${config.baseUrl}/chat/completions`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${config.apiKey}`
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
                        `data:${mimeType};base64,${base64Image}`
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
          `Groq vision HTTP ${providerResponse.status}:`,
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
app.post(
  "/api/speech/transcribe",
  upload.single("file"),
  async (req, res) => {
    const config = getGroqConfig();
    if (!req.file) {
      return res.status(400).json({
        status: "error",
        message: "A real audio file is required."
      });
    }
    if (!isRealSecret(config.apiKey)) {
      removeUploadedFile(req.file.path);
      return res.status(503).json({
        status: "error",
        message: "Speech transcription is not configured."
      });
    }
    try {
      const audioBuffer = fs.readFileSync(req.file.path);
      const form = new FormData();
      form.append(
        "file",
        new Blob(
          [audioBuffer],
          {
            type:
              req.file.mimetype ||
              "audio/m4a"
          }
        ),
        req.file.originalname || "recording.m4a"
      );
      form.append("model", config.speechModel);
      form.append("response_format", "json");
      form.append("temperature", "0");
      const providerResponse = await fetchWithTimeout(
        `${config.baseUrl}/audio/transcriptions`,
        {
          method: "POST",
          headers: {
            Authorization: `Bearer ${config.apiKey}`
          },
          body: form
        },
        90000
      );
      if (!providerResponse.ok) {
        const providerError = await providerResponse.text();
        console.error(
          `Groq speech error HTTP ${providerResponse.status}:`,
          providerError.slice(0, 500)
        );
        return res.status(providerResponse.status).json({
          status: "error",
          message:
            providerResponse.status === 429
              ? "Speech transcription rate limit reached."
              : "Speech transcription failed."
        });
      }
      const result = await providerResponse.json();
      const text = result?.text?.trim();
      if (!text) {
        return res.status(422).json({
          status: "error",
          message: "No speech was detected."
        });
      }
      return res.status(200).json({
        status: "success",
        text
      });
    } catch (error) {
      console.error("Speech transcription failed:", error.message);
      return res.status(500).json({
        status: "error",
        message: safeErrorMessage(error)
      });
    } finally {
      removeUploadedFile(req.file.path);
    }
  }
);
app.post("/api/images/generate", async (req, res) => {
  const accountId = (process.env.CLOUDFLARE_ACCOUNT_ID || "").trim();
  const apiToken = (process.env.CLOUDFLARE_API_TOKEN || "").trim();
  const imageModel = (
    process.env.IMAGE_MODEL ||
    "@cf/black-forest-labs/flux-2-dev"
  ).trim();
  if (!accountId || !apiToken) {
    return res.status(503).json({
      success: false,
      message: "Image generation is not configured."
    });
  }
  const prompt = String(req.body?.prompt || "").trim();
  if (!prompt) {
    return res.status(400).json({
      success: false,
      message: "An image prompt is required."
    });
  }
  const requestedWidth = Number(req.body?.width || 1024);
  const requestedHeight = Number(req.body?.height || 1024);
  const allowedSizes = [512, 768, 1024];
  const width = allowedSizes.includes(requestedWidth)
    ? requestedWidth
    : 1024;
  const height = allowedSizes.includes(requestedHeight)
    ? requestedHeight
    : 1024;
  try {
    const form = new FormData();
    form.append("prompt", prompt);
    form.append("width", String(width));
    form.append("height", String(height));
    form.append("steps", "20");
    const apiUrl =
      `https://api.cloudflare.com/client/v4/accounts/` +
      `${accountId}/ai/run/${imageModel}`;
    const providerResponse = await fetchWithTimeout(
      apiUrl,
      {
        method: "POST",
        headers: {
          Authorization: `Bearer ${apiToken}`
        },
        body: form
      },
      120000
    );
    const rawResponse = await providerResponse.text();
    let parsed;
    try {
      parsed = JSON.parse(rawResponse);
    } catch {
      parsed = null;
    }
    if (!providerResponse.ok || parsed?.success === false) {
      console.error(
        `Cloudflare image error HTTP ${providerResponse.status}:`,
        rawResponse.slice(0, 500)
      );
      return res.status(providerResponse.status || 502).json({
        success: false,
        message:
          providerResponse.status === 429
            ? "Free image-generation limit reached. Please try again later."
            : "Image generation is temporarily unavailable."
      });
    }
    const base64Image =
      parsed?.result?.image ||
      parsed?.image;
    if (!base64Image) {
      return res.status(502).json({
        success: false,
        message: "The image provider returned no image."
      });
    }
    const generatedDirectory = path.join(
      __dirname,
      "generated-images"
    );
    fs.mkdirSync(generatedDirectory, {
      recursive: true
    });
    const imageId = crypto.randomUUID();
    const fileName = `${imageId}.png`;
    const filePath = path.join(
      generatedDirectory,
      fileName
    );
    fs.writeFileSync(
      filePath,
      Buffer.from(base64Image, "base64")
    );
    const forwardedProtocol =
      req.headers["x-forwarded-proto"];
    const protocol =
      forwardedProtocol ||
      (req.secure ? "https" : "http");
    const host = req.get("host");
    return res.status(200).json({
      success: true,
      imageId,
      imageUrl:
        `${protocol}://${host}/generated-images/${fileName}`,
      mimeType: "image/png",
      width,
      height,
      model: imageModel
    });
  } catch (error) {
    console.error(
      "Image generation failed:",
      error.message
    );
    return res.status(500).json({
      success: false,
      message:
        error?.name === "AbortError"
          ? "Image generation timed out."
          : "Image generation failed."
    });
  }
});
app.use((error, req, res, next) => {
  console.error("Unhandled backend error:", error.message);
  if (error instanceof multer.MulterError) {
    return res.status(400).json({
      status: "error",
      message:
        error.code === "LIMIT_FILE_SIZE"
          ? "The selected file is too large."
          : "The file could not be uploaded."
    });
  }
  return res.status(500).json({
    status: "error",
    message: "An unexpected backend error occurred."
  });
});
app.listen(port, "0.0.0.0", () => {
  console.log(`Brix AI Backend running on port ${port}`);
  console.log("Cloudflare Account configured:", Boolean((process.env.CLOUDFLARE_ACCOUNT_ID || "").trim()));
  console.log("Cloudflare Token configured:", Boolean((process.env.CLOUDFLARE_API_TOKEN || "").trim()));
  console.log("Image model:", process.env.IMAGE_MODEL || "missing");
});








