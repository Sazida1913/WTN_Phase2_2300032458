import { Component } from '@angular/core';
import { StudentComponent } from './student.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [StudentComponent],
  template: `<header><h1 style="margin:0">Day-26: Angular Components & Data Binding</h1></header><main class="container"><app-student></app-student></main>`
})
export class AppComponent {}
