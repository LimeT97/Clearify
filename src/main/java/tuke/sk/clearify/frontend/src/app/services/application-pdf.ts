import {PDFDocument, PDFDict, PDFName, PDFTextField, PDFFont, rgb} from 'pdf-lib';
import fontkit from '@pdf-lib/fontkit';
import type {PreparationData, PresentationEntry} from './presentation-scenarios';

export type ApplicationKind = 'employment' | 'university' | 'insurance';
export const applicationKind = (id:string):ApplicationKind => id==='university'?'university':id==='insurance'?'insurance':'employment';
export const APPLICATION_TEMPLATES:Record<ApplicationKind,string> = {
  employment:'/forms/employment-2026.pdf',university:'/forms/university-II-2024.pdf',insurance:'/forms/vszp-2026.pdf',
};
export interface ApplicationPdfInput {kind:ApplicationKind; data:PreparationData; institutionName:string;}
function dateParts(value:string){
  if(!value)return undefined;
  const match=/^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if(!match)throw new Error('Skontroluj dátum narodenia.');
  const [,year,month,day]=match;const parsed=new Date(`${value}T12:00:00Z`);
  if(Number.isNaN(parsed.getTime())||parsed.toISOString().slice(0,10)!==value)throw new Error('Skontroluj dátum narodenia.');
  return {day,month,year};
}
export function splitAddress(address:string){
  if(!address.trim())return {street:'',number:'',city:''};
  const parts=address.split(',').map(v=>v.trim());
  if(parts.length!==2)throw new Error('Pre PDF zadaj adresu vo formáte „Ulica číslo, Mesto“.');
  const match=/^(.*?)\s+(\d+[A-Za-z]?(?:\/\d+[A-Za-z]?)?)$/.exec(parts[0]);
  if(!match)throw new Error('V adrese pre PDF chýba ulica alebo číslo domu. Použi formát „Ulica číslo, Mesto“.');
  return {street:match[1],number:match[2],city:parts[1]};
}
function fit(field:PDFTextField,text:string,font:PDFFont,max=10){
  const width=Math.min(...field.acroField.getWidgets().map(w=>w.getRectangle().width));
  const unit=font.widthOfTextAtSize(text||' ',1);
  const size=Math.min(max,(width-4)/unit);
  if(size<6)throw new Error(`Údaj „${field.getName()}“ je príliš dlhý pre tlačivo. Skráť ho bez straty významu.`);
  const limit=field.getMaxLength();if(limit!==undefined&&text.length>limit)throw new Error(`Údaj „${field.getName()}“ je príliš dlhý pre tlačivo.`);
  if(!field.acroField.getDefaultAppearance())field.updateAppearances(font);
  field.setFontSize(size);field.setText(text);field.updateAppearances(font);
}
export async function fillApplicationPdf(template:Uint8Array,fontBytes:Uint8Array,input:ApplicationPdfInput):Promise<Uint8Array>{
  const pdf=await PDFDocument.load(template);pdf.registerFontkit(fontkit);
  const font=await pdf.embedFont(fontBytes,{subset:false});const form=pdf.getForm();
  const data=input.data;const date=dateParts(data.birthDate);const address=splitAddress(data.address);
  if(data.postalCode&&!/^\d{5}$/.test(data.postalCode.replace(/\s/g,'')))throw new Error('PSČ musí mať päť číslic.');
  const fullname=[data.firstName.trim(),data.lastName.trim()].filter(Boolean).join(' ');
  // Keep every source page and all unknown values blank; never manufacture signatures or declarations.
  pdf.catalog.delete(PDFName.of('OpenAction'));pdf.catalog.delete(PDFName.of('AA'));
  const names=pdf.catalog.lookupMaybe(PDFName.of('Names'),PDFDict);names?.delete(PDFName.of('JavaScript'));
  for(const page of pdf.getPages())page.node.delete(PDFName.of('AA'));
  for(const field of form.getFields()){
    field.acroField.dict.delete(PDFName.of('AA'));
    for(const widget of field.acroField.getWidgets()){widget.dict.delete(PDFName.of('AA'));widget.dict.delete(PDFName.of('A'));}
  }
  const add=(name:string,text:string,pageIndex:number,x:number,top:number,width:number,height=10,max=9)=>{
    if(!text)return;
    const page=pdf.getPage(pageIndex);const field=form.createTextField('clearify.'+name);
    field.setText(text);
    field.addToPage(page,{x,y:page.getHeight()-top-height,width,height,borderWidth:0,backgroundColor:rgb(1,1,1),textColor:rgb(0,0,0),font});
    fit(field,text,font,max);
  };
  if(input.kind==='employment'){
    if(pdf.getPageCount()!==3)throw new Error('Neočakávaná verzia žiadosti ÚPSVaR.');
    add('office','Košice',0,197,28,130);
    add('fullName',fullname,0,155,120,185);
    add('birthDate',date?`${date.day}.${date.month}.${date.year}`:'',0,136,137,120);
    // Keep the number with the street rather than guessing its register/orientation classification.
    add('street',`${address.street} ${address.number}`.trim(),0,83,244,155);
    add('postalCode',data.postalCode?.replace(/\s/g,'')||'',0,80,261,80);
    add('city',address.city,0,198,261,340);
    add('phone',data.phone,0,92,294,100);
    add('email',data.email,0,230,294,300);
    add('school',data.school,0,57,735,165,12,9);
  }else if(input.kind==='university'){
    if(pdf.getPageCount()!==5)throw new Error('Neočakávaná verzia prihlášky na II. stupeň.');
    add('firstName',data.firstName,0,76,148,100);
    add('lastName',data.lastName,0,231,148,154);
    if(date){
      // Separate digit cells preserve the ministry form's original day/month/year labels.
      const digits=[...date.day,...date.month,...date.year];const xs=[163.5,177.8,227.0,240.7,291.2,305.2,319.5,333.7];
      digits.forEach((digit,i)=>add(`birthDigit${i}`,digit,0,xs[i]+1,180.5,11,11,9));
    }
    add('phone',data.phone,0,85,233,215);
    add('email',data.email,0,379,233,165);
    add('street',`${address.street} ${address.number}`.trim(),0,114,291,430);
    add('city',address.city,0,119,308,168);
    add('postalCode',data.postalCode?.replace(/\s/g,'')||'',0,319,308,225);
    add('targetUniversity',input.institutionName,0,119,546,425);
    add('faculty',data.faculty||'',0,88,563,456);
    add('programme',data.programme,0,144,596,400);
    add('completedUniversity',data.school,1,119,62,425);
  }else{
    if(pdf.getPageCount()!==2)throw new Error('Neočakávaná verzia tlačiva VšZP.');
    for(const [name,text] of Object.entries({Meno:fullname,Ulica:address.street,Cislo:address.number,Obec:address.city,Telefon:data.phone,Email:data.email})){
      if(text)fit(form.getTextField(name),text,font);
    }
    if(date)[...date.day,...date.month,...date.year].forEach((digit,i)=>fit(form.getTextField(`Nar.${i}`),digit,font,9));
    if(data.postalCode){const code=data.postalCode.replace(/\s/g,'');if(!/^\d{5}$/.test(code))throw new Error('PSČ musí mať päť číslic.');[...code].forEach((digit,i)=>fit(form.getTextField(`PSC.${i}`),digit,font,9));}
  }
  for(const field of form.getFields())if(field instanceof PDFTextField&&field.needsAppearancesUpdate())field.updateAppearances(font);
  pdf.setTitle(input.kind==='university'?'Prihláška na II. stupeň – pripravené údaje':input.kind==='employment'?'Žiadosť o zaradenie do evidencie uchádzačov o zamestnanie':'Oznámenie poistenca / platiteľa poistného');
  pdf.setSubject('Doplnené dostupné údaje. Skontrolujte ostatné polia a podpíšte; dokument nebol odoslaný.');
  pdf.setProducer('Clearify – miestne doplnenie oficiálneho tlačiva');
  return pdf.save({updateFieldAppearances:false});
}
export async function applicationPdf(entry:PresentationEntry,data:PreparationData){
  const kind=applicationKind(entry.id);
  const [template,font]=await Promise.all([APPLICATION_TEMPLATES[kind],'/forms/Barlow-Regular.ttf'].map(async path=>{
    const response=await fetch(path);if(!response.ok)throw new Error('Tlačivo sa nepodarilo načítať. Skús to znova.');return new Uint8Array(await response.arrayBuffer());
  }));
  return fillApplicationPdf(template,font,{kind,data,institutionName:entry.name});
}
