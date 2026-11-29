import {Component,input} from '@angular/core';
import {RouterLink} from '@angular/router';
@Component({selector:'app-brand',imports:[RouterLink],template:`
 <a class="brand" routerLink="/user/ask" aria-label="Kompas – úvod" [class.large]="large()">
 <img [src]="tone()==='light'?'/graphics/full_-_light.svg':'/graphics/full_-_dark.svg'" alt="Kompas" width="930" height="208" />
 </a>`,styles:[`
 :host{display:inline-flex;max-width:100%;flex-shrink:0}.brand{display:inline-flex;align-items:center;max-width:100%;text-decoration:none}
 img{display:block;width:184px;height:auto;max-width:100%}.large img{width:280px}
 @media(max-width:760px){img{width:142px}.large img{width:250px}}
 `]})
export class Brand{large=input(false);tone=input<'light'|'dark'>('dark');}
