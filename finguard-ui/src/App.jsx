import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
} from "react-router-dom";

import Sidebar from "./components/Sidebar";

import Dashboard from "./pages/Dashboard";
import Accounts from "./pages/Accounts";
import Transactions from "./pages/Transactions";
import TransactionHistory from "./pages/TransactionHistory";
import FraudDetection from "./pages/FraudDetection";
import Monitoring from "./pages/Monitoring";

import "./App.css";

function App() {
  return (
    <BrowserRouter>
      <div className="app-layout">
        <Sidebar />

        <main className="main-content">
          <Routes>
            <Route path="/" element={<Dashboard />} />

            <Route path="/accounts" element={<Accounts />} />

            <Route
              path="/transactions"
              element={<Transactions />}
            />

            <Route
              path="/history"
              element={<TransactionHistory />}
            />

            <Route
              path="/fraud"
              element={<FraudDetection />}
            />

            <Route
              path="/monitoring"
              element={<Monitoring />}
            />

            <Route
              path="*"
              element={<Navigate to="/" replace />}
            />
          </Routes>
        </main>
      </div>
    </BrowserRouter>
  );
}

export default App;