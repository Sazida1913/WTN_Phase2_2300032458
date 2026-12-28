import { Component, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { Routes } from '@angular/router';

const API = 'http://localhost:8080/students';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink],
  template: `<div class="card"><h2>Home</h2><p>Connected to Spring Boot API at <code>{{ api }}</code>.</p><a routerLink="/students"><button>View Students</button></a></div>`
})
export class HomePageComponent { api = API; }

@Component({
  selector: 'app-students',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="card">
      <h2>Students List</h2>
      @if (loading) { <p>Loading students...</p> }
      @if (error) { <p class="err">{{ error }}</p> }
      <table>
        <thead><tr><th>ID</th><th>Name</th><th>Department</th><th>Marks</th><th>Action</th></tr></thead>
        <tbody>
          @for (s of students; track s.studentID) {
            <tr>
              <td>{{ s.studentID }}</td><td>{{ s.studentName }}</td><td>{{ s.department }}</td><td>{{ s.marks }}</td>
              <td><a [routerLink]="['/students', s.studentID]"><button class="secondary">Details</button></a></td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `
})
export class StudentsPageComponent implements OnInit {
  students: any[] = [];
  loading = false;
  error = '';
  constructor(private http: HttpClient) {}
  ngOnInit() {
    this.loading = true;
    this.http.get<any[]>(API).subscribe({
      next: (data) => { this.students = data; this.loading = false; },
      error: (err) => { this.error = `API Error: ${err.message}`; this.loading = false; }
    });
  }
}

@Component({
  selector: 'app-student-detail',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="card">
      <h2>Student Detail (Dynamic Route)</h2>
      @if (student) {
        <p><strong>ID:</strong> {{ student.studentID }}</p>
        <p><strong>Name:</strong> {{ student.studentName }}</p>
        <p><strong>Department:</strong> {{ student.department }}</p>
        <p><strong>Email:</strong> {{ student.email }}</p>
        <p><strong>Marks:</strong> {{ student.marks }}</p>
      } @else if (error) { <p class="err">{{ error }}</p> }
      @else { <p>Loading...</p> }
      <a routerLink="/students"><button class="secondary">Back</button></a>
    </div>
  `
})
export class StudentDetailPageComponent implements OnInit {
  student: any;
  error = '';
  constructor(private route: ActivatedRoute, private http: HttpClient) {}
  ngOnInit() {
    const id = this.route.snapshot.paramMap.get('id');
    this.http.get<any>(`${API}/${id}`).subscribe({
      next: (data) => this.student = data,
      error: (err) => this.error = `Failed to load student #${id}: ${err.message}`
    });
  }
}

@Component({
  selector: 'app-add-student',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="card">
      <h2>Add Student</h2>
      <form (ngSubmit)="submit()" style="display:grid; gap:10px; max-width:420px;">
        <input [(ngModel)]="form.studentName" name="studentName" required placeholder="Student Name" />
        <input [(ngModel)]="form.department" name="department" required placeholder="Department" />
        <input [(ngModel)]="form.email" name="email" type="email" required placeholder="Email" />
        <input [(ngModel)]="form.marks" name="marks" type="number" required placeholder="Marks" />
        <button type="submit">Save Student</button>
      </form>
      @if (error) { <p class="err">{{ error }}</p> }
    </div>
  `
})
export class AddStudentPageComponent {
  form = { studentName: '', department: 'CSE', email: '', marks: 85 };
  error = '';
  constructor(private http: HttpClient, private router: Router) {}
  submit() {
    this.http.post(API, this.form).subscribe({
      next: () => this.router.navigate(['/students']),
      error: (err) => this.error = err.message
    });
  }
}

export const routes: Routes = [
  { path: '', redirectTo: 'home', pathMatch: 'full' },
  { path: 'home', component: HomePageComponent },
  { path: 'students', component: StudentsPageComponent },
  { path: 'students/:id', component: StudentDetailPageComponent },
  { path: 'add-student', component: AddStudentPageComponent },
];
