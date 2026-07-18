import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { CreateMonitorRequest } from '../../models/monitor.model';

@Component({
  selector: 'app-add-monitor-dialog',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule
  ],
  templateUrl: './add-monitor-dialog.component.html',
  styleUrl: './add-monitor-dialog.component.scss'
})
export class AddMonitorDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<AddMonitorDialogComponent>);

  readonly form = this.fb.group({
    url: ['', [Validators.required, Validators.pattern(/^https?:\/\/.+/)]],
    name: [''],
    checkIntervalSeconds: [60, [Validators.required, Validators.min(10), Validators.max(3600)]]
  });

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    const request: CreateMonitorRequest = {
      url: value.url!,
      name: value.name?.trim() ? value.name.trim() : undefined,
      checkIntervalSeconds: value.checkIntervalSeconds ?? undefined
    };
    this.dialogRef.close(request);
  }

  cancel(): void {
    this.dialogRef.close();
  }
}
