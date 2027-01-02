import apiClient from "./apiClient";

export async function createTransaction(
  transactionData,
  idempotencyKey
) {
  const response = await apiClient.post(
    "/transactions",
    transactionData,
    {
      headers: {
        "Idempotency-Key": idempotencyKey,
      },
    }
  );

  return response.data;
}

export async function getTransaction(transactionId) {
  const response = await apiClient.get(
    `/transactions/${encodeURIComponent(transactionId)}`
  );

  return response.data;
}

export async function getAccountTransactions(accountId) {
  const response = await apiClient.get(
    `/accounts/${encodeURIComponent(accountId)}/transactions`
  );

  return response.data;
}