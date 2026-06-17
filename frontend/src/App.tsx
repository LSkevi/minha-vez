import { useEffect, useState } from "react";
import { fetchPing } from "./api";

type BackendStatus =
  | { kind: "loading" }
  | { kind: "ok"; service: string }
  | { kind: "error"; message: string };

export function App() {
  const [status, setStatus] = useState<BackendStatus>({ kind: "loading" });

  useEffect(() => {
    let active = true;
    fetchPing()
      .then((ping) => {
        if (active) {
          setStatus({ kind: "ok", service: ping.service });
        }
      })
      .catch((error: unknown) => {
        if (active) {
          const message = error instanceof Error ? error.message : "unknown error";
          setStatus({ kind: "error", message });
        }
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <main>
      <h1>Minha Vez</h1>
      <p>It is your turn. What can you actually do right now?</p>
      <BackendBadge status={status} />
    </main>
  );
}

function BackendBadge({ status }: { status: BackendStatus }) {
  switch (status.kind) {
    case "loading":
      return <p>Checking backend...</p>;
    case "ok":
      return <p>Backend reachable: {status.service}</p>;
    case "error":
      return <p>Backend unreachable: {status.message}</p>;
  }
}
