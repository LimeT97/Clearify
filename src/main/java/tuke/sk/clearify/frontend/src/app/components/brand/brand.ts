import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
@Component({
  selector: 'app-brand',
  imports: [RouterLink],
  template:
    '<a class="brand" routerLink="/user/ask" aria-label="Clearify – úvod" [class.large]="large()"><span class="brand-mark" aria-hidden="true"><i></i><i></i><i></i><i></i><i></i></span><span>Clearify</span></a>',
  styles: [
    `
      :host {
        display: inline-flex;
      }
      .brand {
        display: inline-flex;
        align-items: center;
        gap: 5px;
        color: var(--ink);
        text-decoration: none;
        font-size: 30px;
        font-weight: 800;
        letter-spacing: -0.8px;
        line-height: 1;
      }
      .brand-mark {
        display: flex;
        width: 30px;
        height: 31px;
        overflow: hidden;
        border-radius: 4px;
      }
      i {
        flex: 1;
        background: var(--offices);
      }
      i:nth-child(2) {
        background: var(--hospitals);
      }
      i:nth-child(3) {
        background: var(--services);
      }
      i:nth-child(4) {
        background: var(--schools);
      }
      i:nth-child(5) {
        background: var(--companies);
      }
      .large {
        font-size: 50px;
        gap: 8px;
      }
      .large .brand-mark {
        width: 55px;
        height: 55px;
      }
      @media (max-width: 640px) {
        .brand {
          font-size: 27px;
        }
        .brand-mark {
          width: 26px;
          height: 28px;
        }
        .large {
          font-size: 42px;
        }
        .large .brand-mark {
          width: 47px;
          height: 49px;
        }
      }
    `,
  ],
})
export class Brand {
  large = input(false);
}
