import { Directive, input } from '@angular/core';

const CATEGORY_COLORS: Record<string, string> = {
  úrady: 'var(--offices)',
  offices: 'var(--offices)',
  nemocnice: 'var(--hospitals)',
  hospitals: 'var(--hospitals)',
  poisťovne: 'var(--hospitals)',
  insurance: 'var(--hospitals)',
  služby: 'var(--services)',
  services: 'var(--services)',
  školy: 'var(--schools)',
  schools: 'var(--schools)',
  firmy: 'var(--companies)',
  companies: 'var(--companies)',
  cudzinci: 'var(--foreigners)',
  foreigners: 'var(--foreigners)',
};

@Directive({
  selector: '[appInstitutionTheme]',
  host: { '[style.--institution-color]': 'color', '[style.--institution-ink]': 'ink' },
})
export class InstitutionTheme {
  appInstitutionTheme = input('');
  get ink(): string {
    return ['firmy', 'companies'].includes(this.appInstitutionTheme().trim().toLowerCase())
      ? '#fff'
      : 'var(--ink)';
  }
  get color(): string {
    return CATEGORY_COLORS[this.appInstitutionTheme().trim().toLowerCase()] ?? 'var(--primary)';
  }
}
