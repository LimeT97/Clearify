import { Component, ElementRef, HostListener, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { categories } from '../../services/directory';

let nextDropdownId = 0;

@Component({
  selector: 'app-info-dropdown',
  imports: [RouterLink],
  templateUrl: './info-dropdown.html',
  styleUrl: './info-dropdown.css',
  host: {
    '[class.compact]': 'compact()',
    '(mouseenter)': 'open.set(true)',
    '(mouseleave)': 'open.set(false)',
    '(focusin)': 'open.set(true)',
    '(focusout)': 'onFocusOut($event)',
    '(keydown.escape)': 'open.set(false)',
  },
})
export class InfoDropdown {
  compact = input(false);
  open = signal(false);
  categories = categories;
  menuId = 'info-categories-' + nextDropdownId++;
  private element = inject(ElementRef<HTMLElement>);

  onFocusOut(event: FocusEvent) {
    if (!this.element.nativeElement.contains(event.relatedTarget as Node | null)) this.open.set(false);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent) {
    if (!this.element.nativeElement.contains(event.target as Node)) this.open.set(false);
  }
}
