import { useState } from "react";
import {
  createTransaction,
  getTransaction,
} from "../api/transactionApi";

function Transactions() {
  const [sourceAccountId, setSourceAccountId] = useState("");
  const [destinationAccountId, setDestinationAccountId] = useState("");
  const [amount, setAmount] = useState("");

  const [transactionId, setTransactionId] = useState("");
  const [transaction, setTransaction] = useState(null);

  const [idempotencyKey, setIdempotencyKey] = useState(
    () => crypto.randomUUID()
  );

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  async function handleCreateTransaction(event) {
    event.preventDefault();

    if (!Number.isFinite(Number(amount)) || Number(amount) <= 0) {
      setError("Enter a valid amount greater than zero.");
      return;
    }

    setLoading(true);
    setError("");
    setSuccess("");

    try {
      const transactionData = {
        sourceAccountId: sourceAccountId.trim(),
        destinationAccountId: destinationAccountId.trim(),
        amount: Number(amount),
      };

      const createdTransaction = await createTransaction(
        transactionData,
        idempotencyKey
      );

      setTransaction(createdTransaction);
      setTransactionId(createdTransaction.id ?? "");

      setSuccess("Transaction created successfully!");

      setSourceAccountId("");
      setDestinationAccountId("");
      setAmount("");

      // Generate a new key only after successful submission.
      setIdempotencyKey(crypto.randomUUID());

    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to create transaction. Please check the details."
      );
    } finally {
      setLoading(false);
    }
  }

  async function handleSearchTransaction(event) {
    event.preventDefault();

    setLoading(true);
    setError("");
    setSuccess("");
    setTransaction(null);

    try {
      const result = await getTransaction(transactionId.trim());

      setTransaction(result);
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
        <section className="account-card">
          <h2>Create Transaction</h2>

          <form onSubmit={handleCreateTransaction}>
            <label>Source Account UUID</label>
            <input
              type="text"
              value={sourceAccountId}
              onChange={(event) =>
                setSourceAccountId(event.target.value)
              }
              required
            />

            <label>Destination Account UUID</label>
            <input
              type="text"
              value={destinationAccountId}
              onChange={(event) =>
                setDestinationAccountId(event.target.value)
              }
              required
            />

            <label>Amount</label>
            <input
              type="number"
              min="0.01"
              step="0.01"
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
              required
            />

            <button type="submit" disabled={loading}>
              {loading ? "Processing..." : "Create Transaction"}
            </button>
          </form>
        </section>

        <section className="account-card">
          <h2>Find Transaction</h2>

          <form onSubmit={handleSearchTransaction}>
            <label>Transaction UUID</label>
            <input
              type="text"
              value={transactionId}
              onChange={(event) =>
                setTransactionId(event.target.value)
              }
              required
            />

            <button type="submit" disabled={loading}>
              {loading ? "Searching..." : "Search Transaction"}
            </button>
          </form>
        </section>
      </div>

      {error && <p className="error-message">{error}</p>}
      {success && <p className="success-message">{success}</p>}

      {transaction && (
        <section className="account-card account-result">
          <h2>Transaction Details</h2>

          <p>
            <strong>Transaction ID:</strong> {transaction.id}
          </p>

          <p>
            <strong>Amount:</strong> ₹{transaction.amount}
          </p>

          <p>
            <strong>Status:</strong> {transaction.status}
          </p>

          <p>
            <strong>Created At:</strong> {transaction.createdAt}
          </p>
        </section>
      )}
    </div>
  );
}

export default Transactions;