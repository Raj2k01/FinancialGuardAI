import { useState } from "react";
import { getAccountTransactions } from "../api/transactionApi";

function TransactionHistory() {
  const [accountId, setAccountId] = useState("");
  const [transactions, setTransactions] = useState([]);

  const [loading, setLoading] = useState(false);
  const [searched, setSearched] = useState(false);
  const [error, setError] = useState("");

  async function handleSearch(event) {
    event.preventDefault();

    const id = accountId.trim();

    if (!id) {
      setError("Please enter an account UUID.");
      return;
    }

    setLoading(true);
    setError("");
    setSearched(false);
    setTransactions([]);

    try {
      const result = await getAccountTransactions(id);

      // Supports a plain array or a paginated response.
      const items = Array.isArray(result)
        ? result
        : Array.isArray(result?.content)
        ? result.content
        : [];

      setTransactions(items);
      setSearched(true);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to retrieve transaction history."
      );
    } finally {
      setLoading(false);
    }
  }

  function formatAmount(amount) {
    if (amount === null || amount === undefined) {
      return "N/A";
    }

    const numericAmount = Number(amount);

    if (!Number.isFinite(numericAmount)) {
      return String(amount);
    }

    return numericAmount.toLocaleString("en-IN", {
      style: "currency",
      currency: "INR",
    });
  }

  function formatDate(date) {
    if (!date) {
      return "N/A";
    }

    const parsedDate = new Date(date);

    if (Number.isNaN(parsedDate.getTime())) {
      return String(date);
    }

    return parsedDate.toLocaleString("en-IN");
  }

  return (
    <div className="history-page">
      <h1>Transaction History</h1>

      <p>
        View transactions associated with a FinGuard AI account.
      </p>

      <section className="account-card history-search">
        <h2>Search Account Transactions</h2>

        <form onSubmit={handleSearch}>
          <label htmlFor="history-account-id">
            Account UUID
          </label>

          <input
            id="history-account-id"
            type="text"
            value={accountId}
            onChange={(event) =>
              setAccountId(event.target.value)
            }
            placeholder="Enter account UUID"
            required
          />

          <button type="submit" disabled={loading}>
            {loading ? "Loading..." : "View Transactions"}
          </button>
        </form>
      </section>

      {error && (
        <p className="error-message" role="alert">
          {error}
        </p>
      )}

      {searched && (
        <section className="table-section history-results">
          <div className="section-heading">
            <h2>Transactions</h2>

            <span>
              {transactions.length} transaction(s) loaded
            </span>
          </div>

          {transactions.length === 0 ? (
            <p>No transactions found for this account.</p>
          ) : (
            <div className="table-wrapper">
              <table>
                <thead>
                  <tr>
                    <th>Transaction ID</th>
                    <th>Amount</th>
                    <th>Status</th>
                    <th>Created At</th>
                  </tr>
                </thead>

                <tbody>
                  {transactions.map((transaction, index) => (
                    <tr key={transaction.id ?? index}>
                      <td>{transaction.id ?? "N/A"}</td>

                      <td>
                        {formatAmount(transaction.amount)}
                      </td>

                      <td>
                        <span className="status-text">
                          {transaction.status ?? "UNKNOWN"}
                        </span>
                      </td>

                      <td>
                        {formatDate(transaction.createdAt)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </div>
  );
}

export default TransactionHistory;