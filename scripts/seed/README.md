# Početni podaci (Z5 / #30)

Podaci iz ISS-a sadrže šifarnike, namirnice i njihove veze sa alergenima. Identifikatori prvih namirnica usklađeni su sa privremenim modelom u Android aplikaciji.

## Provera i unos

U ovom folderu izvršiti:

```powershell
npm.cmd ci
npm.cmd test
npm.cmd run seed
```

Za stvarni upis potreban je Firebase Admin SDK pristup zajedničkom projektu preko Application Default Credentials. Akreditive držati izvan repozitorijuma. Na primer, član tima sa odgovarajućim ovlašćenjima može podesiti ADC pomoću Google Cloud CLI-a ili upotrebiti odobreni servisni nalog.

```powershell
npm.cmd run seed -- --apply
```

Skripta pravi samo dokumente sa nedostajućim identifikatorima i čuva prethodne izmene, uključujući logički obrisane stavke.

Za početnog administratora, pre pokretanja lokalno postaviti `ADMIN_EMAIL` i `ADMIN_PASSWORD` za dogovoreni test nalog, pa pokrenuti:

```powershell
npm.cmd run seed -- --apply --admin
```

Postojeći administratorski nalog se zadržava. Skripta neće unaprediti postojeći običan profil niti promeniti lozinku postojećeg naloga. Lozinku ne upisivati u repozitorijum.
