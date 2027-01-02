import Header from "../components/Header";
import StatCard from "../components/StatCard";
import RecentTransactions from "../components/RecentTransactions";

function Dashboard() {
  return (
    <>
      <Header />

      <div className="stats-grid">
        <StatCard
          title="Total Accounts"
          value="128"
          subtitle="Registered accounts"
          color="blue"
        />

        <StatCard
          title="Total Transactions"
          value="1,542"
          subtitle="Processed transactions"
          color="green"
        />

        <StatCard
          title="Fraud Alerts"
          value="23"
          subtitle="High-risk assessments"
          color="red"
        />

        <StatCard
          title="Fraud Detection Rate"
          value="98.2%"
          subtitle="Illustrative value, not a measured result"
          color="purple"
        />
      </div>

      <RecentTransactions />
    </>
  );
}

export default Dashboard;