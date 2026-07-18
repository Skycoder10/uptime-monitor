import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { Monitor } from '../models/monitor.model';
import { MonitorService } from './monitor.service';

describe('MonitorService', () => {
  let service: MonitorService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(MonitorService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('lists monitors via GET /api/monitors', () => {
    const mockMonitors: Monitor[] = [
      {
        id: 1,
        url: 'https://example.com',
        name: 'example',
        checkIntervalSeconds: 60,
        createdAt: new Date().toISOString(),
        status: 'UP',
        lastStatusCode: 200,
        lastResponseTimeMs: 120,
        lastCheckedAt: new Date().toISOString(),
        lastError: null
      }
    ];

    service.list().subscribe((monitors) => {
      expect(monitors).toEqual(mockMonitors);
    });

    const req = httpMock.expectOne('/api/monitors');
    expect(req.request.method).toBe('GET');
    req.flush(mockMonitors);
  });

  it('creates a monitor via POST /api/monitors', () => {
    service.create({ url: 'https://example.com' }).subscribe();

    const req = httpMock.expectOne('/api/monitors');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ url: 'https://example.com' });
    req.flush({});
  });

  it('deletes a monitor via DELETE /api/monitors/:id', () => {
    service.delete(5).subscribe();

    const req = httpMock.expectOne('/api/monitors/5');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });
});
