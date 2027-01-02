import { useState } from "react";

import { createAccount, getAccount } from "../api/accountApi";

function Accounts() {
  const [name, setName] = useState("");
  const [initialBalance, setInitialBalance] = useState("");

  const [accountId, setAccountId] = useState("");
  const [account, setAccount] = useState(null);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  async function handleCreateAccount(event) {
    event.preventDefault();

    setLoading(true);
    setError("");
    setSuccess("");

    try {
      const accountData = {
        name: name.trim(),
        initialBalance: Number(initialBalance),
      };

      const createdAccount = await createAccount(accountData);

      setAccount(createdAccount);
      setAccountId(createdAccount.id ?? "");

      setSuccess("Account created successfully!");

      setName("");
      setInitialBalance("");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to create account. Please try again."
      );
    } finally {
      setLoading(false);
    }
  }

  async function handleSearchAccount(event) {
    event.preventDefault();

    setLoading(true);
    setError("");
    setSuccess("");
    setAccount(null);

    try {
      const result = await getAccount(accountId.trim());

      setAccount(result);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Account not found or backend unavailable."
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="accounts-page">
      <h1>Account Management</h1>
      <p>Create and retrieve FinGuard AI bank accounts.</p>

      <div className="account-grid">
        <section className="account-card">
          <h2>Create Account</h2>

          <form onSubmit={handleCreateAccount}>
            <label>Account Holder Name</label>

            <input
              type="text"
              value={name}
              onChange={(event) => setName(event.target.value)}
              required
            />

            <label>Initial Balance</label>

            <input
              type="number"
              min="0"
              step="0.01"
              value={initialBalance}
              onChange={(event) =>
                setInitialBalance(event.target.value)
              }
              required
            />

            <button type="submit" disabled={loading}>
              {loading ? "Processing..." : "Create Account"}
            </button>
          </form>
        </section>

        <section className="account-card">
          <h2>Find Account</h2>

          <form onSubmit={handleSearchAccount}>
            <label>Account UUID</label>

            <input
              type="text"
              value={accountId}
              onChange={(event) => setAccountId(event.target.value)}
              placeholder="Enter account UUID"
              required
            />

            <button type="submit" disabled={loading}>
              {loading ? "Searching..." : "Search Account"}
            </button>
          </form>
        </section>
      </div>

      {error && <p className="error-message">{error}</p>}

      {success && <p className="success-message">{success}</p>}

      {account && (
        <section className="account-card account-result">
          <h2>Account Details</h2>

          <p>
            <strong>Account ID:</strong> {account.id}
          </p>

          <p>
            <strong>Name:</strong> {account.name}
          </p>

          <p>
            <strong>Balance:</strong> ₹{account.balance}
          </p>
        </section>
      )}
    </div>
  );
}

export default Accounts;