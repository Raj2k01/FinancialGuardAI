import { useCallback, useEffect, useState } from "react";

import {
  getApplicationHealth,
  getMetric,
} from "../api/monitoringApi";

const METRICS = {
  processed: "finguard.kafka.events.processed",
  duplicates: "finguard.kafka.events.duplicates",
  deadletter: "finguard.kafka.events.deadletter",
  jvmMemory: "jvm.memory.used",
};

function getMeasurement(metric) {
  if (!metric?.measurements) {
    return null;
  }

  const measurement = metric.measurements.find(
    (item) =>
      item.statistic === "COUNT" ||
      item.statistic === "VALUE"
  );

  return measurement?.value ?? null;
}

function Monitoring() {
  const [health, setHealth] = useState("UNKNOWN");

  const [metrics, setMetrics] = useState({
    processed: null,
    duplicates: null,
    deadletter: null,
    jvmMemory: null,
  });

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [lastUpdated, setLastUpdated] = useState(null);

  const loadMonitoringData = useCallback(async () => {
    setError("");

    try {
      const results = await Promise.allSettled([
        getApplicationHealth(),
        getMetric(METRICS.processed),
        getMetric(METRICS.duplicates),
        getMetric(METRICS.deadletter),
        getMetric(METRICS.jvmMemory),
      ]);

      const [
        healthResult,
        processedResult,
        duplicatesResult,
        deadletterResult,
        jvmResult,
      ] = results;

      if (healthResult.status === "fulfilled") {
        setHealth(healthResult.value.status ?? "UNKNOWN");
      } else {
        setHealth("UNAVAILABLE");
      }

      setMetrics({
        processed:
          processedResult.status === "fulfilled"
            ? getMeasurement(processedResult.value)
            : null,

        duplicates:
          duplicatesResult.status === "fulfilled"
            ? getMeasurement(duplicatesResult.value)
            : null,

        deadletter:
          deadletterResult.status === "fulfilled"
            ? getMeasurement(deadletterResult.value)
            : null,

        jvmMemory:
          jvmResult.status === "fulfilled"
            ? getMeasurement(jvmResult.value)
            : null,
      });

      if (results.some((result) => result.status === "rejected")) {
        setError("Some monitoring metrics could not be loaded.");
      }

      setLastUpdated(new Date());
    } catch {
      setError("Unable to load monitoring data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadMonitoringData();

    const interval = setInterval(loadMonitoringData, 15000);

    return () => clearInterval(interval);
  }, [loadMonitoringData]);

  function displayValue(value) {
    return value === null ? "N/A" : value.toLocaleString("en-IN");
  }

  function displayMemory(bytes) {
    if (bytes === null) {
      return "N/A";
    }

    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  return (
    <div className="monitoring-page">
      <div className="monitoring-header">
        <div>
          <h1>Application Monitoring</h1>
          <p>
            Real-time monitoring of FinGuard AI services.
          </p>
        </div>

        <button
          className="refresh-button"
          onClick={loadMonitoringData}
          disabled={loading}
        >
          Refresh
        </button>
      </div>

      {error && (
        <p className="error-message" role="alert">
          {error}
        </p>
      )}

      <div className="monitoring-grid">
        <div className="monitoring-card">
          <p>Application Health</p>

          <h2
            className={
              health === "UP"
                ? "health-up"
                : "health-down"
            }
          >
            {health}
          </h2>
        </div>

        <div className="monitoring-card">
          <p>Kafka Processed Events</p>
          <h2>{displayValue(metrics.processed)}</h2>
        </div>

        <div className="monitoring-card">
          <p>Kafka Duplicate Events</p>
          <h2>{displayValue(metrics.duplicates)}</h2>
        </div>

        <div className="monitoring-card">
          <p>Kafka Dead-Letter Events</p>
          <h2>{displayValue(metrics.deadletter)}</h2>
        </div>

        <div className="monitoring-card">
          <p>JVM Memory Usage</p>
          <h2>{displayMemory(metrics.jvmMemory)}</h2>
        </div>
      </div>

      <p className="monitoring-updated">
        {lastUpdated
          ? `Last updated: ${lastUpdated.toLocaleTimeString()}`
          : "Loading monitoring data..."}
      </p>
    </div>
  );
}

export default Monitoring;