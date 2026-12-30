import { test, before, after, beforeEach } from 'node:test';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import {
  doc, getDoc, setDoc, updateDoc, writeBatch, collection, query, where, getDocs, addDoc, orderBy,
  serverTimestamp, deleteDoc, deleteField,
} from 'firebase/firestore';

let env;
const db = (id) => (id ? env.authenticatedContext(id) : env.unauthenticatedContext()).firestore();
const PHONE = '+251911000001';

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-terb',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 },
  });
});
after(() => env.cleanup());

const menu = {};
for (let i = 1; i <= 15; i++) menu['m' + i] = { name: 'Dish ' + i, price: 100 + i, available: true };
menu.off = { name: 'Sold out', price: 50, available: false };

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (c) => {
    const d = c.firestore();
    await setDoc(doc(d, 'config/app'), {
      acceptingOrders: true,
      vehicleFees: { bike_normal: 30, ebike_scooter: 40, motorbike: 50, car_van: 120 },
      parcelPrices: { pkg_doc: 70, pkg_box: 120, pkg_food: 90, pkg_fragile: 150 },
    });
    await setDoc(doc(d, 'admins/boss'), { at: 1 });
    const store = { name: 'Sample Kitchen', lat: 9.0, lng: 38.78, published: true, isOpen: true, ownerIds: ['shop'], menu };
    await setDoc(doc(d, 'stores/s1'), store);
    await setDoc(doc(d, 'stores/closed'), { ...store, isOpen: false });
    await setDoc(doc(d, 'stores/nobody'), { ...store, ownerIds: [] });
    await setDoc(doc(d, 'stores/draft'), { ...store, published: false });
    const drv = { name: 'Rider', phone: '+251911000002', plate: 'AA 1', vehicleType: 'motorbike', zone: 'Bole', online: true };
    await setDoc(doc(d, 'drivers/rider'), { ...drv, approved: true });
    await setDoc(doc(d, 'drivers/rider2'), { ...drv, approved: true });
    await setDoc(doc(d, 'drivers/newbie'), { ...drv, approved: false });
  });
});

function storeOrder(by = 'cust', over = {}) {
  const lines = [{ id: 'm1', qty: 2, note: '' }];
  return {
    type: 'store', orderNo: 'TRB-ABC123', customerId: by, customerName: 'Test', storeId: 's1', storeName: 'Sample Kitchen',
    storeOwnerIds: ['shop'], lines, menu: { m1: menu.m1 }, parcelType: '', subtotal: 202, deliveryFee: 50, tip: 20, total: 272,
    vehicleType: 'motorbike', payment: 'cash', status: 'placed', ready: false, awaitingCourier: false,
    originLat: 9.0, originLng: 38.78, originAddress: 'Bole', destLat: 9.01, destLng: 38.76, destAddress: 'Meskel',
    createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
    ...over,
  };
}
const parcel = (over = {}) => storeOrder('cust', {
  type: 'parcel', storeId: '', storeName: '', storeOwnerIds: [], lines: [], menu: {}, subtotal: 0, parcelType: 'pkg_doc',
  deliveryFee: 120, tip: 0, total: 120, awaitingCourier: true, ...over,
});
function place(by, id, data, { contact = true, pin = '4821' } = {}) {
  const d = db(by); const b = writeBatch(d);
  b.set(doc(d, 'orders', id), data);
  if (contact) b.set(doc(d, 'orders', id, 'private/contact'), { customerPhone: PHONE, receiverPhone: '', instructions: 'Blue gate' });
  if (pin) b.set(doc(d, 'orders', id, 'private/pin'), { pin });
  return b.commit();
}
const upd = (by, id, data) => updateDoc(doc(db(by), 'orders', id), { ...data, updatedAt: serverTimestamp() });
const claim = (by, id) => upd(by, id, { courierId: by, courierName: 'Rider', courierPhone: '+251911000002', courierPlate: 'AA 1', awaitingCourier: false });
const accept = (id) => upd('shop', id, { status: 'preparing', awaitingCourier: true });
const guess = (by, id, pinGuess, pinTries) => upd(by, id, { pinGuess, pinTries });
const deliver = (by, id) => upd(by, id, { status: 'arrived', deliveredAt: serverTimestamp() });

test('guests can browse published shops only', async () => {
  await assertSucceeds(getDoc(doc(db(), 'stores/s1')));
  await assertFails(getDoc(doc(db(), 'stores/draft')));
  await assertSucceeds(getDocs(query(collection(db(), 'stores'), where('published', '==', true))));
  await assertFails(place(null, 'x', storeOrder('cust')));
});

test('a correct order is accepted, including a full 12-line cart', async () => {
  await assertSucceeds(place('cust', 'o1', storeOrder()));
  const lines = Array.from({ length: 12 }, (_, i) => ({ id: 'm' + (i + 1), qty: 1, note: 'no onions' }));
  const all = Object.fromEntries(lines.map((l) => [l.id, menu[l.id]]));
  const subtotal = lines.reduce((t, l) => t + menu[l.id].price, 0);
  await assertSucceeds(place('cust', 'o2', storeOrder('cust', { lines, menu: all, subtotal, total: subtotal + 70 })));
  const over = Array.from({ length: 13 }, (_, i) => ({ id: 'm' + (i + 1), qty: 1, note: '' }));
  const overSum = over.reduce((t, l) => t + menu[l.id].price, 0);
  await assertFails(place('cust', 'o4', storeOrder('cust', { lines: over, menu: Object.fromEntries(over.map((l) => [l.id, menu[l.id]])), subtotal: overSum, total: overSum + 70 })));
  await assertFails(place('cust', 'o5', storeOrder('cust', { lines: [], menu: {}, subtotal: 0, total: 70 })));
  const cheat = { ...all, m12: { ...all.m12, price: 1 } };
  await assertFails(place('cust', 'o3', storeOrder('cust', { lines, menu: cheat, subtotal: subtotal - 111, total: subtotal - 111 + 70 })));
});

test('tampered prices, fees and totals are rejected', async () => {
  await assertFails(place('cust', 'a', storeOrder('cust', { menu: { m1: { ...menu.m1, price: 1 } }, subtotal: 2, total: 72 })));
  await assertFails(place('cust', 'a2', storeOrder('cust', { menu: { m1: { ...menu.m1, name: 'Lobster' } } })));
  await assertFails(place('cust', 'a3', storeOrder('cust', { menu: { zz: { name: 'Free', price: 0, available: true } }, lines: [{ id: 'zz', qty: 1, note: '' }], subtotal: 0, total: 70 })));
  await assertFails(place('cust', 'b', storeOrder('cust', { deliveryFee: 0, total: 222 })));
  await assertFails(place('cust', 'c', storeOrder('cust', { total: 10 })));
  await assertFails(place('cust', 'd', storeOrder('cust', { tip: -50, total: 202 })));
  await assertFails(place('cust', 'e', storeOrder('cust', { lines: [{ id: 'm1', qty: -2, note: '' }], subtotal: -202, total: -132 })));
  await assertFails(place('cust', 'e2', storeOrder('cust', { lines: [{ id: 'm1', qty: 0.5, note: '' }], subtotal: 50, total: 120 })));
  await assertFails(place('cust', 'e3', storeOrder('cust', { lines: [{ id: 'm1', qty: 0.5, note: '' }], subtotal: 0, total: 70 })));
  await assertFails(place('cust', 'f', storeOrder('cust', { payment: 'wallet_pay' })));
  await assertFails(place('cust', 'g', storeOrder('cust', { paid: true })));
  await assertFails(place('cust', 'h', storeOrder('cust', { courierId: 'cust' })));
  await assertFails(place('cust', 'i', storeOrder('cust', { rating: 5 })));
});

test('sold-out items, closed shops and paused service are rejected', async () => {
  await assertFails(place('cust', 'a', storeOrder('cust', { lines: [{ id: 'off', qty: 1, note: '' }], menu: { off: menu.off }, subtotal: 50, total: 120 })));
  await assertFails(place('cust', 'b', storeOrder('cust', { storeId: 'closed' })));
  await assertFails(place('cust', 'c', storeOrder('cust', { storeId: 'draft' })));
  await assertFails(place('cust', 'c2', storeOrder('cust', { storeId: 'nobody', storeOwnerIds: [] })));
  await env.withSecurityRulesDisabled((c) => updateDoc(doc(c.firestore(), 'config/app'), { acceptingOrders: false }));
  await assertFails(place('cust', 'd', storeOrder()));
});

test('orders need contact details and a delivery code, and cannot be placed for someone else', async () => {
  await assertFails(place('cust', 'a', storeOrder(), { contact: false }));
  await assertFails(place('cust', 'b', storeOrder(), { pin: null }));
  await assertFails(place('cust', 'c', storeOrder('other')));
});

test('order text fields must be text, not lists or maps', async () => {
  const bad = [{ customerName: ['Test'] }, { orderNo: { no: 1 } }, { originAddress: ['Bole'] }, { destAddress: ['Meskel'] }];
  for (const [i, over] of bad.entries()) await assertFails(place('cust', 'typed' + i, storeOrder('cust', over)));
  await assertSucceeds(place('cust', 'typedok', storeOrder('cust')));
});

test('an existing order cannot be overwritten', async () => {
  await place('cust', 'o', storeOrder());
  await assertFails(place('other', 'o', storeOrder('other')));
  await assertFails(place('cust', 'o', storeOrder('cust', { tip: 0, total: 252 })));
  await assertFails(deleteDoc(doc(db('cust'), 'orders/o')));
});

test('full shop order: accept, claim, pick up, ride, deliver with code, rate', async () => {
  await place('cust', 'o', storeOrder());
  await assertFails(claim('rider', 'o')); // shop has not accepted yet
  await assertSucceeds(accept('o'));
  await assertFails(upd('cust', 'o', { status: 'arrived' }));
  await assertSucceeds(claim('rider', 'o'));
  await assertFails(claim('rider2', 'o')); // only one courier wins
  await assertSucceeds(upd('shop', 'o', { ready: true }));
  await assertFails(guess('rider', 'o', '4821', 1)); // no skipping
  await assertFails(deliver('rider', 'o'));
  await assertSucceeds(upd('rider', 'o', { status: 'picked' }));
  await assertSucceeds(upd('rider', 'o', { courierLat: 9.005, courierLng: 38.77, courierAt: serverTimestamp() }));
  await assertSucceeds(upd('rider', 'o', { status: 'on_the_way' }));
  await assertFails(getDoc(doc(db('rider'), 'orders/o/private/pin')));
  await assertSucceeds(guess('rider', 'o', '0000', 1));
  await assertFails(deliver('rider', 'o')); // wrong code recorded, so closing is refused
  await assertFails(upd('cust', 'o', { rating: 5 }));
  await assertSucceeds(guess('rider', 'o', '4821', 2));
  await assertSucceeds(deliver('rider', 'o'));
  await assertFails(upd('cust', 'o', { rating: 9 }));
  await assertSucceeds(upd('cust', 'o', { rating: 5 }));
  await assertFails(upd('cust', 'o', { rating: 1 }));
  await assertFails(upd('rider', 'o', { courierLat: 9.005, courierLng: 38.77, courierAt: serverTimestamp() }));
});

test('parcel goes straight to couriers and uses the parcel price list', async () => {
  await assertFails(place('cust', 'p0', parcel({ deliveryFee: 50, total: 50 })));
  await assertSucceeds(place('cust', 'p', parcel()));
  await assertSucceeds(getDocs(query(collection(db('rider'), 'orders'), where('awaitingCourier', '==', true))));
  await assertFails(getDocs(query(collection(db('newbie'), 'orders'), where('awaitingCourier', '==', true))));
  await assertFails(claim('newbie', 'p'));
  await assertSucceeds(claim('rider', 'p'));
  await assertSucceeds(upd('rider', 'p', { courierLat: 9.005, courierLng: 38.77, courierAt: serverTimestamp() }));
  await assertSucceeds(upd('rider', 'p', {
    courierId: '', courierName: '', courierPhone: '', courierPlate: '', courierLat: deleteField(), courierLng: deleteField(), courierAt: deleteField(), awaitingCourier: true,
  }));
  await assertSucceeds(claim('rider2', 'p'));
  await assertSucceeds(upd('rider2', 'p', { status: 'picked' }));
});

test('couriers cannot take their own order or change money', async () => {
  await env.withSecurityRulesDisabled(async (c) => {
    await setDoc(doc(c.firestore(), 'drivers/cust'), { name: 'Rider', phone: '+251911000002', plate: 'AA 1', vehicleType: 'motorbike', zone: 'B', online: true, approved: true });
  });
  await place('cust', 'p', parcel());
  await assertFails(claim('cust', 'p'));
  await claim('rider', 'p');
  await assertFails(upd('rider', 'p', { total: 9999 }));
  await assertFails(upd('rider', 'p', { status: 'picked', deliveryFee: 500 }));
});

test('cancelling: customer before acceptance, shop until a courier is assigned', async () => {
  await place('cust', 'a', storeOrder());
  await assertFails(upd('other', 'a', { status: 'cancelled', cancelReason: 'x', awaitingCourier: false }));
  await assertSucceeds(upd('cust', 'a', { status: 'cancelled', cancelReason: 'Changed my mind', awaitingCourier: false }));
  await place('cust', 'b', storeOrder());
  await accept('b');
  await assertFails(upd('cust', 'b', { status: 'cancelled', cancelReason: 'x', awaitingCourier: false }));
  await assertSucceeds(upd('shop', 'b', { status: 'cancelled', cancelReason: 'Out of stock', awaitingCourier: false }));
  await place('cust', 'c', storeOrder());
  await accept('c'); await claim('rider', 'c');
  await assertFails(upd('shop', 'c', { status: 'cancelled', cancelReason: 'x', awaitingCourier: false }));
});

test('phone numbers and orders stay private', async () => {
  await place('cust', 'o', storeOrder());
  await accept('o');
  await assertSucceeds(getDoc(doc(db('cust'), 'orders/o/private/pin')));
  await assertSucceeds(getDoc(doc(db('shop'), 'orders/o/private/contact')));
  await assertFails(getDoc(doc(db('rider'), 'orders/o/private/contact'))); // not assigned yet
  await assertFails(getDoc(doc(db('other'), 'orders/o')));
  await assertFails(getDocs(collection(db('other'), 'orders')));
  await claim('rider', 'o');
  await assertSucceeds(getDoc(doc(db('rider'), 'orders/o/private/contact')));
  for (const [who, f, v] of [['cust', 'customerId', '=='], ['shop', 'storeOwnerIds', 'array-contains'], ['rider', 'courierId', '==']]) {
    await assertSucceeds(getDocs(query(collection(db(who), 'orders'), where(f, v, who), orderBy('createdAt', 'desc'))));
  }
});

test('chat is limited to the two sides of each channel', async () => {
  await place('cust', 'o', storeOrder());
  await assertSucceeds(addDoc(collection(db('shop'), 'orders/o/messages'), { channel: 'store', senderId: 'shop', text: 'before a courier', at: serverTimestamp() }));
  await assertSucceeds(getDoc(doc(db('cust'), 'orders/not-there-yet')));
  await accept('o'); await claim('rider', 'o');
  const say = (by, channel, over = {}) => addDoc(collection(db(by), 'orders/o/messages'), { channel, senderId: by, text: 'hi', at: serverTimestamp(), ...over });
  await assertSucceeds(say('cust', 'courier'));
  await assertSucceeds(say('rider', 'courier'));
  await assertSucceeds(say('shop', 'store'));
  await assertFails(say('rider', 'store'));
  await assertFails(say('shop', 'courier'));
  await assertFails(say('other', 'courier'));
  await assertFails(say('rider', 'courier', { senderId: 'cust' }));
  const read = (by, ch) => getDocs(query(collection(db(by), 'orders/o/messages'), where('channel', '==', ch), orderBy('at')));
  await assertSucceeds(read('rider', 'courier'));
  await assertFails(read('rider', 'store'));
});

test('nobody can approve themselves or make themselves admin', async () => {
  const me = { name: 'N', phone: PHONE, plate: 'AA 9', vehicleType: 'bike_normal', zone: 'Bole', online: false, updatedAt: serverTimestamp() };
  await assertFails(setDoc(doc(db('n'), 'drivers/n'), { ...me, approved: true }));
  await assertSucceeds(setDoc(doc(db('n'), 'drivers/n'), { ...me, approved: false }));
  await assertFails(updateDoc(doc(db('n'), 'drivers/n'), { approved: true }));
  await assertSucceeds(updateDoc(doc(db('rider'), 'drivers/rider'), { online: false }));
  await assertFails(updateDoc(doc(db('rider'), 'drivers/rider'), { plate: 'ZZ' }));
  await assertSucceeds(updateDoc(doc(db('rider'), 'drivers/rider'), { plate: 'ZZ', approved: false }));
  await assertSucceeds(updateDoc(doc(db('boss'), 'drivers/newbie'), { approved: true }));
  await assertFails(setDoc(doc(db('n'), 'admins/n'), { at: 1 }));
});

test('shop owners manage only their own menu and opening', async () => {
  await assertSucceeds(updateDoc(doc(db('shop'), 'stores/s1'), { isOpen: false }));
  await assertSucceeds(updateDoc(doc(db('shop'), 'stores/s1'), { 'menu.m1.available': false }));
  await assertFails(updateDoc(doc(db('shop'), 'stores/s1'), { ownerIds: ['shop', 'x'] }));
  await assertFails(updateDoc(doc(db('cust'), 'stores/s1'), { isOpen: false }));
  await assertSucceeds(getDocs(query(collection(db('shop'), 'stores'), where('ownerIds', 'array-contains', 'shop'))));
  await assertFails(getDocs(query(collection(db('cust'), 'stores'), where('ownerIds', 'array-contains', 'shop'))));
});

test('profiles need an Ethiopian phone number and are private', async () => {
  await assertSucceeds(setDoc(doc(db('u'), 'users/u'), { name: 'U', phone: PHONE, updatedAt: serverTimestamp() }));
  await assertFails(setDoc(doc(db('u'), 'users/u'), { name: 'U', phone: '12345', updatedAt: serverTimestamp() }));
  await assertFails(getDoc(doc(db('other'), 'users/u')));
  await assertSucceeds(deleteDoc(doc(db('u'), 'users/u')));
});

test('orders exactly as the Android app writes them are accepted', async () => {
  const read = (f) => JSON.parse(readFileSync(new URL(f, import.meta.url), 'utf8'));
  const { store, parcel: pkg, contact, parcelContact } = read('./fixtures/app-orders.json');
  const catalog = read('../../app/src/main/assets/sample_catalog.json');
  await env.withSecurityRulesDisabled(async (c) => {
    await setDoc(doc(c.firestore(), 'config/app'), catalog.config);
    await setDoc(doc(c.firestore(), 'stores/sample_kitchen'), { ...catalog.stores.sample_kitchen, ownerIds: ['shop'] });
  });
  const send = (id, order, contactDoc) => {
    const d = db('cust'); const b = writeBatch(d);
    b.set(doc(d, 'orders', id), { ...order, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
    b.set(doc(d, 'orders', id, 'private/contact'), contactDoc);
    b.set(doc(d, 'orders', id, 'private/pin'), { pin: '0042' });
    return b.commit();
  };
  await assertSucceeds(send('app-store', store, contact));
  await assertSucceeds(send('app-parcel', pkg, parcelContact));
});

test('a courier gets five tries at the delivery code', async () => {
  await place('cust', 'o', storeOrder());
  await accept('o');
  await claim('rider', 'o');
  await upd('rider', 'o', { status: 'picked' });
  await upd('rider', 'o', { status: 'on_the_way' });
  await assertFails(guess('rider', 'o', '0001', 2)); // the count must go up by exactly one
  await assertFails(guess('rider', 'o', '12a4', 1));
  await assertFails(guess('rider2', 'o', '0001', 1)); // not the assigned courier
  for (let n = 1; n <= 5; n++) await assertSucceeds(guess('rider', 'o', String(n).padStart(4, '0'), n));
  await assertFails(guess('rider', 'o', '4821', 6)); // out of tries
  await assertFails(deliver('rider', 'o'));
  await assertFails(upd('rider', 'o', { pinGuess: '4821', pinTries: 5 })); // the count cannot be rewound
  await assertFails(upd('rider', 'o', { status: 'arrived', deliveredAt: serverTimestamp(), handoverPin: '4821' })); // the old one-step path is gone
});
