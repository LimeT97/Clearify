import assert from 'node:assert/strict';import fs from 'node:fs';import path from 'node:path';import http from 'node:http';import {fileURLToPath} from 'node:url';import {chromium} from 'playwright';import {PDFDocument} from 'pdf-lib';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../dist/clearify/browser');
const server=http.createServer((req,res)=>{const file=path.resolve(root,'.'+decodeURIComponent(new URL(req.url,'http://localhost').pathname));if(file!==root&&!file.startsWith(root+path.sep)){res.writeHead(403);res.end();return;}const target=fs.existsSync(file)&&fs.statSync(file).isFile()?file:path.join(root,'index.html');res.setHeader('Content-Type',({'.js':'text/javascript','.css':'text/css','.html':'text/html','.pdf':'application/pdf','.ttf':'font/ttf'})[path.extname(target)]||'application/octet-stream');res.end(fs.readFileSync(target));});
await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve));const base='http://127.0.0.1:'+server.address().port;let browser;
try{
 browser=await chromium.launch({headless:true,channel:process.env.CLEARIFY_BROWSER_CHANNEL||(process.platform==='win32'?'msedge':undefined)});
 const page=await browser.newPage({viewport:{width:1440,height:1000}});const errors=[];page.on('pageerror',e=>errors.push(e.message));await page.route('https://fonts.googleapis.com/**',r=>r.abort());
 await page.goto(base+'/user/info?category=schools');await page.getByRole('link').filter({has:page.getByRole('heading',{name:'Technická univerzita v Košiciach',exact:true})}).click();
 await page.locator('.university-procedure-index').waitFor();
 assert.equal(await page.locator('.university-procedure-index article').count(),5);
 assert.equal(await page.locator('.procedure-steps').count(),0);assert.equal(await page.locator('app-preparation-form').count(),0);
 await page.getByRole('heading',{name:'Potvrdenie o návšteve školy',exact:true}).waitFor();
 await page.goto(base+'/user/faq');await page.getByRole('button',{name:'Skončil som bakalárske štúdium. Čo všetko musím na leto vybaviť?',exact:true}).click();
 await page.getByLabel('Tvoja fakulta',{exact:true}).fill('');assert.equal(await page.getByRole('button',{name:'Zobraziť moje kroky',exact:true}).isDisabled(),true);
 await page.getByLabel('Tvoja fakulta',{exact:true}).fill('FEI TUKE');await page.getByRole('button',{name:'Zobraziť moje kroky',exact:true}).click();
 await page.locator('.institution-card').first().waitFor();assert.match(await page.locator('.content-page').innerText(),/FEI TUKE/);await page.reload();await page.locator('.institution-card').first().waitFor();
 assert.match(await page.locator('.content-page').innerText(),/FEI TUKE/);await page.locator('.institution-card').first().click();
 await page.getByRole('button',{name:'Doplniť z profilu',exact:true}).click();assert.equal(await page.getByLabel('Fakulta',{exact:true}).inputValue(),'FEI TUKE');
 assert.equal(await page.getByText('Prílohy požadované zvolenou fakultou',{exact:true}).count(),0);await page.getByText('Stručný životopis',{exact:true}).waitFor();
 const pending=page.waitForEvent('download');await page.getByRole('button',{name:'Exportovať PDF',exact:true}).click();const download=await pending;assert.equal(await download.failure(),null);
 const pdf=await PDFDocument.load(fs.readFileSync(await download.path()));assert.equal(pdf.getForm().getTextField('clearify.faculty').getText(),'FEI TUKE');
 await page.setViewportSize({width:390,height:844});await page.goto(base+'/user/place/university');await page.locator('.university-procedure-index').waitFor();assert.equal(await page.locator('.university-procedure-index article').count(),5);assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
 assert.deepEqual(errors,[]);console.log('PASS: TUKE directory has five empty title-only procedures; faculty required with school, persisted through refresh and recommendation, autofilled/exported in actual PDF; no vague attachment placeholder; mobile fits.');
}finally{if(browser)await browser.close();await new Promise(resolve=>server.close(resolve));}
