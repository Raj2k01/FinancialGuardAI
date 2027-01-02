import { useState } from "react";

import {
  assessFraud,
  getLatestFraudAssessment,
} from "../api/fraudApi";

function FraudDetection() {
  const [transactionId, setTransactionId] = useState("");
  const [assessment, setAssessment] = useState(null);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  async function handleAssessFraud(event) {
    event.preventDefault();

    setLoading(true);
    setError("");
    setSuccess("");
    setAssessment(null);

    try {
      const result = await assessFraud(transactionId.trim());

      setAssessment(result);
      setSuccess("Fraud assessment completed successfully!");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to assess fraud. Please check the transaction ID."
      );
    } finally {
      setLoading(false);
    }
  }

  async function handleGetLatest(event) {
    event.preventDefault();

    setLoading(true);
    setError("");
    setSuccess("");
    setAssessment(null);

    try {
      const result = await getLatestFraudAssessment(
        transactionId.trim()
      );

      setAssessment(result);
      setSuccess("Latest fraud assessment retrieved successfully!");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "No fraud assessment found for this transaction."
      );
    } finally {
      setLoading(false);
    }
  }

  const riskLevel = assessment?.riskLevel || "UNKNOWN";

  return (
    <div className="fraud-page">
      <h1>Fraud Detection</h1>
      <p>Assess transaction risk using FinGuard AI.</p>

      <section className="account-card fraud-form-card">
        <h2>Transaction Fraud Assessment</h2>

        <form onSubmit={handleAssessFraud}>
          <label>Transaction UUID</label>

          <input
            type="text"
            value={transactionId}
            onChange={(event) =>
              setTransactionId(event.target.value)
            }
            placeholder="Enter transaction UUID"
            required
          />

          <div className="fraud-actions">
            <button type="submit" disabled={loading}>
              {loading ? "Processing..." : "Assess Fraud"}
            </button>

            <button
              type="button"
              className="secondary-button"
              disabled={loading || !transactionId.trim()}
              onClick={handleGetLatest}
            >
              Get Latest Assessment
            </button>
          </div>
        </form>
      </section>

      {error && <p className="error-message">{error}</p>}

      {success && <p className="success-message">{success}</p>}

      {assessment && (
        <section className="account-card fraud-result">
          <h2>Fraud Assessment Result</h2>

          <div className="fraud-result-grid">
            <div>
              <p className="result-label">Risk Level</p>

              <span
                className={`risk-badge ${riskLevel.toLowerCase()}`}
              >
                {riskLevel}
              </span>
            </div>

            <div>
              <p className="result-label">Fraud Score</p>

              <h2>{assessment.fraudScore ?? "N/A"}</h2>
            </div>

            <div>
              <p className="result-label">Transaction ID</p>

              <p>{assessment.transactionId ?? transactionId}</p>
            </div>
          </div>

          <div className="triggered-rules">
            <h3>Triggered Fraud Rules</h3>

            {Array.isArray(assessment.triggeredRules) &&
            assessment.triggeredRules.length > 0 ? (
              <ul>
                {assessment.triggeredRules.map((rule, index) => (
                  <li key={index}>
                    {typeof rule === "string"
                      ? rule
                      : JSON.stringify(rule)}
                  </li>
                ))}
              </ul>
            ) : (
              <p>No triggered rules reported.</p>
            )}
          </div>
        </section>
      )}
    </div>
  );
}

export default FraudDetection;