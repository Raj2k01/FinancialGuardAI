import { useState } from "react";

import {
  createTransaction,
  getTransaction,
} from "../api/transactionApi";

function Transactions() {
  // Create transaction form
  const [accountId, setAccountId] = useState("");
  const [destinationAccount, setDestinationAccount] = useState("");
  const [amount, setAmount] = useState("");

  // Search transaction
  const [transactionId, setTransactionId] = useState("");

  // API responses
  const [transaction, setTransaction] = useState(null);
  const [fraudAssessment, setFraudAssessment] = useState(null);

  // Idempotency
  const [idempotencyKey, setIdempotencyKey] = useState(
    () => crypto.randomUUID()
  );

  // UI state
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  function formatAmount(value, currency) {
    if (value === null || value === undefined) {
      return "N/A";
    }

    const numericValue = Number(value);

    if (!Number.isFinite(numericValue)) {
      return String(value);
    }

    try {
      return new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: currency || "INR",
      }).format(numericValue);
    } catch {
      return `${value} ${currency || ""}`;
    }
  }

  function formatDate(value) {
    if (!value) {
      return "N/A";
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
      return String(value);
    }

    return date.toLocaleString("en-IN");
  }

  async function handleCreateTransaction(event) {
    event.preventDefault();

    setError("");
    setSuccess("");

    const trimmedAccountId = accountId.trim();
    const trimmedDestination = destinationAccount.trim();
    const trimmedAmount = amount.trim();

    if (!trimmedAccountId || !trimmedDestination) {
      setError("Please complete all transaction fields.");
      return;
    }

    if (
      !/^\d{1,17}(\.\d{1,2})?$/.test(trimmedAmount) ||
      Number(trimmedAmount) < 0.01
    ) {
      setError(
        "Enter an amount greater than or equal to 0.01, with up to 2 decimal places."
      );
      return;
    }

    setLoading(true);

    try {
      const request = {
        accountId: trimmedAccountId,
        amount: trimmedAmount,
        destinationAccount: trimmedDestination,
      };

      const result = await createTransaction(
        request,
        idempotencyKey
      );

      // POST /transactions returns TransactionProcessingResponse
      setTransaction(result.transaction);
      setFraudAssessment(result.fraudAssessment);

      if (result.transaction?.id) {
        setTransactionId(result.transaction.id);
      }

      setSuccess("Transaction processed successfully.");

      // Reset only after successful response
      setAccountId("");
      setDestinationAccount("");
      setAmount("");

      // New logical transaction gets a new idempotency key
      setIdempotencyKey(crypto.randomUUID());
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to process transaction. Check the request or backend logs."
      );
    } finally {
      setLoading(false);
    }
  }

  async function handleSearchTransaction(event) {
    event.preventDefault();

    const id = transactionId.trim();

    if (!id) {
      setError("Please enter a transaction UUID.");
      return;
    }

    setLoading(true);
    setError("");
    setSuccess("");
    setTransaction(null);
    setFraudAssessment(null);

    try {
      // GET /transactions/{id} returns TransferView only
      const result = await getTransaction(id);

      setTransaction(result);
      setSuccess("Transaction retrieved successfully.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Transaction not found or backend unavailable."
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="transactions-page">
      <h1>Transaction Management</h1>

      <p>Create and retrieve FinGuard AI transactions.</p>

      <div className="account-grid">
        {/* CREATE TRANSACTION */}

        <section className="account-card">
          <h2>Create Transaction</h2>

          <form onSubmit={handleCreateTransaction}>
            <label htmlFor="source-account-id">
              Source Account UUID
            </label>

            <input
              id="source-account-id"
              type="text"
              value={accountId}
              onChange={(event) =>
                setAccountId(event.target.value)
              }
              placeholder="Enter existing account UUID"
              required
            />

            <label htmlFor="destination-account">
              Destination Account Number
            </label>

            <input
              id="destination-account"
              type="text"
              maxLength={32}
              value={destinationAccount}
              onChange={(event) =>
                setDestinationAccount(event.target.value)
              }
              placeholder="Example: FGACC10002"
              required
            />

            <label htmlFor="transaction-amount">
              Amount
            </label>

            <input
              id="transaction-amount"
              type="number"
              min="0.01"
              step="0.01"
              value={amount}
              onChange={(event) =>
                setAmount(event.target.value)
              }
              placeholder="1500.00"
              required
            />

            <button type="submit" disabled={loading}>
              {loading
                ? "Processing..."
                : "Create Transaction"}
            </button>
          </form>
        </section>

        {/* FIND TRANSACTION */}

        <section className="account-card">
          <h2>Find Transaction</h2>

          <form onSubmit={handleSearchTransaction}>
            <label htmlFor="transaction-id">
              Transaction UUID
            </label>

            <input
              id="transaction-id"
              type="text"
              value={transactionId}
              onChange={(event) =>
                setTransactionId(event.target.value)
              }
              placeholder="Enter transaction UUID"
              required
            />

            <button type="submit" disabled={loading}>
              {loading
                ? "Searching..."
                : "Search Transaction"}
            </button>
          </form>
        </section>
      </div>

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

      {/* TRANSACTION DETAILS */}

      {transaction && (
        <section className="account-card account-result">
          <h2>Transaction Details</h2>

          <div className="transaction-details">
            <p>
              <strong>Transaction ID:</strong>{" "}
              {transaction.id ?? "N/A"}
            </p>

            <p>
              <strong>Source Account:</strong>{" "}
              {transaction.accountId ?? "N/A"}
            </p>

            <p>
              <strong>Destination Account:</strong>{" "}
              {transaction.destinationAccount ?? "N/A"}
            </p>

            <p>
              <strong>Amount:</strong>{" "}
              {formatAmount(
                transaction.amount,
                transaction.currency
              )}
            </p>

            <p>
              <strong>Currency:</strong>{" "}
              {transaction.currency ?? "N/A"}
            </p>

            <p>
              <strong>Status:</strong>{" "}
              {transaction.status ?? "UNKNOWN"}
            </p>

            <p>
              <strong>Created At:</strong>{" "}
              {formatDate(transaction.createdAt)}
            </p>
          </div>

          {/* FRAUD ASSESSMENT */}

          {fraudAssessment && (
            <div className="transaction-fraud-result">
              <h3>Fraud Assessment</h3>

              <p>
                <strong>Assessment ID:</strong>{" "}
                {fraudAssessment.assessmentId ?? "N/A"}
              </p>

              <p>
                <strong>Risk Score:</strong>{" "}
                {fraudAssessment.riskScore ?? "N/A"}
              </p>

              <p>
                <strong>Risk Level:</strong>{" "}
                <span
                  className={`risk-badge ${String(
                    fraudAssessment.riskLevel ?? "unknown"
                  ).toLowerCase()}`}
                >
                  {fraudAssessment.riskLevel ?? "UNKNOWN"}
                </span>
              </p>

              <div className="triggered-rules">
                <h4>Triggered Rules</h4>

                {Array.isArray(
                  fraudAssessment.triggeredRules
                ) &&
                fraudAssessment.triggeredRules.length > 0 ? (
                  <ul>
                    {fraudAssessment.triggeredRules.map(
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
            </div>
          )}
        </section>
      )}
    </div>
  );
}

export default Transactions;