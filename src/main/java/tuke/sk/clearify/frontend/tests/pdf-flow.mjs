import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import http from 'node:http';
import {fileURLToPath} from 'node:url';
import {chromium} from 'playwright';
import {PDFDocument} from 'pdf-lib';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../dist/clearify/browser');
const output=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../test-results/pdf-forms');fs.mkdirSync(output,{recursive:true});
const server=http.createServer((req,res)=>{
 const pathname=decodeURIComponent(new URL(req.url,'http://localhost').pathname);const file=path.resolve(root,'.'+pathname);
 if(file!==root&&!file.startsWith(root+path.sep)){res.writeHead(403);res.end();return;}
 const target=fs.existsSync(file)&&fs.statSync(file).isFile()?file:path.join(root,'index.html');
 res.setHeader('Content-Type',({'.js':'text/javascript','.css':'text/css','.html':'text/html','.json':'application/json','.pdf':'application/pdf','.ttf':'font/ttf'})[path.extname(target)]||'application/octet-stream');res.end(fs.readFileSync(target));
});
await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve));const base='http://127.0.0.1:'+server.address().port;let browser;
try{
 browser=await chromium.launch({headless:true,channel:process.env.CLEARIFY_BROWSER_CHANNEL||(process.platform==='win32'?'msedge':undefined)});
 const page=await browser.newPage({viewport:{width:1440,height:1000}});page.setDefaultTimeout(15000);
 const errors=[],requests=[];page.on('pageerror',e=>errors.push(e.message));
 await page.route('https://fonts.googleapis.com/**',r=>r.abort());
 await page.route('**/api/**',async r=>{requests.push(r.request().url());await r.fulfill({status:503,body:'No backend for local form export'});});
 await page.goto(base+'/login');await page.getByRole('button',{name:'Používateľ',exact:true}).click();
 await page.getByLabel('Tvoja situácia').fill('Skončil som strednú školu.');await page.getByRole('button',{name:'Opýtať sa',exact:true}).click();
 await page.getByRole('heading',{name:'Upresni svoju situáciu'}).waitFor();await page.getByLabel('Tvoja situácia').fill('Nepokračujem, hľadám si prácu.');await page.getByRole('button',{name:'Opýtať sa',exact:true}).click();
 await page.locator('.institution-card').first().click();await page.getByRole('link',{name:'055 244 2200',exact:true}).waitFor();
 assert.equal(await page.getByRole('link',{name:'Julia.PuzderToriska@upsvr.gov.sk',exact:true}).getAttribute('href'),'mailto:Julia.PuzderToriska@upsvr.gov.sk');
 async function download(name,expectedField,expectedValue,pages){
  await page.getByRole('button',{name:'Doplniť z profilu',exact:true}).click();
  await page.getByLabel('Priezvisko',{exact:true}).fill('Ďurišová');
  const promise=page.waitForEvent('download');await page.getByRole('button',{name:'Stiahnuť vyplnené PDF',exact:true}).click();const file=await promise;
  assert.equal(await file.failure(),null);const target=path.join(output,name+'.pdf');await file.saveAs(target);
  const pdf=await PDFDocument.load(fs.readFileSync(target));assert.equal(pdf.getPageCount(),pages);assert.equal(pdf.getForm().getTextField(expectedField).getText(),expectedValue);
  return pdf;
 }
 await download('employment','clearify.fullName','Samuel Ďurišová',3);
 const pop=page.waitForEvent('popup');await page.getByRole('button',{name:'Vytlačiť PDF',exact:true}).click();const preview=await pop;
 await preview.waitForFunction(()=>document.querySelector('iframe')?.src.startsWith('blob:'));
 assert.equal(await preview.title(),'Vyplnené tlačivo – tlač');await preview.close();
 await page.getByRole('link',{name:'Späť na výsledky',exact:true}).click();await page.locator('.institution-card').nth(1).click();
 await page.getByRole('link',{name:'055 244 4330',exact:true}).waitFor();
 const question='Skončil som bakalárske štúdium. Čo všetko musím na leto vybaviť?';
 await page.goto(base+'/user/faq');await page.getByRole('button',{name:question,exact:true}).click();await page.getByRole('button',{name:'Zobraziť moje kroky',exact:true}).click();
 await page.locator('.institution-card').first().click();await page.getByRole('button',{name:'Doplniť z profilu',exact:true}).click();
 await page.getByLabel('Študijný program',{exact:true}).fill('Informatika');
 await download('university','clearify.programme','Informatika',5);
 await page.getByText('TUKE vyžaduje dokončenie prihlášky elektronicky',{exact:false}).waitFor();
 await page.getByRole('link',{name:'Späť na výsledky',exact:true}).click();await page.locator('.institution-card').nth(1).click();
 await download('insurance','Meno','Samuel Ďurišová',2);
 await page.getByLabel('Adresa pobytu',{exact:true}).fill('neúplná adresa');await page.getByRole('button',{name:'Stiahnuť vyplnené PDF',exact:true}).click();
 await page.getByRole('alert').filter({hasText:'Pre PDF zadaj adresu'}).waitFor();
 assert.deepEqual(errors,[]);assert.deepEqual(requests,[]);
 console.log('PASS: verified contacts; three real PDF downloads with diacritics/canonical values and all source pages; PDF print preview; invalid-address error; zero backend calls.');
}finally{if(browser)await browser.close();await new Promise(resolve=>server.close(resolve));}
