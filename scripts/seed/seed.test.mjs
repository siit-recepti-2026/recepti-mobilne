import { test } from 'node:test';
import assert from 'node:assert/strict';
import { podaci, validiraj, unesiSifarnike } from './seed.mjs';

test('svi početni podaci imaju ispravne veze', () => {
  assert.doesNotThrow(() => validiraj(podaci));
  assert.equal(Object.keys(podaci.alergeni).length, 14);
  assert.ok(podaci.namirnice.n02.alergenIds.includes('mleko'));
  assert.ok(podaci.namirnice.n01.alergenIds.includes('gluten'));
});

test('ponovni unos čuva prethodne izmene i obrisane stavke', async () => {
  const dokumenti = new Map([['namirnice/n02', { naziv: 'Izmenjeno mleko', obrisan: true }]]);
  const db = {
    collection: kolekcija => ({ doc: id => kolekcija + '/' + id }),
    runTransaction: async posao => posao({
      getAll: async (...refs) => refs.map(ref => ({ exists: dokumenti.has(ref) })),
      create: (ref, data) => { assert.ok(!dokumenti.has(ref)); dokumenti.set(ref, data); }
    })
  };
  const prvi = await unesiSifarnike(db, podaci);
  assert.ok(prvi.novi > 0);
  assert.equal(prvi.postojeci, 1);
  assert.deepEqual(await unesiSifarnike(db, podaci), { novi: 0, postojeci: dokumenti.size });
  assert.deepEqual(dokumenti.get('namirnice/n02'), { naziv: 'Izmenjeno mleko', obrisan: true });
});
