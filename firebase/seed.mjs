// Loads fees and the sample shops into Firestore. Existing shops are left alone.
//   GOOGLE_APPLICATION_CREDENTIALS=serviceAccount.json node seed.mjs [--owner UID] [--driver UID] [--config-only]
// --owner UID   makes that user the owner of the sample shops
// --driver UID  approves that courier
import { readFileSync } from 'node:fs';
import { initializeApp, applicationDefault } from 'firebase-admin/app';
import { getFirestore, FieldValue } from 'firebase-admin/firestore';

const arg = (name) => { const i = process.argv.indexOf(name); return i > 0 ? process.argv[i + 1] : undefined; };
initializeApp(process.env.FIRESTORE_EMULATOR_HOST
  ? { projectId: process.env.GCLOUD_PROJECT }
  : { credential: applicationDefault() });
const db = getFirestore();
const { config, stores } = JSON.parse(readFileSync(new URL('../app/src/main/assets/sample_catalog.json', import.meta.url), 'utf8'));
const owner = arg('--owner');
const driver = arg('--driver');

const create = async (ref, data) => {
  if ((await ref.get()).exists) return console.log('kept   ', ref.path);
  await ref.set(data);
  console.log('created', ref.path);
};

await create(db.doc('config/app'), config);
if (!process.argv.includes('--config-only')) for (const [id, store] of Object.entries(stores)) {
  const ref = db.doc(`stores/${id}`);
  await create(ref, store);
  if (owner) await ref.update({ ownerIds: FieldValue.arrayUnion(owner) });
}
if (owner) console.log('owner   ', owner);
if (driver) { await db.doc(`drivers/${driver}`).update({ approved: true }); console.log('approved', driver); }
