import { AfterViewInit, Component, OnInit, ViewChild } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatTableDataSource, MatTableModule } from '@angular/material/table';
import { MatPaginator, MatPaginatorModule } from '@angular/material/paginator';
import { MatSort, MatSortModule } from '@angular/material/sort';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { StudentDialogComponent, StudentRecord } from './student-dialog.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    MatToolbarModule, MatSidenavModule, MatTableModule, MatPaginatorModule,
    MatSortModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatDialogModule
  ],
  template: `
    <mat-toolbar color="primary" style="display:flex; justify-content:space-between;">
      <span>Student Management Dashboard — Angular Material</span>
      <button mat-raised-button (click)="openDialog()">+ Add Student</button>
    </mat-toolbar>

    <mat-sidenav-container style="min-height: calc(100vh - 64px);">
      <mat-sidenav mode="side" opened style="width:200px; padding:16px; background:#f1f5f9;">
        <p><strong>Navigation</strong></p>
        <p><button mat-button (click)="loadStudents()">Refresh Students</button></p>
        <p>Total Records: <strong>{{ dataSource.data.length }}</strong></p>
      </mat-sidenav>

      <mat-sidenav-content style="padding:24px;">
        <div class="card">
          <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:12px;">
            <mat-form-field appearance="outline" style="min-width:260px;">
              <mat-label>Search students</mat-label>
              <input matInput (keyup)="applyFilter($event)" placeholder="Name, dept, or email" />
            </mat-form-field>
            @if (apiNotice) { <span class="err">{{ apiNotice }}</span> }
          </div>

          <table mat-table [dataSource]="dataSource" matSort style="width:100%;">
            <ng-container matColumnDef="studentID">
              <th mat-header-cell *matHeaderCellDef mat-sort-header>ID</th>
              <td mat-cell *matCellDef="let s">{{ s.studentID }}</td>
            </ng-container>
            <ng-container matColumnDef="studentName">
              <th mat-header-cell *matHeaderCellDef mat-sort-header>Name</th>
              <td mat-cell *matCellDef="let s">{{ s.studentName }}</td>
            </ng-container>
            <ng-container matColumnDef="department">
              <th mat-header-cell *matHeaderCellDef mat-sort-header>Department</th>
              <td mat-cell *matCellDef="let s">{{ s.department }}</td>
            </ng-container>
            <ng-container matColumnDef="email">
              <th mat-header-cell *matHeaderCellDef mat-sort-header>Email</th>
              <td mat-cell *matCellDef="let s">{{ s.email }}</td>
            </ng-container>
            <ng-container matColumnDef="marks">
              <th mat-header-cell *matHeaderCellDef mat-sort-header>Marks</th>
              <td mat-cell *matCellDef="let s">{{ s.marks }}</td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef>Actions</th>
              <td mat-cell *matCellDef="let s">
                <button mat-button color="primary" (click)="openDialog(s)">Edit</button>
                <button mat-button color="warn" (click)="deleteStudent(s.studentID)">Delete</button>
              </td>
            </ng-container>

            <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
            <tr mat-row *matRowDef="let row; columns: displayedColumns;"></tr>
          </table>

          <mat-paginator [pageSizeOptions]="[5, 10, 20]" showFirstLastButtons></mat-paginator>
        </div>
      </mat-sidenav-content>
    </mat-sidenav-container>
  `
})
export class AppComponent implements OnInit, AfterViewInit {
  private readonly apiUrl = 'http://localhost:8080/students';
  displayedColumns = ['studentID', 'studentName', 'department', 'email', 'marks', 'actions'];
  dataSource = new MatTableDataSource<StudentRecord>([]);
  apiNotice = '';

  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort) sort!: MatSort;

  constructor(private http: HttpClient, private dialog: MatDialog) {}

  ngOnInit() { this.loadStudents(); }

  ngAfterViewInit() {
    this.dataSource.paginator = this.paginator;
    this.dataSource.sort = this.sort;
  }

  loadStudents() {
    this.apiNotice = '';
    this.http.get<StudentRecord[]>(this.apiUrl).subscribe({
      next: (data) => this.dataSource.data = data,
      error: () => {
        this.apiNotice = 'Backend offline — showing sample local records.';
        this.dataSource.data = [
          { studentID: 1, studentName: 'Aarav Sharma', department: 'CSE', email: 'aarav@wipro.edu', marks: 88.5 },
          { studentID: 2, studentName: 'Priya Nair', department: 'ECE', email: 'priya@wipro.edu', marks: 91.0 },
          { studentID: 3, studentName: 'Rohan Verma', department: 'IT', email: 'rohan@wipro.edu', marks: 76.5 },
        ];
      }
    });
  }

  applyFilter(event: Event) {
    const val = (event.target as HTMLInputElement).value;
    this.dataSource.filter = val.trim().toLowerCase();
  }

  openDialog(student?: StudentRecord) {
    const ref = this.dialog.open(StudentDialogComponent, {
      data: student ? { ...student } : { studentName: '', department: 'CSE', email: '', marks: 80 }
    });
    ref.afterClosed().subscribe((result: StudentRecord | undefined) => {
      if (!result) return;
      if (result.studentID) {
        this.http.put(`${this.apiUrl}/${result.studentID}`, result).subscribe({
          next: () => this.loadStudents(),
          error: () => this.dataSource.data = this.dataSource.data.map(s => s.studentID === result.studentID ? result : s)
        });
      } else {
        this.http.post(this.apiUrl, result).subscribe({
          next: () => this.loadStudents(),
          error: () => {
            const nextId = Math.max(0, ...this.dataSource.data.map(s => s.studentID || 0)) + 1;
            this.dataSource.data = [...this.dataSource.data, { ...result, studentID: nextId }];
          }
        });
      }
    });
  }

  deleteStudent(id?: number) {
    if (!id) return;
    this.http.delete(`${this.apiUrl}/${id}`).subscribe({
      next: () => this.loadStudents(),
      error: () => this.dataSource.data = this.dataSource.data.filter(s => s.studentID !== id)
    });
  }
}
