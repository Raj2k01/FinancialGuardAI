import { useState } from "react";
import { createAccount, getAccount } from "../api/accountApi";

function Accounts() {
  const [accountNumber, setAccountNumber] = useState("");
  const [ownerName, setOwnerName] = useState("");
  const [currency, setCurrency] = useState("INR");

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
        accountNumber: accountNumber.trim(),
        ownerName: ownerName.trim(),
        currency,
      };

      const createdAccount = await createAccount(accountData);

      setAccount(createdAccount);
      setAccountId(createdAccount.id);

      setSuccess("Account created successfully!");

      setAccountNumber("");
      setOwnerName("");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to create account."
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
          "Account not found."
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

            <label>Account Number</label>
            <input
              type="text"
              maxLength={32}
              value={accountNumber}
              onChange={(e) =>
                setAccountNumber(e.target.value)
              }
              required
            />

            <label>Account Holder Name</label>
            <input
              type="text"
              maxLength={120}
              value={ownerName}
              onChange={(e) =>
                setOwnerName(e.target.value)
              }
              required
            />

            <label>Currency</label>
            <select
              value={currency}
              onChange={(e) => setCurrency(e.target.value)}
              required
            >
              <option value="INR">INR</option>
              <option value="USD">USD</option>
              <option value="EUR">EUR</option>
            </select>

            <button type="submit" disabled={loading}>
              {loading ? "Creating..." : "Create Account"}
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
              onChange={(e) => setAccountId(e.target.value)}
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

          <p><strong>ID:</strong> {account.id}</p>
          <p><strong>Account Number:</strong> {account.accountNumber}</p>
          <p><strong>Owner:</strong> {account.ownerName}</p>
          <p><strong>Currency:</strong> {account.currency}</p>
          <p><strong>Status:</strong> {account.status}</p>
          <p><strong>Created At:</strong> {account.createdAt}</p>
        </section>
      )}
    </div>
  );
}

export default Accounts;