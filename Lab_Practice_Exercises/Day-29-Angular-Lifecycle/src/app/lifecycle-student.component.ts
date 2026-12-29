import {
  AfterContentChecked, AfterContentInit, AfterViewChecked, AfterViewInit,
  Component, DoCheck, EventEmitter, Input, OnChanges, OnDestroy, OnInit, Output, SimpleChanges
} from '@angular/core';

@Component({
  selector: 'app-lifecycle-student',
  standalone: true,
  template: `
    <div class="card">
      <h3>Tracked Student: {{ studentName }}</h3>
      <p>Records loaded in <code>ngOnInit()</code>: {{ loadedRecords.join(', ') }}</p>
    </div>
  `
})
export class LifecycleStudentComponent implements
  OnChanges, OnInit, DoCheck, AfterContentInit, AfterContentChecked, AfterViewInit, AfterViewChecked, OnDestroy {

  @Input() studentName = 'Aarav Sharma';
  @Output() hookLogged = new EventEmitter<string>();
  loadedRecords: string[] = [];
  private timerId?: ReturnType<typeof setInterval>;
  private uiLoggedThisCycle = new Set<string>();

  private log(hook: string, msg: string, defer = false) {
    console.log(`[Lifecycle] ${msg}`);
    if (this.uiLoggedThisCycle.has(hook)) return;
    this.uiLoggedThisCycle.add(hook);
    if (defer) {
      Promise.resolve().then(() => this.hookLogged.emit(msg));
    } else {
      this.hookLogged.emit(msg);
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    this.uiLoggedThisCycle.clear();
    const ch = changes['studentName'];
    this.log('ngOnChanges', `ngOnChanges(): ${ch?.previousValue ?? 'init'} -> ${ch?.currentValue}`, true);
  }
  ngOnInit(): void {
    this.loadedRecords = ['Aarav Sharma', 'Priya Nair', 'Rohan Verma'];
    this.timerId = setInterval(() => {}, 60000);
    this.log('ngOnInit', 'ngOnInit(): Loaded student records & started cleanup timer', true);
  }
  ngDoCheck(): void { this.log('ngDoCheck', 'ngDoCheck()', true); }
  ngAfterContentInit(): void { this.log('ngAfterContentInit', 'ngAfterContentInit()', true); }
  ngAfterContentChecked(): void { this.log('ngAfterContentChecked', 'ngAfterContentChecked()', true); }
  ngAfterViewInit(): void { this.log('ngAfterViewInit', 'ngAfterViewInit()', true); }
  ngAfterViewChecked(): void { this.log('ngAfterViewChecked', 'ngAfterViewChecked()', true); }
  ngOnDestroy(): void {
    if (this.timerId) clearInterval(this.timerId);
    console.log('[Lifecycle] ngOnDestroy(): Cleared timer & cleaned up resources');
    this.hookLogged.emit('ngOnDestroy(): Cleanup complete');
  }
}
