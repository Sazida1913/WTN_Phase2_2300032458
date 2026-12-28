import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-student',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="card">
      <h2>Student Profile Page (All 4 Data Bindings)</h2>
      <!-- Property Binding -->
      <img [src]="avatarUrl" [alt]="studentName" width="72" height="72" style="border-radius:50%; border:2px solid #cbd5e1;" />
      <!-- Interpolation -->
      <h3>{{ studentName }} ({{ department }})</h3>
      <p>ID: {{ studentID }} | Marks: {{ marks }}% | Status: <strong>{{ marks >= 40 ? 'PASS' : 'FAIL' }}</strong></p>
      <!-- Two-way Binding (ngModel) -->
      <div style="display:flex; gap:10px; flex-wrap:wrap; margin:12px 0;">
        <input [(ngModel)]="studentName" placeholder="Edit Name" />
        <input [(ngModel)]="department" placeholder="Edit Department" />
        <input [(ngModel)]="marks" type="number" min="0" max="100" />
      </div>
      <!-- Event Binding + Property Binding [disabled] -->
      <button (click)="addBonus()" [disabled]="marks >= 100">Add +2 Bonus Marks</button>
      <button class="secondary" style="margin-left:8px" (click)="resetProfile()">Reset</button>
      <p style="color:#475569; margin-top:8px;">{{ lastAction }}</p>
    </div>
  `
})
export class StudentComponent {
  studentID = 101;
  studentName = 'Aarav Sharma';
  department = 'CSE';
  marks = 88;
  avatarUrl = 'https://api.dicebear.com/9.x/initials/svg?seed=AS';
  lastAction = 'Edit fields above or click Add Bonus Marks.';

  addBonus() {
    this.marks = Math.min(100, this.marks + 2);
    this.lastAction = `Event binding triggered: updated marks to ${this.marks}`;
  }

  resetProfile() {
    this.studentName = 'Aarav Sharma';
    this.department = 'CSE';
    this.marks = 88;
    this.lastAction = 'Profile reset to defaults.';
  }
}
