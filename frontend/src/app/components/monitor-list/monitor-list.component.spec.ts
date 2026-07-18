import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed, discardPeriodicTasks, fakeAsync, tick } from '@angular/core/testing';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { Monitor } from '../../models/monitor.model';
import { MonitorListComponent } from './monitor-list.component';

describe('MonitorListComponent', () => {
  let fixture: ComponentFixture<MonitorListComponent>;
  let httpMock: HttpTestingController;

  const mockMonitors: Monitor[] = [
    {
      id: 1,
      url: 'https://example.com',
      name: 'healthy service',
      checkIntervalSeconds: 60,
      createdAt: '2026-01-01T00:00:00Z',
      status: 'UP',
      lastStatusCode: 200,
      lastResponseTimeMs: 42,
      lastCheckedAt: '2026-01-01T00:01:00Z',
      lastError: null
    },
    {
      id: 2,
      url: 'https://broken.example.invalid',
      name: 'broken service',
      checkIntervalSeconds: 60,
      createdAt: '2026-01-01T00:00:00Z',
      status: 'DOWN',
      lastStatusCode: null,
      lastResponseTimeMs: null,
      lastCheckedAt: '2026-01-01T00:01:00Z',
      lastError: 'Unreachable: connection refused'
    }
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MonitorListComponent, NoopAnimationsModule],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();

    fixture = TestBed.createComponent(MonitorListComponent);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('renders an UP badge and a DOWN badge based on each monitor status', fakeAsync(() => {
    fixture.detectChanges();
    tick(0);

    httpMock.expectOne('/api/monitors').flush(mockMonitors);
    tick();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const badges = compiled.querySelectorAll('app-status-badge .status-badge');

    expect(badges.length).toBe(2);
    expect(badges[0].classList).toContain('up');
    expect(badges[1].classList).toContain('down');

    fixture.destroy();
    discardPeriodicTasks();
  }));

  it('marks the row for a down monitor with the row-down class', fakeAsync(() => {
    fixture.detectChanges();
    tick(0);

    httpMock.expectOne('/api/monitors').flush(mockMonitors);
    tick();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const downRow = compiled.querySelector('tr.row-down');
    expect(downRow).toBeTruthy();
    expect(downRow?.textContent).toContain('broken service');

    fixture.destroy();
    discardPeriodicTasks();
  }));

  it('shows the empty state when there are no monitors', fakeAsync(() => {
    fixture.detectChanges();
    tick(0);

    httpMock.expectOne('/api/monitors').flush([]);
    tick();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('No URLs are being monitored yet');

    fixture.destroy();
    discardPeriodicTasks();
  }));
});
