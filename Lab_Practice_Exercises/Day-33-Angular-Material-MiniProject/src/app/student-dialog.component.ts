import { Component, Inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';

export interface StudentRecord {
  studentID?: number;
  studentName: string;
  department: string;
  email: string;
  marks: number;
}

@Component({
  selector: 'app-student-dialog',
  standalone: true,
  imports: [FormsModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>{{ data.studentID ? 'Edit Student' : 'Add Student' }}</h2>
    <mat-dialog-content style="display:grid; gap:10px; min-width:320px; padding-top:8px;">
      <mat-form-field appearance="outline">
        <mat-label>Student Name</mat-label>
        <input matInput [(ngModel)]="model.studentName" required />
      </mat-form-field>
      <mat-form-field appearance="outline">
        <mat-label>Department</mat-label>
        <input matInput [(ngModel)]="model.department" required />
      </mat-form-field>
      <mat-form-field appearance="outline">
        <mat-label>Email</mat-label>
        <input matInput type="email" [(ngModel)]="model.email" required />
      </mat-form-field>
      <mat-form-field appearance="outline">
        <mat-label>Marks</mat-label>
        <input matInput type="number" [(ngModel)]="model.marks" min="0" max="100" required />
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button (click)="dialogRef.close()">Cancel</button>
      <button mat-flat-button color="primary" (click)="dialogRef.close(model)">Save</button>
    </mat-dialog-actions>
  `
})
export class StudentDialogComponent {
  model: StudentRecord;
  constructor(
    public dialogRef: MatDialogRef<StudentDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: StudentRecord
  ) {
    this.model = { ...data };
  }
}
