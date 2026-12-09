import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import {
  Bot,
  Sparkles,
  Send,
  X,
  RotateCcw,
  ChevronDown,
  Leaf,
} from "lucide-react";

import "./Chatbot.css";

const API = "/api/chatbot/ask";

const roleQuestions = {
  USER: [
    "What is my total carbon footprint?",
    "How are my goals progressing?",
    "What is my leaderboard rank?",
    "What is my support ticket status?",
  ],

  EMPLOYEE: [
    "What is my carbon footprint this month?",
    "How am I performing in my organization?",
    "Which badges have I earned?",
    "What is my support ticket status?",
  ],

  ORG_HEAD: [
    "How many employees do I have?",
    "What are my organization's total emissions?",
    "Which employee has the highest emissions?",
    "What is my support ticket status?",
  ],

  ADMIN: [
    "How many users are registered?",
    "How many organizations are registered?",
    "How many support tickets are unresolved?",
    "What are the total platform emissions?",
  ],
};

const roleLabels = {
  USER: "Personal workspace",
  EMPLOYEE: "Employee workspace",
  ORG_HEAD: "Organization workspace",
  ADMIN: "Administrator workspace",
};

const welcomeMessages = {
  USER:
    "Hi! I'm Cardo, your personal sustainability assistant. Ask me about your emissions, activities, goals, badges, leaderboard or support tickets.",

  EMPLOYEE:
    "Hi! I'm Cardo. Ask me about your carbon footprint, organization performance, goals, badges or support tickets.",

  ORG_HEAD:
    "Hi! I'm Cardo, your organization's AI assistant. Ask me about your employees, corporate emissions, analytics, reports or support tickets.",

  ADMIN:
    "Hi! I'm Cardo, your platform intelligence assistant. Ask me about users, organizations, emissions, badges, emission factors or support management.",
};

export default function Chatbot({ token, userRole }) {
  const [open, setOpen] = useState(false);
  const [question, setQuestion] = useState("");
  const [loading, setLoading] = useState(false);

  const [messages, setMessages] = useState(() => [
    {
      role: "assistant",
      content:
        welcomeMessages[userRole] ||
        welcomeMessages.USER,
    },
  ]);

  const bottomRef = useRef(null);
  const inputRef = useRef(null);
  const requestRef = useRef(null);
  const busyRef = useRef(false);

  const suggestions =
    roleQuestions[userRole] || roleQuestions.USER;

  useEffect(() => {
    if (open) {
      bottomRef.current?.scrollIntoView({
        behavior: "smooth",
        block: "nearest",
      });
    }
  }, [messages, loading, open]);

  useEffect(() => {
    if (open) {
      inputRef.current?.focus();
    }
  }, [open]);

  useEffect(() => {
    return () => {
      requestRef.current?.abort();
    };
  }, []);

  useEffect(() => {
    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setOpen(false);
      }
    };

    window.addEventListener("keydown", handleEscape);

    return () => {
      window.removeEventListener(
        "keydown",
        handleEscape
      );
    };
  }, []);

  const clearChat = () => {
    requestRef.current?.abort();
    requestRef.current = null;
    busyRef.current = false;

    setLoading(false);
    setQuestion("");

    setMessages([
      {
        role: "assistant",
        content:
          welcomeMessages[userRole] ||
          welcomeMessages.USER,
      },
    ]);

    inputRef.current?.focus();
  };

  const sendQuestion = async (text) => {
    const cleanQuestion = text.trim();

    if (
      !cleanQuestion ||
      busyRef.current ||
      !token ||
      cleanQuestion.length > 1000
    ) {
      return;
    }

    busyRef.current = true;

    const history = messages
      .slice(1)
      .slice(-8)
      .map(
        (message) =>
          `${
            message.role === "user"
              ? "User"
              : "Cardo"
          }: ${message.content}`
      )
      .join("\n")
      .slice(-3000);

    setMessages((previous) => [
      ...previous,
      {
        role: "user",
        content: cleanQuestion,
      },
    ]);

    setQuestion("");
    setLoading(true);

    const controller = new AbortController();

    requestRef.current = controller;

    const timeout = setTimeout(() => {
      controller.abort("timeout");
    }, 60000);

    try {
      const response = await fetch(API, {
        method: "POST",

        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },

        body: JSON.stringify({
          question: cleanQuestion,
          history,
        }),

        signal: controller.signal,
      });

      const raw = await response.text();

      let data;

      try {
        data = JSON.parse(raw);
      } catch {
        data = {};
      }

      let answer;

      if (response.status === 401) {
        answer =
          "Your session has expired. Please sign in again.";
      } else if (response.status === 403) {
        answer =
          "You do not have permission to access this information.";
      } else if (response.status === 429) {
        answer =
          "I'm receiving too many requests right now. Please try again shortly.";
      } else if (!response.ok) {
        answer =
          data.answer ||
          data.response ||
          data.message ||
          "I couldn't retrieve your information right now. Please try again.";
      } else {
        answer =
          data.answer ||
          data.response ||
          data.message ||
          "I couldn't generate an answer. Please try again.";
      }

      if (
        requestRef.current !== controller ||
        controller.signal.aborted
      ) {
        return;
      }

      setMessages((previous) => [
        ...previous,
        {
          role: "assistant",
          content: String(answer),
        },
      ]);
    } catch (error) {
      if (requestRef.current !== controller) {
        return;
      }

      const errorMessage =
        controller.signal.reason === "timeout"
          ? "The response is taking longer than expected. Please try again."
          : "I couldn't connect to CarbonDown's AI service. Please try again.";

      if (
        !controller.signal.aborted ||
        controller.signal.reason === "timeout"
      ) {
        setMessages((previous) => [
          ...previous,
          {
            role: "assistant",
            content: errorMessage,
          },
        ]);
      }
    } finally {
      clearTimeout(timeout);

      if (requestRef.current === controller) {
        requestRef.current = null;
        busyRef.current = false;
        setLoading(false);
      }
    }
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    sendQuestion(question);
  };

  const renderMessage = (content) => {
    return String(content)
      .split(/(\*\*[^*]+\*\*)/g)
      .map((part, index) => {
        if (
          part.startsWith("**") &&
          part.endsWith("**")
        ) {
          return (
            <strong key={index}>
              {part.slice(2, -2)}
            </strong>
          );
        }

        return <span key={index}>{part}</span>;
      });
  };

  if (!token) return null;

  return createPortal(
    <div className="cardo-root">
      {open && (
        <section
          className="cardo-window"
          role="dialog"
          aria-label="Cardo AI assistant"
        >
          <header className="cardo-header">
            <div className="cardo-avatar">
              <Bot size={27} />
              <span className="cardo-avatar-sparkle">
                <Sparkles size={11} />
              </span>
            </div>

            <div className="cardo-heading">
              <div className="cardo-title-row">
                <h3>Cardo</h3>
                <span className="cardo-ai-tag">AI</span>
              </div>

              <p>Your sustainability assistant</p>

              <div className="cardo-online">
                <span />
                {roleLabels[userRole] ||
                  "CarbonDown workspace"}
              </div>
            </div>

            <div className="cardo-header-actions">
              <button
                type="button"
                onClick={clearChat}
                title="New conversation"
                aria-label="New conversation"
              >
                <RotateCcw size={17} />
              </button>

              <button
                type="button"
                onClick={() => setOpen(false)}
                title="Close Cardo"
                aria-label="Close Cardo"
              >
                <X size={21} />
              </button>
            </div>
          </header>

          <div className="cardo-context-bar">
            <Leaf size={13} />
            <span>YOUR CARBON INTELLIGENCE COMPANION</span>
          </div>

          <div
            className="cardo-messages"
            aria-live="polite"
          >
            {messages.map((message, index) => (
              <div
                key={index}
                className={`cardo-message-row ${
                  message.role === "user"
                    ? "cardo-user-row"
                    : "cardo-assistant-row"
                }`}
              >
                {message.role === "assistant" && (
                  <div className="cardo-message-avatar">
                    <Bot size={17} />
                  </div>
                )}

                <div
                  className={`cardo-message ${
                    message.role === "user"
                      ? "cardo-user-message"
                      : "cardo-assistant-message"
                  }`}
                >
                  {renderMessage(message.content)}
                </div>
              </div>
            ))}

            {messages.length === 1 && !loading && (
              <div className="cardo-suggestions">
                <p>
                  <Sparkles size={13} />
                  Try asking me
                </p>

                {suggestions.map((suggestion) => (
                  <button
                    key={suggestion}
                    type="button"
                    onClick={() =>
                      sendQuestion(suggestion)
                    }
                  >
                    {suggestion}
                    <span>↗</span>
                  </button>
                ))}
              </div>
            )}

            {loading && (
              <div className="cardo-message-row">
                <div className="cardo-message-avatar">
                  <Bot size={17} />
                </div>

                <div className="cardo-thinking">
                  <div className="cardo-typing">
                    <span />
                    <span />
                    <span />
                  </div>

                  <small>
                    Retrieving your insights...
                  </small>
                </div>
              </div>
            )}

            <div ref={bottomRef} />
          </div>

          <footer className="cardo-footer">
            <form
              className="cardo-input-form"
              onSubmit={handleSubmit}
            >
              <input
                ref={inputRef}
                type="text"
                placeholder="Ask Cardo anything..."
                aria-label="Ask Cardo a question"
                value={question}
                maxLength={1000}
                onChange={(event) =>
                  setQuestion(event.target.value)
                }
                autoComplete="off"
              />

              <button
                type="submit"
                className="cardo-send"
                disabled={
                  loading || !question.trim()
                }
                aria-label="Send message"
              >
                <Send size={18} />
              </button>
            </form>

            <div className="cardo-footer-note">
              <Sparkles size={11} />
              Powered by AI · CarbonDown
            </div>

            <div className="cardo-disclaimer">
              AI can make mistakes. Verify important data.
            </div>
          </footer>
        </section>
      )}

      <button
        type="button"
        className={`cardo-launcher ${
          open ? "cardo-launcher-open" : ""
        }`}
        onClick={() => setOpen((previous) => !previous)}
        aria-label={open ? "Minimize Cardo" : "Ask Cardo"}
        aria-expanded={open}
      >
        <span className="cardo-launcher-icon">
          {open ? (
            <ChevronDown size={26} />
          ) : (
            <Bot size={25} />
          )}
        </span>

        {!open && (
          <>
            <span>Ask Cardo</span>
            <Sparkles
              className="cardo-launcher-sparkle"
              size={15}
            />
          </>
        )}
      </button>
    </div>,
    document.body
  );
}