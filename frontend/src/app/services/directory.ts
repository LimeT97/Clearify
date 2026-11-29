export interface Category { id: string; label: string; color: string; }
export const categories: Category[] = [
  { id:'offices',label:'Úrady',color:'var(--offices)' },{ id:'hospitals',label:'Nemocnice',color:'var(--hospitals)' },
  { id:'services',label:'Služby',color:'var(--services)' },{ id:'schools',label:'Školy',color:'var(--schools)' },
  { id:'companies',label:'Firmy',color:'var(--companies)' },{ id:'foreigners',label:'Cudzinci',color:'var(--foreigners)' }
];
export const places = [
  { id:'veterina-havlickova',name:'Veterina Havlíčkova',category:'Nemocnice',description:'Oddelenie domácich zvierat',hours:'Urgent otvorený v nočných hodinách s príplatkom 60 EUR',phone:'0900 000 000',address:'Havlíčkova 3, Košice',clinic:'Klinika domácich zvierat' },
  { id:'veterina-furca',name:'Veterina Furča',category:'Nemocnice',description:'Oddelenie domácich zvierat',hours:'Urgent otvorený v nočných hodinách s príplatkom 120 EUR',phone:'0900 000 001',address:'Furča, Košice',clinic:'Klinika domácich zvierat' }
];
