import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Brand } from '../brand/brand';
@Component({ selector: 'app-footer', imports: [RouterLink,Brand], templateUrl: './footer.html', styleUrl: './footer.css' })
export class Footer {}
