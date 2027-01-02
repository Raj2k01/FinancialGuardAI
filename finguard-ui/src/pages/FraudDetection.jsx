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

    const id = transactionId.trim();

    if (!id) {
      setError("Please enter a transaction UUID.");
      return;
    }

    setLoading(true);
    setError("");
    setSuccess("");
    setAssessment(null);

    try {
      const result = await assessFraud(id);

      setAssessment(result);
      setSuccess("Fraud assessment completed successfully.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to assess fraud. Check the transaction ID."
      );
    } finally {
      setLoading(false);
    }
  }

  async function handleGetLatest() {
    const id = transactionId.trim();

    if (!id) {
      setError("Please enter a transaction UUID.");
      return;
    }

    setLoading(true);
    setError("");
    setSuccess("");
    setAssessment(null);

    try {
      const result = await getLatestFraudAssessment(id);

      setAssessment(result);
      setSuccess("Latest fraud assessment retrieved.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "No fraud assessment found for this transaction."
      );
    } finally {
      setLoading(false);
    }
  }

  const riskLevel = String(
    assessment?.riskLevel ?? "UNKNOWN"
  );

  function displayScore(score) {
    if (score === null || score === undefined) {
      return "N/A";
    }

    return String(score);
  }

  return (
    <div className="fraud-page">
      <h1>Fraud Detection</h1>

      <p>
        Assess transaction risk using FinGuard AI.
      </p>

      <section className="account-card fraud-form-card">
        <h2>Transaction Fraud Assessment</h2>

        <form onSubmit={handleAssessFraud}>
          <label htmlFor="fraud-transaction-id">
            Transaction UUID
          </label>

          <input
            id="fraud-transaction-id"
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
              {loading
                ? "Processing..."
                : "Assess Fraud"}
            </button>

            <button
              type="button"
              className="secondary-button"
              onClick={handleGetLatest}
              disabled={loading || !transactionId.trim()}
            >
              Get Latest Assessment
            </button>
          </div>
        </form>
      </section>

      {/* MESSAGES */}

      {error && (
        <p className="error-message" role="alert">
          {error}
        </p>
      )}

      {success && (
        <p className="success-message" role="status">
          {success}
        </p>
      )}

      {/* ASSESSMENT DETAILS */}

      {assessment && (
        <section className="account-card fraud-result">
          <h2>Fraud Assessment Result</h2>

          <div className="fraud-result-grid">
            <div>
              <p className="result-label">
                Assessment ID
              </p>

              <p>
                {assessment.assessmentId ?? "N/A"}
              </p>
            </div>

            <div>
              <p className="result-label">
                Transaction ID
              </p>

              <p>
                {assessment.transactionId ?? transactionId}
              </p>
            </div>

            <div>
              <p className="result-label">
                Risk Level
              </p>

              <span
                className={`risk-badge ${riskLevel.toLowerCase()}`}
              >
                {riskLevel}
              </span>
            </div>

            <div>
              <p className="result-label">
                Risk Score
              </p>

              <h2>
                {displayScore(assessment.riskScore)}
              </h2>
            </div>
          </div>

          <div className="triggered-rules">
            <h3>Triggered Fraud Rules</h3>

            {Array.isArray(assessment.triggeredRules) &&
            assessment.triggeredRules.length > 0 ? (
              <ul>
                {assessment.triggeredRules.map(
                  (rule, index) => (
                    <li key={index}>
                      {typeof rule === "string"
                        ? rule
                        : JSON.stringify(rule)}
                    </li>
                  )
                )}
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