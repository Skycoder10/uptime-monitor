export type MonitorStatus = 'UP' | 'DOWN' | 'PENDING';

export interface Monitor {
  id: number;
  url: string;
  name: string | null;
  checkIntervalSeconds: number;
  createdAt: string;
  status: MonitorStatus;
  lastStatusCode: number | null;
  lastResponseTimeMs: number | null;
  lastCheckedAt: string | null;
  lastError: string | null;
}

export interface CreateMonitorRequest {
  url: string;
  name?: string;
  checkIntervalSeconds?: number;
}
