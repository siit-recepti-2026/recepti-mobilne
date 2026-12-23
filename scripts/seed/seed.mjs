import { readFile } from 'node:fs/promises';
import { pathToFileURL } from 'node:url';

export const podaci = JSON.parse(await readFile(new URL('./podaci.json', import.meta.url), 'utf8'));

export function validiraj(podaci) {
  const jedinice = ['GRAM', 'KILOGRAM', 'MILILITAR', 'LITAR', 'KOMAD', 'KASIKA', 'KASICICA', 'SOLJA', 'PAKOVANJE'];
  for (const [kolekcija, stavke] of Object.entries(podaci)) {
    const nazivi = new Set();
    for (const [id, stavka] of Object.entries(stavke)) {
      if (!id || id.includes('/') || !stavka.naziv || stavka.obrisan !== false ||
          nazivi.has(stavka.naziv)) {
        throw new Error(`Neispravna stavka ${kolekcija}/${id}`);
      }
      nazivi.add(stavka.naziv);
      if (kolekcija === 'namirnice' &&
          (!podaci.kategorijeNamirnica[stavka.kategorijaId] ||
           !jedinice.includes(stavka.mernaJedinica) ||
           !['GENERICKA', 'BRENDIRANA'].includes(stavka.vrsta) ||
           !stavka.alergenIds.every(alergen => podaci.alergeni[alergen]))) {
        throw new Error(`Neispravne veze namirnice ${id}`);
      }
    }
  }
}

export async function unesiSifarnike(db, podaci) {
  validiraj(podaci);
  const stavke = Object.entries(podaci).flatMap(([kolekcija, dokumenti]) =>
    Object.entries(dokumenti).map(([id, data]) => ({ ref: db.collection(kolekcija).doc(id), data })));

  return db.runTransaction(async transakcija => {
    const snimci = await transakcija.getAll(...stavke.map(stavka => stavka.ref));
    let novi = 0;
    snimci.forEach((snimak, indeks) => {
      if (!snimak.exists) {
        const stavka = stavke[indeks];
        transakcija.create(stavka.ref, stavka.data);
        novi++;
      }
    });
    return { novi, postojeci: stavke.length - novi };
  });
}

export async function osigurajAdministratora(db, auth, email, lozinka) {
  if (!email) throw new Error('Postavi ADMIN_EMAIL za početnog administratora.');
  const ime = 'admin';
  const rezervacija = db.collection('korisnickaImena').doc(ime);
  const zauzeto = await rezervacija.get();
  let korisnik;
  try {
    korisnik = await auth.getUserByEmail(email);
  } catch (e) {
    if (e.code !== 'auth/user-not-found') throw e;
    if (zauzeto.exists) throw new Error('Korisničko ime admin je već rezervisano.');
    if (!lozinka || lozinka.length < 12) throw new Error('Postavi ADMIN_PASSWORD od najmanje 12 znakova.');
    korisnik = await auth.createUser({ email, password: lozinka, emailVerified: true });
  }
  if (!korisnik.emailVerified || korisnik.disabled) {
    throw new Error('Postojeći nalog mora imati potvrđen email i biti aktivan.');
  }
  const profil = db.collection('korisnici').doc(korisnik.uid);
  await db.runTransaction(async transakcija => {
    const [postojeci, imeSnimak] = await transakcija.getAll(profil, rezervacija);
    if (imeSnimak.exists && imeSnimak.data().uid !== korisnik.uid) {
      throw new Error('Korisničko ime admin pripada drugom nalogu.');
    }
    if (postojeci.exists && (postojeci.data().uloga !== 'ADMINISTRATOR' ||
        postojeci.data().korisnickoIme !== ime || postojeci.data().obrisan)) {
      throw new Error('Postojeći profil nije početni administrator.');
    }
    if (!imeSnimak.exists) transakcija.create(rezervacija, { uid: korisnik.uid, email: korisnik.email });
    if (!postojeci.exists) transakcija.create(profil, {
      korisnickoIme: ime, email: korisnik.email, uloga: 'ADMINISTRATOR',
      obrisan: false, brojRecepata: 0,
      region: { drzava: 'Srbija', region: null, grad: null, lat: 44.0165, lng: 21.0059 }
    });
  });
}

async function pokreni() {
  validiraj(podaci);
  const projekat = process.env.FIREBASE_PROJECT_ID ?? 'recepti-mobilne';
  const primena = process.argv.includes('--apply');
  console.log('Projekat:', projekat);
  for (const [naziv, stavke] of Object.entries(podaci)) console.log(naziv, Object.keys(stavke).length);
  if (!primena) {
    console.log('Provera podataka je uspešna. Za upis pokreni sa --apply.');
    return;
  }
  const { initializeApp, applicationDefault } = await import('firebase-admin/app');
  const { getFirestore } = await import('firebase-admin/firestore');
  const { getAuth } = await import('firebase-admin/auth');
  const app = initializeApp({ projectId: projekat, credential: applicationDefault() });
  const baza = getFirestore(app);
  console.log(await unesiSifarnike(baza, podaci));
  if (process.argv.includes('--admin')) {
    await osigurajAdministratora(baza, getAuth(app), process.env.ADMIN_EMAIL, process.env.ADMIN_PASSWORD);
    console.log('Početni administrator je spreman.');
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  pokreni().catch(e => { console.error(e.message); process.exitCode = 1; });
}
