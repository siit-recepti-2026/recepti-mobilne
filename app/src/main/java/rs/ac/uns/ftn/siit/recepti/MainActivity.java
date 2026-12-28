package rs.ac.uns.ftn.siit.recepti;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Objects;

import rs.ac.uns.ftn.siit.recepti.data.model.StanjeSesije;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.data.sync.EvidencijaWorker;
import rs.ac.uns.ftn.siit.recepti.ui.nalog.PrijavaFragment;
import rs.ac.uns.ftn.siit.recepti.util.NotifikacijeHelper;
import rs.ac.uns.ftn.siit.recepti.util.NotifikacijeUzivo;
import rs.ac.uns.ftn.siit.recepti.data.sync.RokTrajanjaWorker;
import rs.ac.uns.ftn.siit.recepti.data.sync.PodsetniciKupovine;
import rs.ac.uns.ftn.siit.recepti.ui.kupovina.ListaKupovineFragment;

public class MainActivity extends AppCompatActivity {
    private static final String POSLE_PRIJAVE = "odredistePoslePrijave";

    private SesijaKorisnika sesija;
    private NavController navigacija;
    private MaterialToolbar toolbar;
    private int odredistePoslePrijave;
    private String prethodniKorisnik;
    private NotifikacijeUzivo notifikacijeUzivo;
    private final ActivityResultLauncher<String> dozvolaNotifikacija =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), odobrena -> {
                if (odobrena && notifikacijeUzivo != null) notifikacijeUzivo.osvezi();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        View donjaTraka = findViewById(R.id.donja_navigacija);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets tastatura = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right,
                    Math.max(systemBars.bottom, tastatura.bottom));
            // Dok je tastatura otvorena donja traka se sklanja, inace bi se popela iznad
            // tastature i za formu bi ostala samo uska traka ekrana
            donjaTraka.setVisibility(insets.isVisible(WindowInsetsCompat.Type.ime()) ? View.GONE : View.VISIBLE);
            return insets;
        });
        sesija = SesijaKorisnika.getInstance(this);
        prethodniKorisnik = sesija.getKorisnikId();
        if (savedInstanceState != null) {
            odredistePoslePrijave = savedInstanceState.getInt(POSLE_PRIJAVE);
        }

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHost == null) {
            throw new IllegalStateException("Nedostaje graf navigacije");
        }
        navigacija = navHost.getNavController();
        toolbar = findViewById(R.id.toolbar);
        BottomNavigationView donjaNavigacija = findViewById(R.id.donja_navigacija);

        AppBarConfiguration konfiguracija = new AppBarConfiguration.Builder(
                R.id.pocetnaFragment,
                R.id.pretragaFragment,
                R.id.mapaFragment,
                R.id.namirniceFragment,
                R.id.profilFragment
        ).build();
        NavigationUI.setupWithNavController(toolbar, navigacija, konfiguracija);
        NavigationUI.setupWithNavController(donjaNavigacija, navigacija);

        donjaNavigacija.setOnItemSelectedListener(this::izaberiDonjuStavku);
        donjaNavigacija.setOnItemReselectedListener(this::ponovoIzabranaStavka);
        toolbar.setOnMenuItemClickListener(stavka -> {
            if (stavka.getItemId() == R.id.meni_odjava) {
                sesija.odjavi();
                return true;
            }
            if (proveriPristup(stavka.getItemId())) {
                navigacija.navigate(stavka.getItemId(), null,
                        new NavOptions.Builder().setLaunchSingleTop(true).build());
            }
            return true;
        });
        navigacija.addOnDestinationChangedListener((controller, odrediste, argumenti) -> {
            if (odrediste.getId() != R.id.prijavaFragment && odrediste.getId() != R.id.registracijaFragment
                    && proveriPristup(odrediste.getId())) {
                odredistePoslePrijave = 0;
            }
        });
        navHost.getChildFragmentManager().setFragmentResultListener(PrijavaFragment.REZULTAT, this,
                (zahtev, rezultat) -> {
                    String akcija = rezultat.getString(PrijavaFragment.AKCIJA);
                    if (PrijavaFragment.AKCIJA_REGISTRACIJA.equals(akcija)
                            && trenutnoOdrediste() == R.id.prijavaFragment) {
                        navigacija.navigate(R.id.registracijaFragment);
                    } else if (PrijavaFragment.AKCIJA_PRIJAVLJEN.equals(akcija)) {
                        sesija.osvezi();
                    }
                });
        notifikacijeUzivo = NotifikacijeUzivo.getInstance(this);
        PodsetniciKupovine.pokreni(this);
        sesija.getStanje().observe(this, this::promenjenaSesija);
        otvoriNotifikacijeIzIntenta();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(POSLE_PRIJAVE, odredistePoslePrijave);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        otvoriNotifikacijeIzIntenta();
    }

    private void otvoriNotifikacijeIzIntenta() {
        Intent intent = getIntent();
        if (!NotifikacijeHelper.AKCIJA_OTVORI.equals(intent.getAction()) || !sesija.jePrijavljen()) return;
        String uid = intent.getStringExtra(NotifikacijeHelper.PRIMALAC);
        intent.setAction(null);
        if (Objects.equals(uid, sesija.getKorisnikId())) {
            otvoriLink(intent.getStringExtra(NotifikacijeHelper.LINK));
        }
    }

    private void otvoriLink(String link) {
        if (NotifikacijeHelper.LINK_EVIDENCIJA.equals(link)) {
            BottomNavigationView donjaNavigacija = findViewById(R.id.donja_navigacija);
            donjaNavigacija.setSelectedItemId(R.id.namirniceFragment);
        } else if (link != null && link.startsWith(NotifikacijeHelper.LINK_LISTA)) {
            // Ispod liste stoji pregled svih lista, da strelica nazad vodi na njega
            navigacija.navigate(R.id.kupovinaFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.pocetnaFragment, false).build());
            navigacija.navigate(R.id.listaKupovineFragment, ListaKupovineFragment.argumenti(
                    link.substring(NotifikacijeHelper.LINK_LISTA.length())));
        } else {
            navigacija.navigate(R.id.notifikacijeFragment, null,
                    new NavOptions.Builder().setLaunchSingleTop(true).build());
        }
    }

    private void proveriDozvoluNotifikacija() {
        if (Build.VERSION.SDK_INT >= 33 && sesija.jePrijavljen()
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                && !getPreferences(MODE_PRIVATE).getBoolean("trazena_dozvola_notifikacija", false)) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("trazena_dozvola_notifikacija", true).apply();
            dozvolaNotifikacija.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    // Ponovni klik na karticu u kojoj si vraca na njen prvi ekran (npr. sa detalja recepta na profil),
    // umesto da vrati sacuvano stanje kartice, sto bi ostavilo isti ekran
    private void ponovoIzabranaStavka(MenuItem stavka) {
        int id = stavka.getItemId();
        if (!proveriPristup(id)) {
            return;
        }
        if (id == R.id.pocetnaFragment) {
            otvoriPocetnu();
            return;
        }
        navigacija.navigate(id, null, new NavOptions.Builder()
                .setPopUpTo(R.id.pocetnaFragment, false)
                .setLaunchSingleTop(true).build());
    }

    private boolean izaberiDonjuStavku(MenuItem stavka) {
        int id = stavka.getItemId();
        if (!proveriPristup(id)) {
            return false;
        }
        if (id == R.id.pocetnaFragment) {
            otvoriPocetnu();
            return true;
        }
        if (trenutnoOdrediste() == R.id.prijavaFragment
                || trenutnoOdrediste() == R.id.registracijaFragment) {
            // Napuštanje prijave ne treba da sačuva ekran za sledeći izbor kartice.
            otvoriPocetnu();
        }
        return NavigationUI.onNavDestinationSelected(stavka, navigacija);
    }

    private boolean traziPrijavu(int odrediste) {
        return odrediste == R.id.profilFragment
                || odrediste == R.id.profilKorisnikaFragment
                || odrediste == R.id.namirniceFragment
                || odrediste == R.id.kupovinaFragment
                || odrediste == R.id.listaKupovineFragment
                || odrediste == R.id.notifikacijeFragment
                || odrediste == R.id.administracijaFragment
                || odrediste == R.id.omiljeniFragment;
    }

    // Jedna lista i tudji profil ne mogu da se otvore bez svog id-ja, pa se posle prijave
    // umesto njih otvara pregled lista, odnosno svoj profil.
    private int odredisteBezId(int odrediste) {
        if (odrediste == R.id.listaKupovineFragment) {
            return R.id.kupovinaFragment;
        }
        return odrediste == R.id.profilKorisnikaFragment ? R.id.profilFragment : odrediste;
    }

    private boolean proveriPristup(int odrediste) {
        if (traziPrijavu(odrediste) && !sesija.jePrijavljen()) {
            // Jedna lista ne moze da se otvori bez svog id-ja, pa se posle prijave otvara pregled lista.
            odredistePoslePrijave = odredisteBezId(odrediste);
            if (trenutnoOdrediste() != R.id.prijavaFragment) {
                navigacija.navigate(R.id.prijavaFragment, null,
                        new NavOptions.Builder()
                                .setPopUpTo(R.id.pocetnaFragment, false)
                                .setLaunchSingleTop(true).build());
            }
            return false;
        }
        if (odrediste == R.id.administracijaFragment && !sesija.jeAdmin()) {
            if (trenutnoOdrediste() == odrediste) {
                otvoriPocetnu();
            }
            return false;
        }
        return true;
    }

    private void promenjenaSesija(StanjeSesije stanje) {
        toolbar.getMenu().findItem(R.id.administracijaFragment).setVisible(sesija.jeAdmin());
        toolbar.getMenu().findItem(R.id.prijavaFragment).setVisible(!sesija.jePrijavljen());
        toolbar.getMenu().findItem(R.id.meni_odjava).setVisible(sesija.jePrijavljen());

        String uid = stanje.getKorisnikId();
        if (prethodniKorisnik != null && !Objects.equals(prethodniKorisnik, uid)) {
            // Sačuvani ekrani iz prethodne sesije ne prelaze na drugi nalog.
            navigacija.clearBackStack(R.id.namirniceFragment);
            navigacija.clearBackStack(R.id.profilFragment);
            navigacija.clearBackStack(R.id.notifikacijeFragment);
            navigacija.clearBackStack(R.id.kupovinaFragment);
            navigacija.clearBackStack(R.id.administracijaFragment);
            if (uid != null && traziPrijavu(trenutnoOdrediste())) {
                otvoriPocetnu();
            }
        }
        prethodniKorisnik = uid;

        if (uid != null) {
            EvidencijaWorker.zakazi(this, uid);
            RokTrajanjaWorker.zakazi(this, uid);
        }

        if (trenutnoOdrediste() == R.id.prijavaFragment && sesija.jePrijavljen()) {
            int cilj = odredistePoslePrijave;
            odredistePoslePrijave = 0;
            if (cilj == 0 || (cilj == R.id.administracijaFragment && !sesija.jeAdmin())) {
                cilj = R.id.pocetnaFragment;
            }
            navigacija.navigate(cilj, null, new NavOptions.Builder()
                    .setPopUpTo(R.id.prijavaFragment, true)
                    .setLaunchSingleTop(true).build());
        } else {
            proveriPristup(trenutnoOdrediste());
        }
        proveriDozvoluNotifikacija();
        otvoriNotifikacijeIzIntenta();
    }

    private int trenutnoOdrediste() {
        NavDestination odrediste = navigacija.getCurrentDestination();
        return odrediste == null ? 0 : odrediste.getId();
    }

    private void otvoriPocetnu() {
        navigacija.navigate(R.id.pocetnaFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.pocetnaFragment, false)
                        .setLaunchSingleTop(true).build());
    }
}
