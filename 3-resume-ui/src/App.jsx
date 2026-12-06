import React, { useState, useEffect } from "react";

export default function App() {
  const [file, setFile] = useState(null);
  const [jobDescription, setJobDescription] = useState("");
  const [correlationId, setCorrelationId] = useState(null);
  const [evaluation, setEvaluation] = useState(null);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState(null);

  const handleUpload = async (e) => {
    e.preventDefault();
    if (!file || !jobDescription) return;

    setLoading(true);
    setEvaluation(null);
    setErrorMsg(null);

    try {
      const formData = new FormData();
      formData.append("file", file);
      formData.append("jobDescription", jobDescription);

      const response = await fetch("http://localhost:8080/api/v1/resumes/upload", {
        method: "POST",
        body: formData,
      });

      if (!response.ok) {
        throw new Error("Failed to reach Port 8080 Gateway Service");
      }

      const data = await response.json();
      setCorrelationId(data.correlationId);
    } catch (err) {
      setErrorMsg(err.message);
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!correlationId) return;

    const interval = setInterval(async () => {
      try {
        const res = await fetch(`http://localhost:8080/api/v1/resumes/status/${correlationId}`);
        if (res.ok) {
          const result = await res.json();
          setEvaluation(result);
          if (result.status === "COMPLETED" || result.status === "FAILED") {
            setLoading(false);
            clearInterval(interval);
          }
        }
      } catch (err) {
        console.error("Polling error:", err);
      }
    }, 2000);

    return () => clearInterval(interval);
  }, [correlationId]);

  const parseJsonList = (jsonStr) => {
    try {
      return JSON.parse(jsonStr || "[]");
    } catch {
      return [];
    }
  };

  return (
    <div style={{ maxWidth: "860px", margin: "40px auto", padding: "0 20px", fontFamily: "system-ui, sans-serif" }}>
      <div style={{ background: "#fff", padding: "28px", borderRadius: "12px", boxShadow: "0 4px 12px rgba(0,0,0,0.06)" }}>
        <h1 style={{ marginTop: 0, color: "#1e293b" }}>Event-Driven AI Resume & Job-Match Engine</h1>
        <p style={{ color: "#64748b", marginBottom: "24px" }}>
          <strong>Port 8080 (Gateway + MySQL)</strong> ➔ <strong>Kafka (resume-eval-requests)</strong> ➔{" "}
          <strong>Port 8081 (Spring AI Worker)</strong> ➔ <strong>Kafka (resume-eval-results)</strong>
        </p>

        <form onSubmit={handleUpload} style={{ display: "flex", flexDirection: "column", gap: "16px" }}>
          <div>
            <label style={{ fontWeight: "600", display: "block", marginBottom: "6px" }}>1. Upload Candidate Resume (PDF)</label>
            <input
              type="file"
              accept="application/pdf"
              onChange={(e) => setFile(e.target.files[0])}
              required
              style={{ padding: "8px", border: "1px solid #cbd5e1", borderRadius: "6px", width: "100%" }}
            />
          </div>

          <div>
            <label style={{ fontWeight: "600", display: "block", marginBottom: "6px" }}>2. Paste Target Job Description</label>
            <textarea
              rows="6"
              placeholder="Paste Senior Java Backend / Microservices Job Description here..."
              value={jobDescription}
              onChange={(e) => setJobDescription(e.target.value)}
              required
              style={{ width: "100%", padding: "10px", border: "1px solid #cbd5e1", borderRadius: "6px", fontSize: "14px" }}
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            style={{
              padding: "12px 20px",
              background: loading ? "#94a3b8" : "#2563eb",
              color: "#fff",
              border: "none",
              borderRadius: "8px",
              fontSize: "16px",
              fontWeight: "600",
              cursor: loading ? "not-allowed" : "pointer",
            }}
          >
            {loading ? "Processing Asynchronously via Kafka & Spring AI..." : "Analyze Resume via Kafka Pipeline"}
          </button>
        </form>

        {errorMsg && (
          <div style={{ marginTop: "16px", padding: "12px", background: "#fee2e2", color: "#991b1b", borderRadius: "8px" }}>
            {errorMsg}
          </div>
        )}
      </div>

      {evaluation && (
        <div style={{ marginTop: "24px", background: "#fff", padding: "28px", borderRadius: "12px", boxShadow: "0 4px 12px rgba(0,0,0,0.06)" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", borderBottom: "1px solid #e2e8f0", paddingBottom: "12px" }}>
            <div>
              <span style={{ fontSize: "13px", color: "#64748b" }}>Correlation ID: {evaluation.correlationId}</span>
              <h3 style={{ margin: "4px 0 0 0" }}>File: {evaluation.fileName}</h3>
            </div>
            <span
              style={{
                padding: "6px 14px",
                borderRadius: "999px",
                fontWeight: "700",
                fontSize: "13px",
                background: evaluation.status === "COMPLETED" ? "#dcfce7" : evaluation.status === "FAILED" ? "#fee2e2" : "#fef9c3",
                color: evaluation.status === "COMPLETED" ? "#166534" : evaluation.status === "FAILED" ? "#991b1b" : "#854d0e",
              }}
            >
              {evaluation.status}
            </span>
          </div>

          {evaluation.status === "COMPLETED" && (
            <div style={{ marginTop: "20px" }}>
              <h2 style={{ color: "#1e293b" }}>ATS Match Score: {evaluation.matchPercentage}%</h2>
              <div style={{ width: "100%", background: "#e2e8f0", height: "12px", borderRadius: "999px", overflow: "hidden" }}>
                <div
                  style={{
                    width: `${evaluation.matchPercentage}%`,
                    background: evaluation.matchPercentage >= 75 ? "#16a34a" : "#ea580c",
                    height: "100%",
                  }}
                />
              </div>

              <h3 style={{ marginTop: "24px" }}>Missing Technical Keywords</h3>
              <div style={{ display: "flex", flexWrap: "wrap", gap: "8px" }}>
                {parseJsonList(evaluation.missingKeywordsJson).map((kw, i) => (
                  <span key={i} style={{ background: "#f1f5f9", padding: "6px 12px", borderRadius: "6px", fontSize: "14px", fontWeight: "500" }}>
                    {kw}
                  </span>
                ))}
              </div>

              <h3 style={{ marginTop: "24px" }}>Architectural & Resume Feedback</h3>
              <p style={{ lineHeight: "1.6", background: "#f8fafc", padding: "14px", borderRadius: "8px", borderLeft: "4px solid #2563eb" }}>
                {evaluation.architecturalFeedback}
              </p>

              <h3 style={{ marginTop: "24px" }}>Tailored System Design & Backend Interview Questions</h3>
              <ol style={{ lineHeight: "1.7" }}>
                {parseJsonList(evaluation.interviewQuestionsJson).map((q, i) => (
                  <li key={i} style={{ marginBottom: "8px" }}>{q}</li>
                ))}
              </ol>
            </div>
          )}

          {evaluation.status === "FAILED" && (
            <p style={{ color: "#991b1b", marginTop: "16px" }}>{evaluation.architecturalFeedback}</p>
          )}
        </div>
      )}
    </div>
  );
}
