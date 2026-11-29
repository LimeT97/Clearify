import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import {createRequire} from 'node:module';
import {fileURLToPath} from 'node:url';
import ts from 'typescript';
import {PDFDocument,PDFTextField,PDFName} from 'pdf-lib';
const require=createRequire(import.meta.url);
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const code=ts.transpileModule(fs.readFileSync(path.join(root,'src/app/services/application-pdf.ts'),'utf8'),{compilerOptions:{target:ts.ScriptTarget.ES2022,module:ts.ModuleKind.CommonJS,esModuleInterop:true}}).outputText;
const module={exports:{}};vm.runInNewContext(code,{exports:module.exports,module,require,Uint8Array,Date,Error,Promise},{filename:'application-pdf.ts'});
const {fillApplicationPdf,splitAddress}=module.exports;
const font=fs.readFileSync(path.join(root,'public/forms/Barlow-Regular.ttf'));
const data={firstName:'Žofia',lastName:'Ďurišová',birthDate:'2004-05-14',address:'Letná 12, Košice',postalCode:'040 01',email:'zofia@example.test',phone:'+421 900 000 000',school:'Technická univerzita v Košiciach',faculty:'Fakulta elektrotechniky a informatiky',programme:'Informatika',note:'Poznámka iba pre konverzáciu.'};
const templates={employment:'employment-2026.pdf',insurance:'vszp-2026.pdf',university:'university-II-2024.pdf'};
async function make(kind,patch={}){
 const source=fs.readFileSync(path.join(root,'public/forms',templates[kind]));const before=Buffer.from(source);
 const bytes=await fillApplicationPdf(source,font,{kind,data:{...data,...patch},institutionName:'Technická univerzita v Košiciach'});
 assert.deepEqual(source,before);return {bytes,pdf:await PDFDocument.load(bytes)};
}
test('real employment PDF keeps all three pages and canonical Unicode field values',async()=>{
 const {pdf}=await make('employment');assert.equal(pdf.getPageCount(),3);
 const form=pdf.getForm();assert.equal(form.getTextField('clearify.fullName').getText(),'Žofia Ďurišová');
 assert.equal(form.getTextField('clearify.birthDate').getText(),'14.05.2004');
 assert.equal(form.getTextField('clearify.street').getText(),'Letná 12');
 assert.equal(form.getTextField('clearify.city').getText(),'Košice');assert.equal(form.getTextField('clearify.postalCode').getText(),'04001');
 assert.equal(form.getTextField('clearify.school').getText(),data.school);
 assert.ok(!form.getFields().some(f=>/signature|rodne|health|declaration/i.test(f.getName())));
});
test('real second-degree form keeps five pages and separates completed and destination schools',async()=>{
 const {pdf}=await make('university',{school:'Univerzita Pavla Jozefa Šafárika v Košiciach'});
 assert.equal(pdf.getPageCount(),5);const form=pdf.getForm();
 assert.equal(form.getTextField('clearify.firstName').getText(),'Žofia');assert.equal(form.getTextField('clearify.lastName').getText(),'Ďurišová');
 assert.equal(form.getTextField('clearify.targetUniversity').getText(),'Technická univerzita v Košiciach');
 assert.equal(form.getTextField('clearify.completedUniversity').getText(),'Univerzita Pavla Jozefa Šafárika v Košiciach');
 assert.equal(form.getTextField('clearify.programme').getText(),'Informatika');
 assert.equal(Array.from({length:8},(_,i)=>form.getTextField('clearify.birthDigit'+i).getText()).join(''),'14052004');
});
test('real VšZP AcroForm retains its original fields and fills the correct person/date/contact',async()=>{
 const source=await PDFDocument.load(fs.readFileSync(path.join(root,'public/forms/vszp-2026.pdf')));
 const {pdf}=await make('insurance');assert.equal(pdf.getPageCount(),2);const form=pdf.getForm();
 assert.equal(form.getFields().length,source.getForm().getFields().length);
 assert.equal(form.getTextField('Meno').getText(),'Žofia Ďurišová');assert.equal(form.getTextField('Email').getText(),'zofia@example.test');
 assert.equal(form.getTextField('Ulica').getText(),'Letná');assert.equal(form.getTextField('Cislo').getText(),'12');
 assert.equal(Array.from({length:8},(_,i)=>form.getTextField('Nar.'+i).getText()).join(''),'14052004');
 assert.equal(form.getTextField('RC.0').getText(),undefined);
});
test('filled fields have printable appearance streams and remain editable without guessing missing values',async()=>{
 for(const kind of Object.keys(templates)){
  const {pdf}=await make(kind,{phone:'',birthDate:'',faculty:'',postalCode:''});
  for(const field of pdf.getForm().getFields())if(field instanceof PDFTextField&&field.getText()){
   assert.equal(field.isReadOnly(),false);
   for(const widget of field.acroField.getWidgets())assert.ok(widget.dict.get(PDFName.of('AP')));
  }
  assert.equal(pdf.catalog.get(PDFName.of('OpenAction')),undefined);
 }
});
test('invalid or overlong values fail visibly rather than truncating legal-form content',async()=>{
 await assert.rejects(()=>make('employment',{birthDate:'2004-02-31'}),/dátum/);
 await assert.rejects(()=>make('university',{firstName:'A'.repeat(300)}),/príliš dlhý/);
 await assert.rejects(()=>make('insurance',{postalCode:'123'}),/PSČ/);
 assert.throws(()=>splitAddress('neúplná adresa'),/formáte/);
});
