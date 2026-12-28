import { Component } from '@angular/core';
import { ChildComponent } from './child.component';
import { StudentItem } from './student-card.component';

@Component({
  selector: 'app-parent',
  standalone: true,
  imports: [ChildComponent],
  template: `
    <div class="card">
      <h2>Parent Component (Receives &#64;Output Events)</h2>
      @if (selected) {
        <p style="background:#dbeafe; padding:10px; border-radius:6px;">
          Selected from Child: <strong>{{ selected.name }}</strong> ({{ selected.department }} — {{ selected.marks }}%)
        </p>
      } @else {
        <p>Click any StudentCard below to emit data from Child to Parent.</p>
      }
      <app-child [students]="students" (notifyParent)="onStudentSelected($event)"></app-child>
    </div>
  `
})
export class ParentComponent {
  students: StudentItem[] = [
    { id: 1, name: 'Aarav Sharma', department: 'CSE', marks: 88.5 },
    { id: 2, name: 'Priya Nair', department: 'ECE', marks: 91.0 },
    { id: 3, name: 'Rohan Verma', department: 'IT', marks: 76.5 },
    { id: 4, name: 'Diya Patel', department: 'CSE', marks: 94.0 },
  ];
  selected: StudentItem | null = null;

  onStudentSelected(student: StudentItem) {
    this.selected = student;
  }
}
