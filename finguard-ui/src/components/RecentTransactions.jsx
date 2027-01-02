const transactions = [
  {
    id: "TXN-1001",
    amount: 2500,
    status: "COMPLETED",
    risk: "LOW",
  },
  {
    id: "TXN-1002",
    amount: 45000,
    status: "COMPLETED",
    risk: "MEDIUM",
  },
  {
    id: "TXN-1003",
    amount: 125000,
    status: "FLAGGED",
    risk: "HIGH",
  },
];

function RecentTransactions() {
  return (
    <section className="table-section">
      <div className="section-heading">
        <h2>Recent Transactions</h2>
        <span>Sample data</span>
      </div>

      <div className="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>Transaction ID</th>
              <th>Amount</th>
              <th>Status</th>
              <th>Risk Level</th>
            </tr>
          </thead>

          <tbody>
            {transactions.map((transaction) => (
              <tr key={transaction.id}>
                <td>{transaction.id}</td>
                <td>₹{transaction.amount.toLocaleString("en-IN")}</td>
                <td>
                  <span className="status-text">
                    {transaction.status}
                  </span>
                </td>
                <td>
                  <span
                    className={`risk-badge ${transaction.risk.toLowerCase()}`}
                  >
                    {transaction.risk}
                  </span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

export default RecentTransactions;