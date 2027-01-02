import apiClient from "./apiClient";

export async function assessFraud(transactionId) {
  const response = await apiClient.post(
    `/fraud/assess/${encodeURIComponent(transactionId)}`
  );

  return response.data;
}

export async function getLatestFraudAssessment(transactionId) {
  const response = await apiClient.get(
    `/fraud/assessments/${encodeURIComponent(transactionId)}/latest`
  );

  return response.data;
}