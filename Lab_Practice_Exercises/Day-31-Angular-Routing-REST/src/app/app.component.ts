import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterOutlet],
  template: `
    <header>
      <nav>
        <a routerLink="/home">Home</a>
        <a routerLink="/students">Students</a>
        <a routerLink="/add-student">Add Student</a>
      </nav>
    </header>
    <main class="container"><router-outlet></router-outlet></main>
  `
})
export class AppComponent {}
