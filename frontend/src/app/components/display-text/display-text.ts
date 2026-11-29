import { Pipe, PipeTransform } from '@angular/core';
@Pipe({ name: 'displayText' })
export class DisplayText implements PipeTransform {
  transform(value: string | null | undefined): string {
    return (value || '')
      .replace(
        'Toto demo pokrýva situácie po strednej škole a po bakalárskom štúdiu. Upresni, ktorú riešiš.',
        'Opíš, čo potrebuješ vybaviť a aké sú tvoje ďalšie plány.',
      )
      .replace(/Pripravil som orientačný demo postup/g, 'Pripravil som postup')
      .replace(/\s*[–—-]\s*ukážka\b/gi, '')
      .replace(/\bDemo\s+/gi, '')
      .replace(/\bdemo\b/gi, '')
      .trim();
  }
}
