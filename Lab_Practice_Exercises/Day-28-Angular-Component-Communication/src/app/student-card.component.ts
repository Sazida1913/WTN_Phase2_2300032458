import { Component, EventEmitter, Input, Output } from '@angular/core';

export interface StudentItem {
  id: number;
  name: string;
  department: string;
  marks: number;
}

@Component({
  selector: 'app-student-card',
  standalone: true,
  template: `
    <div class="card" style="cursor:pointer" (click)="selectStudent()">
      <h4 style="margin:0 0 6px">{{ student.name }}</h4>
      <p style="margin:4px 0">Dept: {{ student.department }}</p>
      <p style="margin:4px 0">Marks: <strong>{{ student.marks }}%</strong></p>
      <button type="button" (click)="$event.stopPropagation(); selectStudent()">Select Student</button>
    </div>
  `
})
export class StudentCardComponent {
  @Input({ required: true }) student!: StudentItem;
  @Output() studentSelected = new EventEmitter<StudentItem>();

  selectStudent() {
    this.studentSelected.emit(this.student);
  }
}
