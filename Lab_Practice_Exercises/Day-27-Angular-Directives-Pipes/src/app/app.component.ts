import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <header><h1 style="margin:0">Day-27: Directives, Control Flow & Built-in Pipes</h1></header>
    <main class="container">
      <div class="card">
        <label>Filter Department: </label>
        <select [(ngModel)]="selectedDept">
          <option value="ALL">ALL</option>
          <option value="CSE">CSE</option>
          <option value="ECE">ECE</option>
          <option value="IT">IT</option>
        </select>
        <p style="margin-top:8px;">
          Showing <strong>{{ filteredStudents.length }}</strong> students |
          Joined Date Pipe: {{ today | date:'fullDate' }} |
          Fee Currency Pipe: {{ 45000 | currency:'INR' }}
        </p>

        <!-- Modern Control Flow (@if / @for / @switch) -->
        <h3>Modern Control Flow (&#64;if / &#64;for / &#64;switch)</h3>
        @if (filteredStudents.length === 0) {
          <p>No students in this department.</p>
        } @else {
          <table>
            <thead><tr><th>Name (UpperCasePipe)</th><th>Dept (LowerCasePipe)</th><th>Marks (DecimalPipe)</th><th>Tier (&#64;switch)</th></tr></thead>
            <tbody>
              @for (s of filteredStudents; track s.id) {
                <tr [ngClass]="{ 'high-row': s.marks >= 85 }">
                  <td>{{ s.name | uppercase }}</td>
                  <td>{{ s.dept | lowercase }}</td>
                  <td [ngStyle]="{ color: s.marks >= 40 ? '#166534' : '#dc2626', fontWeight: '600' }">{{ s.marks | number:'1.2-2' }}</td>
                  <td>
                    @switch (true) {
                      @case (s.marks >= 85) { <span class="pass">Distinction</span> }
                      @case (s.marks >= 40) { <span>Pass</span> }
                      @default { <span class="fail">Needs Retry</span> }
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }

        <!-- Traditional Structural Directives (*ngIf / *ngFor / *ngSwitch) -->
        <h3 style="margin-top:20px;">Traditional Structural Directives (*ngIf / *ngFor / *ngSwitch)</h3>
        <div *ngIf="filteredStudents.length > 0">
          <div *ngFor="let s of filteredStudents" [ngSwitch]="s.dept">
            <span *ngSwitchCase="'CSE'">[CSE Track] {{ s.name }}</span>
            <span *ngSwitchCase="'ECE'">[ECE Track] {{ s.name }}</span>
            <span *ngSwitchDefault>[General Track] {{ s.name }}</span>
          </div>
        </div>
      </div>
    </main>
  `,
  styles: [`.high-row { background: #f0fdf4; }`]
})
export class AppComponent {
  selectedDept = 'ALL';
  today = new Date();
  students = [
    { id: 1, name: 'Aarav Sharma', dept: 'CSE', marks: 88.5 },
    { id: 2, name: 'Priya Nair', dept: 'ECE', marks: 91.25 },
    { id: 3, name: 'Rohan Verma', dept: 'IT', marks: 38.0 },
    { id: 4, name: 'Diya Patel', dept: 'CSE', marks: 95.75 },
  ];

  get filteredStudents() {
    return this.selectedDept === 'ALL'
      ? this.students
      : this.students.filter((s) => s.dept === this.selectedDept);
  }
}
