import { Component, input } from '@angular/core';
@Component({
  selector: 'app-notice', standalone: true,
  template: `@if (text()) { <div [class]="'notice ' + kind()" [attr.role]="kind() === 'error' ? 'alert' : 'status'"><span aria-hidden="true">{{ kind() === 'error' ? '!' : '✓' }}</span><p>{{ text() }}</p></div> }`
})
export class NoticeComponent { readonly text = input(''); readonly kind = input<'error' | 'success' | 'info'>('info'); }
