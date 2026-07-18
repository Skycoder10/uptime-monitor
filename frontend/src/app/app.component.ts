import { Component } from '@angular/core';
import { MonitorListComponent } from './components/monitor-list/monitor-list.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [MonitorListComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent {}
