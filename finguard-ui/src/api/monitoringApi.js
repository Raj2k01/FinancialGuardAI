import axios from "axios";

const monitoringClient = axios.create({
  baseURL: "/actuator",
  timeout: 10000,
});

export async function getApplicationHealth() {
  const response = await monitoringClient.get("/health");

  return response.data;
}

export async function getMetric(metricName) {
  const response = await monitoringClient.get(
    `/metrics/${encodeURIComponent(metricName)}`
  );

  return response.data;
}