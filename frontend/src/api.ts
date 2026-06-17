// Thin client for the Minha Vez API. The frontend is render-only (SPEC section 7).

export interface PingResponse {
  status: string;
  service: string;
}

export async function fetchPing(): Promise<PingResponse> {
  const response = await fetch("/api/ping");
  if (!response.ok) {
    throw new Error(`Ping failed with status ${response.status}`);
  }
  return (await response.json()) as PingResponse;
}
