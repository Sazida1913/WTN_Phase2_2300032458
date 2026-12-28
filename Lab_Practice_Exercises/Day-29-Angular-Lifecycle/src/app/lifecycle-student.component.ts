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

  private log(msg: string) {
    console.log(`[Lifecycle] ${msg}`);
    this.hookLogged.emit(msg);
  }

  ngOnChanges(changes: SimpleChanges): void {
    const ch = changes['studentName'];
    this.log(`ngOnChanges(): ${ch?.previousValue ?? 'init'} -> ${ch?.currentValue}`);
  }
  ngOnInit(): void {
    this.loadedRecords = ['Aarav Sharma', 'Priya Nair', 'Rohan Verma'];
    this.timerId = setInterval(() => {}, 60000);
    this.log('ngOnInit(): Loaded student records & started cleanup timer');
  }
  ngDoCheck(): void { this.log('ngDoCheck()'); }
  ngAfterContentInit(): void { this.log('ngAfterContentInit()'); }
  ngAfterContentChecked(): void { this.log('ngAfterContentChecked()'); }
  ngAfterViewInit(): void { this.log('ngAfterViewInit()'); }
  ngAfterViewChecked(): void { this.log('ngAfterViewChecked()'); }
  ngOnDestroy(): void {
    if (this.timerId) clearInterval(this.timerId);
    console.log('[Lifecycle] ngOnDestroy(): Cleared timer & cleaned up resources');
    this.hookLogged.emit('ngOnDestroy(): Cleanup complete');
  }
}
