import { NavLink } from "react-router-dom";

const navigation = [
  { path: "/", label: "Dashboard" },
  { path: "/accounts", label: "Accounts" },
  { path: "/transactions", label: "Transactions" },
  { path: "/history", label: "Transaction History" },
  { path: "/fraud", label: "Fraud Detection" },
  { path: "/monitoring", label: "Monitoring" },
];

function Sidebar() {
  return (
    <aside className="sidebar">
      <h2 className="logo">FinGuard AI</h2>

      <nav className="sidebar-nav">
        {navigation.map((item) => (
          <NavLink
            key={item.path}
            to={item.path}
            end={item.path === "/"}
            className={({ isActive }) =>
              isActive ? "active" : ""
            }
          >
            {item.label}
          </NavLink>
        ))}
      </nav>
    </aside>
  );
}

export default Sidebar;