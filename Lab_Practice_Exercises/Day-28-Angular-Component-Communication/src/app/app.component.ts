import { Component } from '@angular/core';
import { ParentComponent } from './parent.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [ParentComponent],
  template: `<header><h1 style="margin:0">Day-28: Nested Components & Communication</h1></header><main class="container"><app-parent></app-parent></main>`
})
export class AppComponent {}
