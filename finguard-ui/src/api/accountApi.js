import apiClient from "./apiClient";

export async function createAccount(accountData) {
  const response = await apiClient.post("/accounts", accountData);

  return response.data;
}

export async function getAccount(accountId) {
  const response = await apiClient.get(`/accounts/${accountId}`);

  return response.data;
}