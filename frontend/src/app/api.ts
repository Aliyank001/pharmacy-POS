export interface Medicine { id: string; name: string; genericName: string; strength: string; dosageForm: string; manufacturer: string; active: boolean }
export interface Batch { id: string; medicineId: string; batchNumber: string; expiryDate: string; quantity: number; purchasePrice: number; salePrice: number }
export interface Movement { id: string; medicineId: string; batchId: string; type: string; quantity: number; balanceAfter: number; recordedAt: string; note: string }
export interface SaleLine { medicineId: string; medicineName: string; strength: string; batchId: string; batchNumber: string; quantity: number; unitPrice: number; lineTotal: number }
export interface Sale { id: string; invoiceNumber: string; createdAt: string; lines: SaleLine[]; total: number; cashReceived: number; change: number }
export interface Checkout { checkoutId: string; items: {medicineId: string; quantity: number}[]; cashReceived: number }
export interface Admin { id:string; name:string; email:string; maskedCnic:string; role:string }
export class ApiError extends Error { constructor(message: string, public status: number) { super(message); } }
export async function api<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  let response: Response;
  try {
    const headers:Record<string,string> = {'Content-Type':'application/json'};
    if (!['GET','HEAD','OPTIONS'].includes(method)) {
      const tokenResponse = await fetch('/api/auth/csrf', {credentials:'same-origin', cache:'no-store', signal:AbortSignal.timeout(15000)});
      if (!tokenResponse.ok) throw new ApiError('Unable to obtain a security token. Refresh and try again.', tokenResponse.status);
      const csrf = await tokenResponse.json();
      headers[csrf.headerName] = csrf.token;
    }
    response = await fetch('/api' + path, { method, credentials:'same-origin', headers, body: body === undefined ? undefined : JSON.stringify(body), signal: AbortSignal.timeout(15000) });
  }
  catch (error) { if(error instanceof ApiError)throw error; throw new ApiError('Connection lost. Check that the Java backend is running.', 0); }
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    if(response.status===401&&!path.startsWith('/auth/')) window.dispatchEvent(new Event('mediflow-session-expired'));
    throw new ApiError(data?.detail || (response.status === 403 ? 'Security token expired. Refresh and try again.' : 'Request failed. Please try again.'), response.status);
  }
  return data as T;
}
export async function workspace() {
  const allMedicines = async () => {
    const result: Medicine[] = [];
    for (let page = 0; ; page++) {
      const data = await api<{content: Medicine[]; totalPages: number}>(`/medicines?page=${page}&size=100`);
      result.push(...data.content);
      if (page + 1 >= data.totalPages) break;
    }
    return result;
  };
  const [medicines, batches, movements, sales] = await Promise.all([allMedicines(), api<Batch[]>('/stock/batches'), api<Movement[]>('/stock/movements'), api<Sale[]>('/sales')]);
  return {medicines, batches, movements, sales};
}
export const money = (value: number) => new Intl.NumberFormat('en-PK', {style: 'currency', currency: 'PKR', maximumFractionDigits: 2}).format(value);
export const today = () => new Intl.DateTimeFormat('en-CA', {timeZone: 'Asia/Karachi', year: 'numeric', month: '2-digit', day: '2-digit'}).format(new Date());
export const dateTime = (value: string) => new Date(value).toLocaleString('en-PK', {timeZone: 'Asia/Karachi', dateStyle: 'medium', timeStyle: 'short'});
export function available(medicine: Medicine, batches: Batch[]) { return medicine.active ? batches.filter(b => b.medicineId === medicine.id && b.expiryDate >= today()).reduce((sum, b) => sum + b.quantity, 0) : 0; }
export function estimate(id: string, quantity: number, batches: Batch[]) {
  let left = quantity, total = 0;
  for (const b of batches.filter(b => b.medicineId === id && b.expiryDate >= today()).sort((a,b) => a.expiryDate.localeCompare(b.expiryDate) || a.batchNumber.localeCompare(b.batchNumber) || a.id.localeCompare(b.id))) {
    const take = Math.min(left, b.quantity); total += take * Number(b.salePrice); left -= take;
    if (!left) break;
  }
  return Math.round(total * 100) / 100;
}
