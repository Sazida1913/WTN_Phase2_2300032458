import { Component } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule],
  template: `
    <header><h1 style="margin:0">Day-32: Angular Forms (Template-Driven & Reactive)</h1></header>
    <main class="container">
      <div class="card">
        <h2>1. Template-Driven Student Registration Form</h2>
        <form #tplForm="ngForm" (ngSubmit)="submitTemplate(tplForm.valid)" style="display:grid; gap:10px; max-width:460px;">
          <div>
            <input name="studentName" [(ngModel)]="tpl.studentName" required minlength="3" #tName="ngModel" placeholder="Student Name (min 3 chars)" style="width:100%" />
            @if (tName.invalid && tName.touched) { <div class="err">Name is required (minimum 3 characters).</div> }
          </div>
          <div>
            <input name="email" [(ngModel)]="tpl.email" required email #tEmail="ngModel" placeholder="Email" style="width:100%" />
            @if (tEmail.invalid && tEmail.touched) { <div class="err">Enter a valid email address.</div> }
          </div>
          <div>
            <input name="marks" [(ngModel)]="tpl.marks" required type="number" min="0" max="100" #tMarks="ngModel" placeholder="Marks (0-100)" style="width:100%" />
            @if (tMarks.invalid && tMarks.touched) { <div class="err">Marks must be between 0 and 100.</div> }
          </div>
          <button type="submit" [disabled]="tplForm.invalid">Submit Template Form</button>
        </form>
      </div>

      <div class="card">
        <h2>2. Reactive Student Registration Form</h2>
        <form [formGroup]="reactiveForm" (ngSubmit)="submitReactive()" style="display:grid; gap:10px; max-width:460px;">
          <div>
            <input formControlName="studentName" placeholder="Student Name (min 3 chars)" style="width:100%" />
            @if (f['studentName'].touched && f['studentName'].errors) {
              <div class="err">Required, minimum 3 characters.</div>
            }
          </div>
          <div>
            <input formControlName="rollNumber" placeholder="Roll Number (Pattern: CS-101)" style="width:100%" />
            @if (f['rollNumber'].touched && f['rollNumber'].errors) {
              <div class="err">Required format: e.g. CS-101 or WTN-1001.</div>
            }
          </div>
          <div>
            <input formControlName="email" placeholder="Email" style="width:100%" />
            @if (f['email'].touched && f['email'].errors) {
              <div class="err">Enter a valid email address.</div>
            }
          </div>
          <div>
            <input formControlName="department" placeholder="Department" style="width:100%" />
          </div>
          <div>
            <input formControlName="marks" type="number" placeholder="Marks (0 - 100)" style="width:100%" />
            @if (f['marks'].touched && f['marks'].errors) {
              <div class="err">Marks must be between 0 and 100.</div>
            }
          </div>
          <button type="submit" [disabled]="reactiveForm.invalid">Submit Reactive Form to Spring Boot API</button>
        </form>
      </div>

      @if (statusMessage) {
        <div class="card"><strong>Status:</strong> {{ statusMessage }}</div>
      }
    </main>
  `
})
export class AppComponent {
  private readonly apiUrl = 'http://localhost:8080/students';
  tpl = { studentName: '', department: 'CSE', email: '', marks: 80 };
  reactiveForm: FormGroup;
  statusMessage = '';

  constructor(private fb: FormBuilder, private http: HttpClient) {
    this.reactiveForm = this.fb.group({
      studentName: ['', [Validators.required, Validators.minLength(3)]],
      rollNumber: ['', [Validators.required, Validators.pattern(/^[A-Z]{2,4}-\d{3,4}$/)]],
      email: ['', [Validators.required, Validators.email]],
      department: ['CSE', Validators.required],
      marks: [80, [Validators.required, Validators.min(0), Validators.max(100)]],
    });
  }

  get f() { return this.reactiveForm.controls; }

  submitTemplate(valid: boolean | null) {
    if (!valid) return;
    this.postToBackend(this.tpl, 'Template-Driven Form');
  }

  submitReactive() {
    if (this.reactiveForm.invalid) return;
    this.postToBackend(this.reactiveForm.value, 'Reactive Form');
  }

  private postToBackend(payload: any, label: string) {
    this.http.post(this.apiUrl, payload).subscribe({
      next: () => this.statusMessage = `${label} submitted successfully to ${this.apiUrl}`,
      error: (err) => this.statusMessage = `${label} validated locally. API response: ${err.message}`
    });
  }
}
