export interface Category { id: string; label: string; color: string; }
export const categories: Category[] = [
  { id:'offices',label:'Úrady',color:'var(--offices)' },{ id:'hospitals',label:'Nemocnice',color:'var(--hospitals)' },
  { id:'services',label:'Služby',color:'var(--services)' },{ id:'schools',label:'Školy',color:'var(--schools)' },
  { id:'companies',label:'Firmy',color:'var(--companies)' },{ id:'foreigners',label:'Cudzinci',color:'var(--foreigners)' }
];
