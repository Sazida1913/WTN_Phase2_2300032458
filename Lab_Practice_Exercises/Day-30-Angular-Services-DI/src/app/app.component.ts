import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Student, StudentService } from './student.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [FormsModule],
  template: `
    <header><h1 style="margin:0">Day-30: Angular Services & Dependency Injection</h1></header>
    <main class="container">
      <div class="card">
        <h3>{{ editId ? 'Update Student #' + editId : 'Add Student via StudentService' }}</h3>
        <div style="display:flex; gap:8px; flex-wrap:wrap;">
          <input [(ngModel)]="form.studentName" placeholder="Name" />
          <input [(ngModel)]="form.department" placeholder="Department" />
          <input [(ngModel)]="form.email" placeholder="Email" />
          <input [(ngModel)]="form.marks" type="number" placeholder="Marks" style="width:90px" />
          <button (click)="save()">{{ editId ? 'Update' : 'Add' }}</button>
        </div>
      </div>
      <div class="card">
        <table>
          <thead><tr><th>ID</th><th>Name</th><th>Dept</th><th>Email</th><th>Marks</th><th>Actions</th></tr></thead>
          <tbody>
            @for (s of students; track s.studentID) {
              <tr>
                <td>{{ s.studentID }}</td><td>{{ s.studentName }}</td><td>{{ s.department }}</td>
                <td>{{ s.email }}</td><td>{{ s.marks }}</td>
                <td>
                  <button class="secondary" (click)="edit(s)">Edit</button>
                  <button class="danger" style="margin-left:6px" (click)="remove(s.studentID)">Delete</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </main>
  `
})
export class AppComponent implements OnInit {
  students: Student[] = [];
  form = { studentName: '', department: 'CSE', email: '', marks: 80 };
  editId: number | null = null;

  constructor(private studentService: StudentService) {}

  ngOnInit() { this.refresh(); }
  refresh() { this.students = this.studentService.getStudents(); }

  save() {
    if (!this.form.studentName.trim()) return;
    if (this.editId !== null) {
      this.studentService.updateStudent(this.editId, this.form);
      this.editId = null;
    } else {
      this.studentService.addStudent(this.form);
    }
    this.form = { studentName: '', department: 'CSE', email: '', marks: 80 };
    this.refresh();
  }

  edit(s: Student) {
    this.editId = s.studentID;
    this.form = { studentName: s.studentName, department: s.department, email: s.email, marks: s.marks };
  }

  remove(id: number) {
    this.studentService.deleteStudent(id);
    this.refresh();
  }
}
