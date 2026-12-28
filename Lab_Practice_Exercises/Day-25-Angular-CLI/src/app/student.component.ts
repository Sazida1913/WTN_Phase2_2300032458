import { Component } from '@angular/core';

@Component({
  selector: 'app-student',
  standalone: true,
  template: `
    <div class="card">
      <h2>Student Component</h2>
      <p><strong>ID:</strong> 101 | <strong>Name:</strong> Aarav Sharma | <strong>Department:</strong> CSE</p>
    </div>
  `
})
export class StudentComponent {}
