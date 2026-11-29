import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import http from 'node:http';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../dist/clearify/browser');
const output=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../test-results');fs.mkdirSync(output,{recursive:true});
const server=http.createServer((request,response)=>{
 const pathname=decodeURIComponent(new URL(request.url,'http://localhost').pathname);
 const file=path.resolve(root,'.'+pathname);
 if(file!==root&&!file.startsWith(root+path.sep)){response.writeHead(403);response.end();return;}
 const target=fs.existsSync(file)&&fs.statSync(file).isFile()?file:path.join(root,'index.html');
 const mime={'.js':'text/javascript','.css':'text/css','.html':'text/html','.json':'application/json'};
 response.setHeader('Content-Type',mime[path.extname(target)]||'application/octet-stream');response.end(fs.readFileSync(target));
});
await new Promise((resolve)=>server.listen(0,'127.0.0.1',resolve));
const base='http://127.0.0.1:'+server.address().port;
let browser;
try{
 const channel=process.env.CLEARIFY_BROWSER_CHANNEL || (process.platform==='win32'?'msedge':undefined);
 browser=await chromium.launch({headless:true,channel});
 const context=await browser.newContext({viewport:{width:1440,height:1000}});
 const page=await context.newPage();const errors=[];page.on('pageerror',(error)=>errors.push(error.message));
 // No credentials or real provider requests are used in this browser test.
 const requests=[];
 await page.route('https://fonts.googleapis.com/**',(route)=>route.abort());
 await page.route('**/api/chat/stream',async(route)=>{
  const payload=route.request().postDataJSON();requests.push(payload);
  const text=requests.length===1?'Testovacie odporúčanie.':'Doplnená odpoveď k vybranému postupu.';
  const broken=payload.messages.at(-1).content==='Vyvolaj testovací výpadok';
  const body='event: delta\ndata: '+JSON.stringify({text:broken?'Rozpracovaný výstup':text})+'\n\n'+(broken
   ?'event: error\ndata: {"message":"Testovací výpadok"}\n\n':'event: done\ndata: {"firstTokenMs":12,"totalMs":30}\n\n');
  await route.fulfill({status:200,contentType:'text/event-stream',body});
 });
 await page.goto(base+'/login');await page.getByRole('button',{name:'Pokračovať ako hosť',exact:true}).click();
 await page.getByLabel('Tvoja situácia').fill('Testujem situáciu po škole.');await page.getByRole('button',{name:'Opýtať sa',exact:true}).click();
 await page.getByRole('heading',{name:'Aktuálna odpoveď',exact:true}).waitFor();
 await page.getByRole('button',{name:'Zavrieť chat',exact:true}).click();
 const resultUrl=page.url();assert.ok(resultUrl.includes('/user/results?chat='));
 await page.reload();await page.getByRole('heading',{name:'Aktuálna odpoveď',exact:true}).waitFor();
 await page.getByRole('link',{name:'Prezrieť inštitúcie',exact:true}).click();
 await page.locator('.institution-card').first().click();
 await page.getByRole('heading',{name:'Informácie o pobočke',exact:true}).waitFor();
 await page.getByRole('button',{name:'Riešiť tento postup',exact:true}).first().click();
 assert.ok(page.url().includes('procedure=after-secondary'));
 await page.getByLabel('Napíš správu',{exact:true}).fill('Čo si mám pripraviť?');await page.getByRole('button',{name:'Odoslať správu',exact:true}).click();
 await page.getByText('Doplnená odpoveď k vybranému postupu.',{exact:true}).waitFor();
 assert.equal(JSON.parse(requests.at(-1).context).procedure.id,'after-secondary');
 assert.ok(JSON.parse(requests.at(-1).context).circumstances.includes('Testujem situáciu po škole.'));
 await page.getByRole('button',{name:'Zavrieť chat',exact:true}).click();
 await page.screenshot({path:path.join(output,'institution-desktop.png'),fullPage:true});
 await page.getByRole('link',{name:'Späť na výsledky',exact:true}).click();
 await page.getByRole('button',{name:'Pokračovať v chate',exact:true}).click();
 await page.getByLabel('Napíš správu',{exact:true}).fill('Vyvolaj testovací výpadok');await page.getByRole('button',{name:'Odoslať správu',exact:true}).click();
 await page.getByRole('heading',{name:'Nedokončená odpoveď',exact:true}).waitFor();
 await page.getByRole('button',{name:'Zavrieť chat',exact:true}).click();
 await page.getByRole('heading',{name:'Aktuálna odpoveď',exact:true}).waitFor();
 assert.equal(await page.locator('.paper').filter({has:page.getByRole('heading',{name:'Aktuálna odpoveď',exact:true})}).getByText('Rozpracovaný výstup',{exact:true}).count(),0);
 await page.screenshot({path:path.join(output,'results-desktop.png'),fullPage:true});
 await page.setViewportSize({width:390,height:844});
 await page.screenshot({path:path.join(output,'results-mobile.png'),fullPage:true});
 assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),true);
 await page.goto(base+'/user/info');await page.locator('.institution-card').first().click();
 await page.getByRole('heading',{name:'Informácie o pobočke',exact:true}).waitFor();
 assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),true);
 await page.screenshot({path:path.join(output,'institution-mobile.png'),fullPage:true});
 assert.deepEqual(errors,[]);
 console.log('PASS: guest → ask → results → refresh → institution → selected procedure → follow-up; incomplete result isolation; desktop/mobile overflow checks.');
}finally{if(browser)await browser.close();await new Promise((resolve)=>server.close(resolve));}
