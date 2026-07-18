import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Subscription, interval, startWith, switchMap } from 'rxjs';
import { CreateMonitorRequest, Monitor } from '../../models/monitor.model';
import { MonitorService } from '../../services/monitor.service';
import { AddMonitorDialogComponent } from '../add-monitor-dialog/add-monitor-dialog.component';
import { StatusBadgeComponent } from '../status-badge/status-badge.component';

const POLL_INTERVAL_MS = 5000;

@Component({
  selector: 'app-monitor-list',
  standalone: true,
  imports: [
    CommonModule,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatDialogModule,
    MatTooltipModule,
    MatProgressSpinnerModule,
    StatusBadgeComponent
  ],
  templateUrl: './monitor-list.component.html',
  styleUrl: './monitor-list.component.scss'
})
export class MonitorListComponent implements OnInit, OnDestroy {
  readonly monitors = signal<Monitor[]>([]);
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly displayedColumns = [
    'status',
    'name',
    'url',
    'statusCode',
    'responseTime',
    'interval',
    'lastChecked',
    'actions'
  ];

  private pollSubscription?: Subscription;

  constructor(
    private readonly monitorService: MonitorService,
    private readonly dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.pollSubscription = interval(POLL_INTERVAL_MS)
      .pipe(
        startWith(0),
        switchMap(() => this.monitorService.list())
      )
      .subscribe({
        next: (data) => {
          this.monitors.set(data);
          this.loading.set(false);
          this.errorMessage.set(null);
        },
        error: () => {
          this.loading.set(false);
          this.errorMessage.set('Unable to reach the backend API. Retrying...');
        }
      });
  }

  ngOnDestroy(): void {
    this.pollSubscription?.unsubscribe();
  }

  openAddDialog(): void {
    const dialogRef = this.dialog.open(AddMonitorDialogComponent, { width: '420px' });
    dialogRef.afterClosed().subscribe((result: CreateMonitorRequest | undefined) => {
      if (result) {
        this.monitorService.create(result).subscribe(() => this.refreshNow());
      }
    });
  }

  deleteMonitor(monitor: Monitor): void {
    this.monitorService.delete(monitor.id).subscribe(() => this.refreshNow());
  }

  private refreshNow(): void {
    this.monitorService.list().subscribe((data) => this.monitors.set(data));
  }
}
