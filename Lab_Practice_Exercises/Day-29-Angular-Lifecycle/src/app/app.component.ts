import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LifecycleStudentComponent } from './lifecycle-student.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [FormsModule, LifecycleStudentComponent],
  template: `
    <header><h1 style="margin:0">Day-29: Angular Lifecycle Methods (All 8 Hooks)</h1></header>
    <main class="container">
      <div class="card">
        <input [(ngModel)]="name" placeholder="Change Input to trigger ngOnChanges()" />
        <button style="margin-left:8px" (click)="visible = !visible">{{ visible ? 'Destroy Component (ngOnDestroy)' : 'Recreate Component' }}</button>
      </div>
      @if (visible) {
        <app-lifecycle-student [studentName]="name" (hookLogged)="onLog($event)"></app-lifecycle-student>
      }
      <div class="card">
        <h3>Execution Log (also printed via console.log)</h3>
        <ul>@for (l of logs; track $index) { <li><code>{{ l }}</code></li> }</ul>
      </div>
    </main>
  `
})
export class AppComponent {
  name = 'Aarav Sharma';
  visible = true;
  logs: string[] = [];

  onLog(msg: string) {
    this.logs = [msg, ...this.logs].slice(0, 15);
  }
}
