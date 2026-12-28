import { Component, EventEmitter, Input, Output } from '@angular/core';
import { StudentCardComponent, StudentItem } from './student-card.component';

@Component({
  selector: 'app-child',
  standalone: true,
  imports: [StudentCardComponent],
  template: `
    <div class="grid">
      @for (s of students; track s.id) {
        <app-student-card [student]="s" (studentSelected)="notifyParent.emit($event)"></app-student-card>
      }
    </div>
  `
})
export class ChildComponent {
  @Input() students: StudentItem[] = [];
  @Output() notifyParent = new EventEmitter<StudentItem>();
}
