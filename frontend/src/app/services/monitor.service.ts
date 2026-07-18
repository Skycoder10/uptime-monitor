import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CreateMonitorRequest, Monitor } from '../models/monitor.model';

@Injectable({ providedIn: 'root' })
export class MonitorService {
  private readonly baseUrl = '/api/monitors';

  constructor(private readonly http: HttpClient) {}

  list(): Observable<Monitor[]> {
    return this.http.get<Monitor[]>(this.baseUrl);
  }

  create(request: CreateMonitorRequest): Observable<Monitor> {
    return this.http.post<Monitor>(this.baseUrl, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
